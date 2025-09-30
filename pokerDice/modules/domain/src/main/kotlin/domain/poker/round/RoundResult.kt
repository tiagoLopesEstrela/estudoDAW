package domain.poker.round

data class RoundResult(
    val roundId: Int,
    val winnerId: Int,
    val pot: Int
)