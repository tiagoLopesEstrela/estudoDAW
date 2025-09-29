package domain.poker

import domain.poker.User.User
import utils.Balance
import utils.Id

data class Player(
    val user: User,
    val balance: Balance,
) {
}