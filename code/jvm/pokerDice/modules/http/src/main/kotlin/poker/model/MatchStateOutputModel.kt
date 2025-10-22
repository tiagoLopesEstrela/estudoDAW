package poker.model

data class MatchStateOutputModel(
    val matchId: Int,
    val currentRound: Int,
    val status: String,
    val players: List<PlayerMatchOutputModel>, // <--- Lista SEGURA
    val rounds: List<RoundOutputModel>,
)
