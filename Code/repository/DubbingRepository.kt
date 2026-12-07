class DubbingRepository(private val apiService: StudioAiApiService) {

    suspend fun uploadVideo(filename: String, body: RequestBody): Response<UploadResponse> {
        return apiService.uploadVideo(filename, body)
    }

    suspend fun startDubbing(filename: String, sourceLang: String, targetLang: String): Response<DubResponse> {
        val request = DubRequest(filename, sourceLang.lowercase(), targetLang.lowercase())
        return apiService.startVideoDubbing(request)
    }

    suspend fun getStatus(dubbingId: String): Response<StatusResponse> {
        return apiService.getDubbingStatus(dubbingId)
    }

    suspend fun downloadVideo(dubbingId: String, targetLang: String): Response<ResponseBody> {
        return apiService.downloadDubbedVideo(dubbingId, targetLang.lowercase())
    }

    suspend fun checkStatus(
        sessionId: String
    ): Response<StatusResponse> {
        return apiService.getDubbingStatus(sessionId)
    }
}