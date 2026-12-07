class VideoDownloadService : Service() {

    companion object {
        const val CHANNEL_ID = "video_downloads_v2"
        const val NOTIFICATION_ID = 5001

        const val ACTION_DOWNLOAD =
            "com.a2004256.ahmed.DOWNLOAD_VIDEO"

        const val EXTRA_URL = "video_url"
        const val EXTRA_FILE_NAME = "file_name"
    }

    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var downloadJob: Job? = null

    private val notificationManager: NotificationManager
        get() = getSystemService(NotificationManager::class.java)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        val url = intent?.getStringExtra(EXTRA_URL)
        val fileName = intent?.getStringExtra(EXTRA_FILE_NAME)
            ?: "dubbed_video"

        if (url.isNullOrBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (downloadJob?.isActive == true) {
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification(
            title = "Studio AI Translation",
            message = "Preparing video download...",
            progress = null,
            ongoing = true
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )

        } else {
            startForeground(
                NOTIFICATION_ID,
                initialNotification
            )
        }

        downloadJob = serviceScope.launch {
            processVideo(
                url = url,
                fileName = fileName
            )
        }

        return START_NOT_STICKY
    }

    private suspend fun processVideo(
        url: String,
        fileName: String
    ) {

        val timestamp = System.currentTimeMillis()

        val rawFile = File(
            cacheDir,
            "raw_$timestamp.tmp"
        )

        val convertedFile = File(
            cacheDir,
            "converted_$timestamp.mp4"
        )

        val safeName = fileName
            .substringAfterLast('/')
            .substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "dubbed_video" } + ".mp4"

        try {

            updateNotification(
                title = "Downloading video",
                message = "Starting download...",
                progress = null
            )

            downloadFile(
                url = url,
                destination = rawFile
            ) { percentage ->

                updateNotification(
                    title = "Downloading video",
                    message = "$percentage% downloaded",
                    progress = percentage
                )
            }

            if (!rawFile.exists() || rawFile.length() == 0L) {
                throw IOException("Downloaded video is empty")
            }

            updateNotification(
                title = "Converting video",
                message = "Preparing MP4...",
                progress = null
            )

            convertToStandardMp4(
                context = applicationContext,
                inputVideoUri = Uri.fromFile(rawFile),
                outputFile = convertedFile,
                onProgress = { percentage ->

                    updateNotification(
                        title = "Converting video",
                        message = "$percentage% converted",
                        progress = percentage
                    )
                }
            )

            if (!convertedFile.exists() || convertedFile.length() == 0L) {
                throw IOException("Converted video is empty")
            }

            updateNotification(
                title = "Saving video",
                message = "Adding video to gallery...",
                progress = null
            )

            withContext(Dispatchers.IO) {
                saveConvertedFileToPublicGallery(
                    context = applicationContext,
                    sourceFile = convertedFile,
                    fileName = safeName
                )
            }

            showFinishedNotification(
                success = true,
                message = "Video saved to Movies/Studio AI Translation"
            )

        } catch (e: CancellationException) {

            throw e

        } catch (e: Exception) {

            Log.e(
                "VideoDownloadService",
                "Video processing failed",
                e
            )

            showFinishedNotification(
                success = false,
                message = e.message ?: "Download failed"
            )

        } finally {

            withContext(NonCancellable + Dispatchers.IO) {
                rawFile.delete()
                convertedFile.delete()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_DETACH)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(false)
            }

            stopSelf()
        }
    }

    private suspend fun downloadFile(
        url: String,
        destination: File,
        onProgress: (Int) -> Unit
    ) = withContext(Dispatchers.IO) {

        val connection = URL(url).openConnection().apply {
            connectTimeout = 20_000
            readTimeout = 120_000
            useCaches = false
        }

        val totalBytes = connection.contentLengthLong

        var downloadedBytes = 0L
        var lastPercentage = -1

        connection.getInputStream().use { input ->

            destination.outputStream().buffered().use { output ->

                val buffer = ByteArray(64 * 1024)

                while (true) {

                    currentCoroutineContext().ensureActive()

                    val bytesRead = input.read(buffer)

                    if (bytesRead == -1) break

                    output.write(buffer, 0, bytesRead)

                    downloadedBytes += bytesRead

                    if (totalBytes > 0L) {

                        val percentage = (
                                downloadedBytes * 100L / totalBytes
                                ).toInt().coerceIn(0, 100)

                        if (percentage != lastPercentage) {
                            lastPercentage = percentage
                            onProgress(percentage)
                        }
                    }
                }
            }
        }

        if (!destination.exists() || destination.length() == 0L) {
            throw IOException("Download failed: empty file")
        }

        if (totalBytes > 0L && downloadedBytes != totalBytes) {
            throw IOException("Downloaded file is incomplete")
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Video Downloads",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {

                description = "Video download and conversion progress"

                setShowBadge(true)
            }

            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        title: String,
        message: String,
        progress: Int?,
        ongoing: Boolean
    ): Notification {

        val builder = NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(message)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)

        if (progress == null) {

            if (ongoing) {
                builder.setProgress(0, 0, true)
            }

        } else {

            builder.setProgress(
                100,
                progress.coerceIn(0, 100),
                false
            )
        }

        return builder.build()
    }

    private fun updateNotification(
        title: String,
        message: String,
        progress: Int?
    ) {

        val notification = buildNotification(
            title = title,
            message = message,
            progress = progress,
            ongoing = true
        )

        notificationManager.notify(
            NOTIFICATION_ID,
            notification
        )
    }

    private fun showFinishedNotification(
        success: Boolean,
        message: String
    ) {

        val notification = NotificationCompat.Builder(
            this,
            CHANNEL_ID
        )
            .setSmallIcon(
                if (success) {
                    android.R.drawable.stat_sys_download_done
                } else {
                    android.R.drawable.stat_notify_error
                }
            )
            .setContentTitle(
                if (success) "Download completed"
                else "Download failed"
            )
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(true)
            .setOngoing(false)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(
            NOTIFICATION_ID,
            notification
        )
    }

    override fun onTimeout(
        startId: Int,
        fgsType: Int
    ) {
        downloadJob?.cancel()
        stopSelf(startId)
    }

    override fun onDestroy() {
        downloadJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}


fun startVideoDownloadService(
    context: Context,
    url: String,
    fileName: String
) {
    if (url.isBlank()) {
        Log.e("VideoDownloadService", "Download URL is empty")
        return
    }

    val intent = Intent(
        context,
        VideoDownloadService::class.java
    ).apply {
        putExtra(
            VideoDownloadService.EXTRA_URL,
            url
        )

        putExtra(
            VideoDownloadService.EXTRA_FILE_NAME,
            fileName
        )
    }

    try {
        ContextCompat.startForegroundService(
            context,
            intent
        )

        Log.d(
            "VideoDownloadService",
            "Foreground service requested successfully"
        )

    } catch (e: Exception) {
        Log.e(
            "VideoDownloadService",
            "Failed to start foreground service",
            e
        )
    }
}