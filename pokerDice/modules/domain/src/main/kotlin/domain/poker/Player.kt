package domain.poker

import utils.Balance
import utils.Id

data class Player(
    val user: User,
    val balance: Balance,
) {
}