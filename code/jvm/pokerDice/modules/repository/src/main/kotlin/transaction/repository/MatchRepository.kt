package transaction.repository

import poker.match.Match
import poker.round.Round
import poker.round.RoundResult
import poker.turn.Turn
import poker.turn.TurnResult

interface MatchRepository {
    fun createMatch(
        lobbyId: Int,
        ante: Int,
        totalRounds: Int,
    ): Match

    fun getMatchById(id: Int): Match?

    fun getMatchByLobbyId(lobbyId: Int): Match?

    fun updateStatus(
        matchId: Int,
        status: String,
    )

    fun updateMatch(match: Match)

    fun addPlayerToMatch(
        matchId: Int,
        playerId: Int,
    )

    fun removePlayerFromMatch(
        matchId: Int,
        playerId: Int,
    )

    fun createRound(round: Round): Int

    fun getRoundById(roundId: Int): Round?

    fun getRoundsByMatch(matchId: Int): List<Round>

    fun setRoundWinner(
        roundId: Int,
        playerId: Int,
    )

    fun saveRound(
        round: Round,
        lobbyHostId: Int,
    ): Round

    fun saveRoundResult(result: RoundResult)

    fun createTurn(
        roundId: Int,
        turn: TurnResult,
    ): Int

    fun getTurnsByRound(roundId: Int): List<Turn>

    fun saveTurn(turn: TurnResult)
}