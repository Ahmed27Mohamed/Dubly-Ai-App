suspend fun downloadDubbedVideo(
    context: Context,
    url: String,
    fileName: String
) {
    val appContext = context.applicationContext

    if (url.isBlank()) {
        withContext(Dispatchers.Main) {
            Toast.makeText(
                appContext,
                "Download link is not available.",
                Toast.LENGTH_SHORT
            ).show()
        }
        return
    }

    val timestamp = System.currentTimeMillis()

    val tempFile = File(
        appContext.cacheDir,
        "raw_$timestamp.tmp"
    )

    val convertedFile = File(
        appContext.cacheDir,
        "converted_$timestamp.mp4"
    )

    val safeName = fileName
        .substringAfterLast('/')
        .substringBeforeLast('.', fileName)
        .replace(Regex("[^A-Za-z0-9._-]"), "_")
        .ifBlank { "dubbed_video" }
        .let { "$it.mp4" }

    try {
        withContext(Dispatchers.Main) {
            Toast.makeText(
                appContext,
                "Downloading video...",
                Toast.LENGTH_SHORT
            ).show()
        }

        withContext(Dispatchers.IO) {
            val connection = URL(url).openConnection().apply {
                connectTimeout = 20_000
                readTimeout = 120_000
                useCaches = false
            }

            connection.getInputStream().use { input ->
                tempFile.outputStream().buffered().use { output ->
                    input.copyTo(output, 64 * 1024)
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                throw IOException("Downloaded video is empty")
            }
        }

        withContext(Dispatchers.Main) {
            Toast.makeText(
                appContext,
                "Converting video to MP4...",
                Toast.LENGTH_SHORT
            ).show()
        }

        convertToStandardMp4(
            context = appContext,
            inputVideoUri = Uri.fromFile(tempFile),
            outputFile = convertedFile
        )

        withContext(Dispatchers.IO) {
            if (!convertedFile.exists() || convertedFile.length() == 0L) {
                throw IOException("Converted video is empty")
            }

            saveConvertedFileToPublicGallery(
                appContext,
                convertedFile,
                safeName
            )
        }

        withContext(Dispatchers.Main) {
            Toast.makeText(
                appContext,
                "Video saved successfully!",
                Toast.LENGTH_LONG
            ).show()
        }

    } catch (e: CancellationException) {
        throw e

    } catch (e: Exception) {
        Log.e("DownloadVideo", "Video processing failed", e)

        withContext(Dispatchers.Main) {
            Toast.makeText(
                appContext,
                "Video processing failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }

    } finally {
        withContext(NonCancellable + Dispatchers.IO) {
            tempFile.delete()
            convertedFile.delete()
        }
    }
}

@OptIn(UnstableApi::class)
suspend fun convertToStandardMp4(
    context: Context,
    inputVideoUri: Uri,
    outputFile: File,
    onProgress: (Int) -> Unit = {}
) {

    withContext(Dispatchers.Main.immediate) {

        suspendCancellableCoroutine<Unit> { continuation ->

            val handler = Handler(Looper.getMainLooper())

            val progressHolder = ProgressHolder()

            var progressRunnable: Runnable? = null

            val mediaItem = MediaItem.fromUri(inputVideoUri)

            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .build()

            val transformer = Transformer.Builder(context.applicationContext)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {

                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult
                    ) {
                        progressRunnable?.let {
                            handler.removeCallbacks(it)
                        }

                        if (continuation.isActive) {
                            onProgress(100)
                            continuation.resume(Unit)
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        progressRunnable?.let {
                            handler.removeCallbacks(it)
                        }

                        if (continuation.isActive) {
                            continuation.resumeWithException(
                                exportException
                            )
                        }
                    }
                })
                .build()

            progressRunnable = object : Runnable {

                override fun run() {

                    if (!continuation.isActive) return

                    val state = transformer.getProgress(
                        progressHolder
                    )

                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {

                        onProgress(
                            progressHolder.progress.coerceIn(0, 100)
                        )
                    }

                    if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                        handler.postDelayed(this, 500)
                    }
                }
            }

            continuation.invokeOnCancellation {

                progressRunnable?.let {
                    handler.removeCallbacks(it)
                }

                val cancelAction = {
                    runCatching {
                        transformer.cancel()
                    }
                }

                if (Looper.myLooper() == Looper.getMainLooper()) {
                    cancelAction()
                } else {
                    handler.post {
                        cancelAction()
                    }
                }
            }

            try {

                transformer.start(
                    editedMediaItem,
                    outputFile.absolutePath
                )

                progressRunnable?.let {
                    handler.post(it)
                }

            } catch (e: Exception) {

                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }
}


fun saveConvertedFileToPublicGallery(
    context: Context,
    sourceFile: File,
    fileName: String
) {
    if (!sourceFile.exists() || sourceFile.length() == 0L) {
        throw IOException("Converted video file does not exist or is empty")
    }

    val resolver = context.contentResolver

    val contentValues = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MOVIES}/Studio AI Translation"
            )

            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
    }

    val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Video.Media.getContentUri(
            MediaStore.VOLUME_EXTERNAL_PRIMARY
        )
    } else {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }

    var videoUri: Uri? = null

    try {
        videoUri = resolver.insert(collection, contentValues)
            ?: throw IOException("Failed to create MediaStore record")

        val outputStream = resolver.openOutputStream(videoUri, "w")
            ?: throw IOException("Cannot open gallery output stream")

        sourceFile.inputStream().buffered().use { input ->
            outputStream.buffered().use { output ->
                input.copyTo(output, 64 * 1024)
                output.flush()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            val publishValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }

            val updated = resolver.update(
                videoUri,
                publishValues,
                null,
                null
            )

            if (updated <= 0) {
                throw IOException("Failed to publish video to gallery")
            }
        }

        Log.d(
            "MediaStoreSave",
            "Video saved successfully: $videoUri"
        )

    } catch (e: Exception) {

        videoUri?.let {
            runCatching {
                resolver.delete(it, null, null)
            }
        }

        throw e
    }
}