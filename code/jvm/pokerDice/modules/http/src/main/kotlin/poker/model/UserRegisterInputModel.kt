package poker.model

data class UserRegisterInputModel(
    val username: String,
    val password: String,
    val inviteCode: String? = null,
)