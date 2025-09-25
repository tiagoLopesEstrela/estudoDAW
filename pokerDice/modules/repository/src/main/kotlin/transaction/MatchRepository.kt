package transaction

import domain.poker.Match
import java.util.UUID

interface MatchRepository {
    fun insertMatch(match: Match)

    fun getMatchById(matchId: UUID): Match?

    fun updateMatch(match: Match)
}