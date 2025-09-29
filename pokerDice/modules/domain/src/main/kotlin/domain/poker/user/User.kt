package domain.poker.user

import domain.poker.PasswordValidationInfo

data class User(
    val id: Int,
    val name: String,
    val password: PasswordValidationInfo,
)