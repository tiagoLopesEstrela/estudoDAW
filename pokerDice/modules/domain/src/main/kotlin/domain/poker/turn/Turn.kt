package domain.poker.turn

data class Turn(
    val id: Int? = null,
    val roundId: Int,
    val playerId: Int,
    val finalHand: String? = null
)