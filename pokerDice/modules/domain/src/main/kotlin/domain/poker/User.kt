package domain.poker

import utils.Id
import utils.Name
import utils.Password


data class User(
    val uid: Id,
    val name: Name,
    val password: Password,
)
