package domain.poker.Round

data class RoundResult(
    val roundId: Int,
    val winnerId: Int,
    val pot: Int
)