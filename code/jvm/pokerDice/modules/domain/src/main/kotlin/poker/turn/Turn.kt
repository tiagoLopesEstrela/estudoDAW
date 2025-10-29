package poker.turn

data class Turn(
    val id: Int? = null,
    val roundNumber: Int,
    val playerId: Int,
    val finalHand: String? = null,
)
