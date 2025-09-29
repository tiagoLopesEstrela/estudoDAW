package domain.poker.Match

import domain.poker.Player
import domain.poker.Round.Round

data class MatchState(
    val matchId: Int,
    val currentRound: Int,
    val status: MatchStatus,
    val players: List<Player>,
    val rounds: List<Round>
)