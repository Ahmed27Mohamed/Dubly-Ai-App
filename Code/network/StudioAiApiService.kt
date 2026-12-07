interface StudioAiApiService {

    @POST("api/upload")
    suspend fun uploadVideo(
        @Query("filename") filename: String,
        @Body videoBody: RequestBody
    ): Response<UploadResponse>

    @POST("api/dub")
    suspend fun startVideoDubbing(
        @Body request: DubRequest
    ): Response<DubResponse>

    @GET("api/status")
    suspend fun getDubbingStatus(
        @Query("id") dubbingId: String
    ): Response<StatusResponse>

    @GET("api/download")
    @Streaming
    suspend fun downloadDubbedVideo(
        @Query("id") dubbingId: String,
        @Query("lang") targetLang: String
    ): Response<ResponseBody>
}