package transaction.Repository

import domain.poker.Match
import domain.poker.Round
import domain.poker.Turn
import java.util.UUID

interface MatchRepository {
    fun createMatch(match: Match): Int
    fun getMatchById(id: Int): Match?
    fun updateStatus(matchId: Int, status: String)
    fun addPlayerToMatch(matchId: Int, playerId: Int, balance: Int)
    fun createRound(round: Round): Int
    fun getRoundsByMatch(matchId: Int): List<Round>
    fun setRoundWinner(roundId: Int, playerId: Int)
    fun createTurn(turn: Turn): Int
    fun getTurnsByRound(roundId: Int): List<Turn>
    fun updateTurnFinalHand(turnId: Int, finalHand: String)
}