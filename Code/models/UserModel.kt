
@Keep
data class UserModel(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val photo: String = "",
    val plan: String = "",
    val periodStartAt: Long = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val points: Long = 0,
    val videosDub: String = "",
    val language: String = "",
    val timeSave: String = ""
)