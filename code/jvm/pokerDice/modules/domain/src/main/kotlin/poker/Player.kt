package poker.poker

import poker.user.User
import poker.utils.Balance

data class Player(
    val user: User,
    val balance: Balance,
)