package poker.user

import poker.PasswordValidationInfo

data class User(
    val id: Int,
    val name: String,
    val password: PasswordValidationInfo,
    var balance: Int,
)
