package poker.match

import poker.round.Round
import poker.user.User

enum class MatchStatus {
    ONGOING,
    FINISHED
}

data class Match(
    val id : Int,
    val lobbyId: Int,
    var players : List<User>,
    var currentRound: Int = 0,
    val ante: Int,
    val totalRounds: Int,
    var status: MatchStatus = MatchStatus.ONGOING,
    val rounds: MutableList<Round> = mutableListOf(),
)