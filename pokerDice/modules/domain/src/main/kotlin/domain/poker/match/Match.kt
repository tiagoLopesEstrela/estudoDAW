package domain.poker.match

import domain.poker.Player
import domain.poker.round.Round

//enum class MatchStatus {
//    WAITING, ONGOING, FINISHED
//}

data class Match(
    val id : Int,
    val lobbyId: Int,
    val players : List<Player>,
    val currentRound: Int = 0,
//    val status: MatchStatus = MatchStatus.WAITING,
    val rounds: List<Round> = emptyList()
)