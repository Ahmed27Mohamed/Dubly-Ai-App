class HomeViewModel(application: Application, private val repository: DubbingRepository): AndroidViewModel(application) {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val database by lazy { FirebaseDatabase.getInstance().getReference("Users") }
    private val database2 by lazy { FirebaseDatabase.getInstance().reference }

    private val _userData = MutableStateFlow(UserModel())
    val userData: StateFlow<UserModel> = _userData
    private var userListener: ValueEventListener? = null
    private var checkingSessionsJob: Job? = null

    var isUploading by mutableStateOf(false)
    var uploadProgress by mutableStateOf(0f)
    var uploadedSizeText by mutableStateOf("0 MB")
    var totalSizeText by mutableStateOf("0 MB")
    var uploadSpeedText by mutableStateOf("0 KB/s")

    var progress by mutableStateOf(0.0)

    private fun formatBytes(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(java.util.Locale.US, "%.2f MB", mb)
            kb >= 1.0 -> String.format(java.util.Locale.US, "%.2f KB", kb)
            else -> "$bytes B"
        }
    }

    init {
        observeUserData()
        startCheckingProcessingSessions()
    }

    private fun startCheckingProcessingSessions() {

        if (checkingSessionsJob?.isActive == true) return

        val uid = auth.currentUser?.uid ?: return

        val appContext = getApplication<Application>()
            .applicationContext

        checkingSessionsJob = viewModelScope.launch {

            while (isActive) {

                try {

                    val snapshot = database2
                        .child("sessions")
                        .child(uid)
                        .get()
                        .await()

                    snapshot.children.forEach { child ->

                        val status = child
                            .child("status")
                            .getValue(String::class.java)
                            ?: return@forEach

                        val isProcessing = status.equals(
                            "PROCESSING",
                            true
                        )

                        val isDownloading = status.equals(
                            "DOWNLOADING",
                            true
                        )

                        if (!isProcessing && !isDownloading) {
                            return@forEach
                        }

                        val sessionId = child
                            .child("sessionId")
                            .getValue(String::class.java)
                            ?: child.key
                            ?: return@forEach

                        val sessionKey = child.key ?: sessionId

                        val targetLang = child
                            .child("targetLang")
                            .getValue(String::class.java)
                            ?: "en"

                        val response = repository.getStatus(sessionId)

                        if (!response.isSuccessful) {
                            return@forEach
                        }

                        val body = response.body()
                            ?: return@forEach

                        val sessionRef = database2
                            .child("sessions")
                            .child(uid)
                            .child(sessionKey)

                        val isCompleted =
                            body.status.equals("dubbed", true) ||
                                    body.status.equals("completed", true)

                        if (isCompleted) {

                            if (isProcessing) {
                                sessionRef
                                    .child("status")
                                    .setValue("DOWNLOADING")
                                    .await()
                            }

                            val downloadResponse =
                                repository.downloadVideo(
                                    sessionId,
                                    targetLang
                                )

                            if (!downloadResponse.isSuccessful) {
                                throw IOException(
                                    "Video download failed: ${downloadResponse.code()}"
                                )
                            }

                            val videoBody = downloadResponse.body()
                                ?: throw IOException("Empty video response")

                            val videoUri = MediaUtils.saveVideoToGallery(
                                context = appContext,
                                responseBody = videoBody,
                                fileName = "video_${sessionId}_${targetLang}.mp4"
                            )

                            sessionRef.updateChildren(
                                mapOf(
                                    "status" to "Completed",
                                    "progress" to 1.0,
                                    "downloaded" to true,
                                    "galleryUri" to videoUri.toString()
                                )
                            ).await()

                        } else if (isProcessing) {

                            val current = child
                                .child("progress")
                                .getValue(Double::class.java)
                                ?: 0.0

                            val next = (current + 0.02)
                                .coerceAtMost(0.98)

                            progress = next

                            sessionRef
                                .child("progress")
                                .setValue(next)
                                .await()
                        }
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    e.printStackTrace()
                }

                delay(5000)
            }
        }
    }

    private fun observeUserData() {
        val uid = auth.currentUser?.uid ?: return

        userListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val user = snapshot.getValue(UserModel::class.java)
                    if (user != null) {
                        _userData.value = user
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("HomeViewModel", "Database error: ${error.message}")
            }
        }

        database.child(uid).addValueEventListener(userListener!!)
    }

    fun incrementUserStats(videoDurationInMinutes: Double, videoLanguage: String) {
        val uid = auth.currentUser?.uid ?: return

        val currentVideosCount = _userData.value.videosDub.toIntOrNull() ?: 0
        val currentTimeSaved = _userData.value.timeSave.toDoubleOrNull() ?: 0.0

        val newVideosCount = currentVideosCount + 1
        val newTimeSaved = currentTimeSaved + (videoDurationInMinutes / 60.0)

        val updates = mapOf(
            "videosDub" to newVideosCount.toString(),
            "timeSave" to String.format("%.1f", newTimeSaved),
            "language" to videoLanguage
        )

        database.child(uid).updateChildren(updates)
            .addOnFailureListener { e ->
                e.printStackTrace()
            }
    }

    fun startVideoDubbingSession(
        context: Context,
        videoLink: String,
        videoUri: Uri?,
        originalLang: String,
        targetLang: String,
        voiceGender: String,
        voiceTone: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid ?: return

        if (videoLink.isBlank() && videoUri == null) {
            onError("Please select a video file or paste a link first.")
            return
        }

        viewModelScope.launch {
            try {
                // تنظيف رابط يوتيوب في حال وجوده
                val processedLink = if (videoUri == null && isYouTubeUrl(videoLink)) {
                    cleanYouTubeUrl(videoLink)
                } else {
                    videoLink
                }

                val durationInSeconds = withContext(Dispatchers.IO) {
                    getVideoDurationInSeconds(context, videoUri, processedLink)
                }

                if (durationInSeconds <= 0) {
                    onError("Could not determine video duration. Please try another video.")
                    return@launch
                }

                val currentPoints = _userData.value.points
                if (currentPoints < durationInSeconds) {
                    onError("Insufficient points! Required: $durationInSeconds points, You have: $currentPoints points.")
                    return@launch
                }

                var finalFilename = ""

                if (videoUri != null) {
                    isUploading = true
                    uploadProgress = 0f
                    uploadedSizeText = "0 MB"
                    totalSizeText = "Calculating..."
                    uploadSpeedText = "Calculating..."

                    val convertedUri = VideoConverter.convertToMp4(context, videoUri)

                    val requestBody = ProgressRequestBody(
                        context,
                        convertedUri,
                        "video/mp4"
                    ) { uploaded, total, speed ->
                        if (total > 0) {
                            uploadProgress = uploaded.toFloat() / total.toFloat()
                        }
                        uploadedSizeText = formatBytes(uploaded)
                        totalSizeText = formatBytes(total)
                        uploadSpeedText = "${formatBytes(speed)}/s"
                    }

                    val clientFileName = "video_${System.currentTimeMillis()}.mp4"

                    try {
                        val uploadResult = repository.uploadVideo(clientFileName, requestBody)

                        if (uploadResult.isSuccessful && uploadResult.body()?.success == true) {
                            finalFilename = uploadResult.body()!!.filename
                        } else {
                            throw Exception("Failed to upload video")
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            onError("Upload error: ${e.message}")
                        }
                        return@launch
                    } finally {
                        try {
                            File(convertedUri.path!!).delete()
                        } catch (_: Exception) {}
                        isUploading = false
                    }
                }

                val originalCode = getLanguageCode(originalLang)
                val targetCode = getLanguageCode(targetLang)

                val videoSource = if (videoUri != null) finalFilename else processedLink
                Log.d("DubbingProcess", "Calling startDubbing with source: $videoSource")

                // زيادة الـ Timeout إلى 90 ثانية لروابط يوتيوب
                val dubResult = withContext(Dispatchers.IO) {
                    kotlinx.coroutines.withTimeout(90000) {
                        repository.startDubbing(videoSource, originalCode, targetCode)
                    }
                }

                if (!dubResult.isSuccessful) {
                    val errorBodyString = dubResult.errorBody()?.string() ?: "Unknown server error"
                    Log.e("DubbingProcess", "API Error: ${dubResult.code()} - $errorBodyString")
                    onError("Server error (${dubResult.code()}): $errorBodyString")
                    return@launch
                }

                val sessionId = dubResult.body()?.dubbingId ?: throw Exception("No Session ID returned from ElevenLabs")
                Log.d("DubbingProcess", "Dubbing started with SessionID: $sessionId")

                val sessionData = mapOf(
                    "sessionId" to sessionId,
                    "videoLink" to processedLink,
                    "hasLocalFile" to (videoUri != null),
                    "originalLang" to originalLang,
                    "targetLang" to targetLang,
                    "voiceGender" to voiceGender,
                    "voiceTone" to voiceTone,
                    "status" to "PROCESSING",
                    "progress" to 0.0,
                    "timestamp" to System.currentTimeMillis()
                )

                database2.child("sessions").child(uid).child(sessionId).setValue(sessionData)
                    .addOnSuccessListener {
                        Log.d("DubbingProcess", "Firebase Success!")

                        deductUserPoints(uid, durationInSeconds)
                        incrementUserStats(durationInSeconds / 60.0, targetLang)

                        onSuccess()
                    }
                    .addOnFailureListener { e ->
                        Log.e("DubbingProcess", "Firebase Failed: ${e.message}")
                        onError("Firebase Error: ${e.message}")
                    }

            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e("DubbingProcess", "Operation Timed Out!")
                onError("YouTube video processing took too long. Please try again.")
            } catch (e: Exception) {
                Log.e("DubbingProcess", "General Error: ${e.message}")
                onError("Error: ${e.message}")
            } finally {
                isUploading = false
            }
        }
    }

    private suspend fun getVideoDurationInSeconds(context: Context, videoUri: Uri?, videoLink: String): Long {
        return withContext(Dispatchers.IO) {
            if (videoUri != null) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, videoUri)
                    val time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val durationMs = time?.toLong() ?: 0L
                    kotlin.math.ceil(durationMs / 1000.0).toLong()
                } catch (e: Exception) {
                    e.printStackTrace()
                    0L
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
            } else if (videoLink.isNotBlank()) {
                if (isYouTubeUrl(videoLink)) {
                    getYouTubeVideoDurationInSeconds(videoLink)
                } else {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(videoLink, HashMap())
                        val time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        val durationMs = time?.toLong() ?: 0L
                        kotlin.math.ceil(durationMs / 1000.0).toLong()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        0L
                    } finally {
                        try { retriever.release() } catch (_: Exception) {}
                    }
                }
            } else {
                0L
            }
        }
    }

    private fun isYouTubeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("youtube.com") || lower.contains("youtu.be")
    }

    // دالة لتنظيف رابط يوتيوب وجعله بالصيغة القياسية Clean URL
    private fun cleanYouTubeUrl(url: String): String {
        val videoIdPattern = "(?:youtube(?:-nocookie)?\\.com/(?:[^/]+/.+/|(?:v|e(?:mbed)?)/|.*[?&]v=)|youtu\\.be/)([^\"&?/\\s]{11})".toRegex()
        val matchResult = videoIdPattern.find(url)
        val videoId = matchResult?.groupValues?.get(1)
        return if (videoId != null) {
            "https://www.youtube.com/watch?v=$videoId"
        } else {
            url
        }
    }

    private fun getYouTubeVideoDurationInSeconds(youtubeUrl: String): Long {
        return try {
            val url = java.net.URL(youtubeUrl)
            val connection = url.openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            val html = connection.inputStream.bufferedReader().use { it.readText() }

            val lengthSecondsRegex = """"lengthSeconds"\s*:\s*"(\d+)"""".toRegex()
            val matchResult = lengthSecondsRegex.find(html)

            if (matchResult != null) {
                return matchResult.groupValues[1].toLong()
            }

            val approxMsRegex = """"approxDurationMs"\s*:\s*"(\d+)"""".toRegex()
            val matchMsResult = approxMsRegex.find(html)
            if (matchMsResult != null) {
                return matchMsResult.groupValues[1].toLong() / 1000L
            }

            0L
        } catch (e: Exception) {
            Log.e("HomeViewModel", "Error getting YouTube duration: ${e.message}")
            0L
        }
    }

    private fun deductUserPoints(uid: String, pointsToDeduct: Long) {
        val newPoints = (_userData.value.points - pointsToDeduct).coerceAtLeast(0L)
        database.child(uid).child("points").setValue(newPoints)
            .addOnFailureListener { e ->
                Log.e("HomeViewModel", "Failed to deduct points: ${e.message}")
            }
    }

    private fun getLanguageCode(languageName: String): String {
        return when (languageName.lowercase().trim()) {
            "arabic" -> "ar"
            "english" -> "en"
            "french" -> "fr"
            "spanish" -> "es"
            "german" -> "de"
            "italian" -> "it"
            else -> "en"
        }
    }

    override fun onCleared() {
        super.onCleared()
        userListener?.let {
            auth.currentUser?.uid?.let { uid ->
                database.child(uid).removeEventListener(it)
            }
        }
    }
}