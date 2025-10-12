package poker.jbdi

import poker.match.Match
import poker.match.MatchStatus
import poker.round.Round
import poker.round.RoundResult
import poker.turn.Turn
import poker.turn.TurnResult
import transaction.repository.MatchRepository
import org.jdbi.v3.core.Handle

class JdbiMatchRepository(private val handle : Handle) : MatchRepository {

    override fun createMatch(lobbyId: Int, ante: Int, totalRounds: Int): Match {
        val matchId = handle.createUpdate(
            """
            INSERT INTO dbo.MATCH (lobbyId, currentRound, ante, totalRounds, status)
            VALUES (:lobbyId, 0, :ante, :totalRounds, :status)
            """
        )
            .bind("lobbyId", lobbyId)
            .bind("ante", ante)
            .bind("totalRounds", totalRounds)
            .bind("status", MatchStatus.ONGOING.name)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

        return getMatchById(matchId)!!
    }

    override fun getMatchById(id: Int): Match? =
        handle.createQuery(
            """
            SELECT id, lobbyId, currentRound, ante, totalRounds, status
            FROM dbo.MATCH
            WHERE id = :id
            """
        )
            .bind("id", id)
            .map { rs, _, _ ->
                Match(
                    id = rs.getInt("id"),
                    lobbyId = rs.getInt("lobbyId"),
                    players = emptyList(), // preencher via MATCH_PLAYER depois
                    currentRound = rs.getInt("currentRound"),
                    ante = rs.getInt("ante"),
                    totalRounds = rs.getInt("totalRounds"),
                    status = MatchStatus.valueOf(rs.getString("status"))
                )
            }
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

    override fun addPlayerToMatch(matchId: Int, playerId: Int) {
        handle.createUpdate(
            """
            INSERT INTO dbo.MATCH_PLAYER (match_id, user_id)
            VALUES (:matchId, :playerId)
            """
        )
            .bind("matchId", matchId)
            .bind("playerId", playerId)
            .execute()
    }

    override fun createRound(round: Round): Int =
        handle.createUpdate(
            """
            INSERT INTO dbo.ROUND (match_id, round_number, pot, winner_Id)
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

    override fun getRoundById(roundId: Int): Round? =
        handle.createQuery(
            """
            SELECT id, match_id, round_number, pot, winner_Id
            FROM dbo.ROUND
            WHERE id = :roundId
            """
        )
            .bind("roundId", roundId)
            .mapTo(Round::class.java)
            .singleOrNull()



    override fun getRoundsByMatch(matchId: Int): List<Round> =
        handle.createQuery(
            """
            SELECT id, match_id, round_number, pot, winner_Id
            FROM dbo.ROUND
            WHERE match_id = :matchId
            """
        )
            .bind("matchId", matchId)
            .mapTo(Round::class.java)
            .list()

    override fun setRoundWinner(roundId: Int, playerId: Int) {
        handle.createUpdate(
            """
            UPDATE dbo.ROUND
            SET winner_Id = :playerId
            WHERE id = :roundId
            """
        )
            .bind("playerId", playerId)
            .bind("roundId", roundId)
            .execute()
    }

    override fun createTurn(roundId: Int, turn: TurnResult): Int =
        handle.createUpdate(
            """
        INSERT INTO dbo.TURN (round_id, user_id, final_hand)
        VALUES (:roundId, :playerId, :finalHand)
        """
        )
            .bind("roundId", roundId)
            .bind("playerId", turn.playerId)
            .bind("finalHand", turn.finalHand)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getTurnsByRound(roundId: Int): List<Turn> =
        handle.createQuery(
            """
            SELECT id, round_id, user_id, final_hand, rolls_json, hand_rank, rolls_count
            FROM dbo.TURN
            WHERE round_id = :roundId
            """
        )
            .bind("roundId", roundId)
            .mapTo(Turn::class.java)
            .list()

    override fun saveRound(round: Round) {
        handle.createUpdate(
            """
            UPDATE dbo.ROUND
            SET pot = :pot, winner_Id = :winnerId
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
        SET final_hand = :finalHand, hand_rank = :handRank
        WHERE id = :id
        """
        )
            .bind("finalHand", turn.finalHand)
            .bind("handRank", turn.score) // ou converter score em string, se necessário
            .bind("id", turn.turnId)
            .execute()
    }

    override fun saveRoundResult(result: RoundResult) {
        handle.createUpdate(
            """
            UPDATE dbo.ROUND
            SET pot = :pot, winner_Id = :winnerId
            WHERE id = :roundId
            """
        )
            .bind("pot", result.pot)
            .bind("winnerId", result.winnerId)
            .bind("roundId", result.roundId)
            .execute()
    }
}