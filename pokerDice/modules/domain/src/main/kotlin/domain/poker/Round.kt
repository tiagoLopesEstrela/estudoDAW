package domain.poker

import utils.Balance

data class Round(
    val id: Int? = null,
    val matchId: Int,
    val roundNumber: Int,
    val pot: Int,
    val winnerId: Int? = null
)