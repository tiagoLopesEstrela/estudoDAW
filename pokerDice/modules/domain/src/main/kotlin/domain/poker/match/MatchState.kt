package domain.poker.match

import domain.poker.Player
import domain.poker.round.Round

data class MatchState(
    val matchId: Int,
    val currentRound: Int,
    val status: MatchStatus,
    val players: List<Player>,
    val rounds: List<Round>
)