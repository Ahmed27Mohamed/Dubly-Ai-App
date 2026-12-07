@Keep
data class ProjectItem(
    val id: Int,
    val title: String,
    val date: String,
    val status: String,
    val progress: Float? = null
)