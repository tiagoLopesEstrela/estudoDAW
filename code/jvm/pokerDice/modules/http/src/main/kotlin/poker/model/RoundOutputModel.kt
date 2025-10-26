package poker.model

// Modelo simples só com os dados que a API precisa de mostrar
data class RoundOutputModel(
    val roundNumber: Int,
    val pot: Int,
    val winnerId: Int?,
    val currentPlayerId: Int?,
    val turns: List<TurnResultOutputModel>,
)
