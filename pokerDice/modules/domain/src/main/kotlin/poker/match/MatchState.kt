package poker.match

import poker.poker.Player
import poker.round.Round

data class MatchState(
    val matchId: Int,
    val currentRound: Int,
    val status: MatchStatus,
    val players: List<Player>,
    val rounds: List<Round>
)