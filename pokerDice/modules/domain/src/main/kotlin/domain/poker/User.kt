package domain.poker

import utils.Id
import utils.Name
import utils.Password


data class User(
    val id: Int,
    val name: String,
    val password: PasswordValidationInfo,
)
