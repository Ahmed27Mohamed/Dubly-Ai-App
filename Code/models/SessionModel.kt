

@Keep
data class SessionModel(
    var sessionId: String = "",
    var videoLink: String = "",
    var hasLocalFile: Boolean = false,
    var originalLang: String = "",
    var targetLang: String = "",
    var voiceGender: String = "",
    var voiceTone: String = "",
    var status: String = "",
    var downloadUrl: String = "",
    var progress: Double = 0.0,
    var timestamp: Long = 0L
) {
    val title: String get() = "$originalLang to $targetLang Dubbing"
    val formattedDate: String get() {
        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestamp))
    }
}