package transaction.jbdi

import domain.poker.match.Match
import domain.poker.match.MatchStatus
import domain.poker.round.Round
import domain.poker.round.RoundResult
import domain.poker.turn.Turn
import domain.poker.turn.TurnResult
import transaction.repository.MatchRepository
import org.jdbi.v3.core.Handle

class JdbiMatchRepository(private val handle : Handle) : MatchRepository {

    override fun createMatch(lobbyId: Int, hostId: Int): Match {
        val matchId = handle.createUpdate(
            """
        INSERT INTO dbo.MATCH (lobbyId, currentRound, status)
        VALUES (:lobbyId, :currentRound, :status)
        """
        )
            .bind("lobbyId", lobbyId)
            .bind("currentRound", 0)
            .bind("status", MatchStatus.WAITING.name)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()
        return getMatchById(matchId)!!
    }

    override fun getMatchById(id: Int): Match? =
        handle.createQuery(
            """
        SELECT id, lobbyId, currentRound, status
        FROM dbo.MATCH
        WHERE id = :id
        """
        )
            .bind("id", id)
            .mapTo(Match::class.java)
            .singleOrNull()

    override fun updateStatus(matchId: Int, status: String) {
        handle.createUpdate(
            """
        UPDATE dbo.MATCH
        SET status = :status
        WHERE id = :matchId
        """
        )
            .bind("status", status)
            .bind("matchId", matchId)
            .execute()
    }

    override fun addPlayerToMatch(matchId: Int, playerId: Int, balance: Int) {
        handle.createUpdate(
            """
        INSERT INTO dbo.MATCH_PLAYER (matchId, playerId, balance)
        VALUES (:matchId, :playerId, :balance)
        """
        )
            .bind("matchId", matchId)
            .bind("playerId", playerId)
            .bind("balance", balance)
            .execute()
    }

    override fun createRound(round: Round): Int =
        handle.createUpdate(
            """
        INSERT INTO dbo.ROUND (matchId, roundNumber, pot, winnerId)
        VALUES (:matchId, :roundNumber, :pot, :winnerId)
        """
        )
            .bind("matchId", round.matchId)
            .bind("roundNumber", round.roundNumber)
            .bind("pot", round.pot)
            .bind("winnerId", round.winnerId)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getRoundsByMatch(matchId: Int): List<Round> =
        handle.createQuery(
            """
        SELECT id, matchId, roundNumber, pot, winnerId
        FROM dbo.ROUND
        WHERE matchId = :matchId
        """
        )
            .bind("matchId", matchId)
            .mapTo(Round::class.java)
            .list()

    override fun setRoundWinner(roundId: Int, playerId: Int) {
        handle.createUpdate(
            """
        UPDATE dbo.ROUND
        SET winnerId = :playerId
        WHERE id = :roundId
        """
        )
            .bind("playerId", playerId)
            .bind("roundId", roundId)
            .execute()
    }

    override fun createTurn(turn: Turn): Int =
        handle.createUpdate(
            """
        INSERT INTO dbo.TURN (roundId, playerId, finalHand)
        VALUES (:roundId, :playerId, :finalHand)
        """
        )
            .bind("roundId", turn.roundId)
            .bind("playerId", turn.playerId)
            .bind("finalHand", turn.finalHand)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getTurnsByRound(roundId: Int): List<Turn> =
        handle.createQuery(
            """
        SELECT id, roundId, playerId, finalHand
        FROM dbo.TURN
        WHERE roundId = :roundId
        """
        )
            .bind("roundId", roundId)
            .mapTo(Turn::class.java)
            .list()

    override fun updateTurnFinalHand(turnId: Int, finalHand: String) {
        handle.createUpdate(
            """
        UPDATE dbo.TURN
        SET finalHand = :finalHand
        WHERE id = :turnId
        """
        )
            .bind("finalHand", finalHand)
            .bind("turnId", turnId)
            .execute()

    }

    override fun saveRound(round: Round) {
        handle.createUpdate(
            """
        UPDATE dbo.ROUND
        SET pot = :pot, winnerId = :winnerId
        WHERE id = :id
        """
        )
            .bind("pot", round.pot)
            .bind("winnerId", round.winnerId)
            .bind("id", round.id)
            .execute()
    }

    override fun saveTurn(turn: TurnResult) {
        handle.createUpdate(
            """
        UPDATE dbo.TURN
        SET finalHand = :finalHand
        WHERE id = :id
        """
        )
            .bind("finalHand", turn.finalHand)
            .bind("id", turn.turnId)
            .execute()
    }
    override fun saveRoundResult(result: RoundResult) {
        handle.createUpdate(
            """
        UPDATE dbo.ROUND
        SET pot = :pot, winnerId = :winnerId
        WHERE id = :roundId
        """
        )
            .bind("pot", result.pot)
            .bind("winnerId", result.winnerId)
            .bind("roundId", result.roundId)
            .execute()
    }
}