class ProgressRequestBody(
    private val context: Context,
    private val uri: Uri,
    private val contentType: String,
    private val onProgressUpdate: (uploadedBytes: Long, totalBytes: Long, speedBps: Long) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = contentType.toMediaTypeOrNull()

    override fun contentLength(): Long {
        return context.contentResolver.openAssetFileDescriptor(uri, "r")?.use {
            it.length
        } ?: -1L
    }

    override fun writeTo(sink: BufferedSink) {
        val contentLength = contentLength()
        val inputStream = context.contentResolver.openInputStream(uri) ?: throw Exception("Cannot open video stream")

        val buffer = ByteArray(8192)
        var uploaded = 0L
        var lastUploaded = 0L
        var lastUpdateTime = System.currentTimeMillis()

        inputStream.use { input ->
            var read: Int
            while (input.read(buffer).also { read = it } != -1) {
                sink.write(buffer, 0, read)
                uploaded += read

                val currentTime = System.currentTimeMillis()
                val timeDiff = currentTime - lastUpdateTime

                if (timeDiff >= 500 || uploaded == contentLength) {
                    val bytesSinceLast = uploaded - lastUploaded
                    val speedBps = if (timeDiff > 0) (bytesSinceLast * 1000) / timeDiff else 0L

                    onProgressUpdate(uploaded, contentLength, speedBps)

                    lastUpdateTime = currentTime
                    lastUploaded = uploaded
                }
            }
        }
    }
}