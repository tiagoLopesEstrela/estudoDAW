package poker.model

import poker.round.Round

data class MatchStateOutputModel(
    val matchId: Int,
    val currentRound: Int,
    val status: String,
    val players: List<PlayerMatchOutputModel>, // <--- Lista SEGURA
    val rounds: List<Round>, // Se Round for um modelo seguro
)
