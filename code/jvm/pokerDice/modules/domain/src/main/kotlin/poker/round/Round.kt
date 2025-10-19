package poker.round

import poker.turn.TurnResult
import poker.user.User

data class Round(
    val id: Int? = null,
    val matchId: Int,
    val roundNumber: Int,
    val pot: Int,
    val players: List<User>,
    val turns: MutableList<TurnResult> = mutableListOf(),
    var winnerId: Int? = null,
)
