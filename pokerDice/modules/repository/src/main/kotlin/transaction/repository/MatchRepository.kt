package transaction.repository

import domain.poker.match.Match
import domain.poker.round.Round
import domain.poker.round.RoundResult
import domain.poker.turn.Turn
import domain.poker.turn.TurnResult

interface MatchRepository {
    fun createMatch(lobbyId: Int, hostId: Int): Match
    fun getMatchById(id: Int): Match?
    fun updateStatus(matchId: Int, status: String)
    fun addPlayerToMatch(matchId: Int, playerId: Int, balance: Int)
    fun createRound(round: Round): Int
    fun getRoundsByMatch(matchId: Int): List<Round>
    fun setRoundWinner(roundId: Int, playerId: Int)
    fun createTurn(turn: Turn): Int
    fun getTurnsByRound(roundId: Int): List<Turn>
    fun updateTurnFinalHand(turnId: Int, finalHand: String)
    fun saveRound(round: Round)
    fun saveTurn(turn: TurnResult)
    fun saveRoundResult(result: RoundResult)
}