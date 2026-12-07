

@Keep
data class UploadResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("filename") val filename: String
)
@Keep
data class DubRequest(
    @SerializedName("filename") val filename: String,
    @SerializedName("source_lang") val sourceLang: String = "auto",
    @SerializedName("target_lang") val targetLang: String,
    @SerializedName("watermark") val watermark: Boolean = true
)
@Keep
data class DubResponse(
    @SerializedName("dubbing_id") val dubbingId: String
)
@Keep
data class StatusResponse(
    @SerializedName("dubbing_id") val dubbingId: String,
    @SerializedName("status") val status: String,
    @SerializedName("progress") val progress: Double?
)