package domain.poker

import domain.poker.user.User
import utils.Balance

data class Player(
    val user: User,
    val balance: Balance,
) {
}