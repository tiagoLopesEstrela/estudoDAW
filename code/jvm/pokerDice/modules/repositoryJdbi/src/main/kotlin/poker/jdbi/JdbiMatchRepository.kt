package poker.jdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.mapper.RowMapper
import org.jdbi.v3.core.statement.StatementContext
import poker.PasswordValidationInfo
import poker.match.Match
import poker.match.MatchStatus
import poker.round.Round
import poker.round.RoundResult
import poker.turn.Turn
import poker.turn.TurnResult
import poker.user.User
import transaction.repository.MatchRepository

class JdbiMatchRepository(
    private val handle: Handle,
) : MatchRepository {
    override fun createMatch(
        lobbyId: Int,
        ante: Int,
        totalRounds: Int,
    ): Match {
        val matchId =
            handle
                .createUpdate(
                    """
            INSERT INTO dbo.MATCH (lobbyId, currentRound, ante, totalRounds, status)
            VALUES (:lobbyId, 0, :ante, :totalRounds, :status)
            """,
                ).bind("lobbyId", lobbyId)
                .bind("ante", ante)
                .bind("totalRounds", totalRounds)
                .bind("status", MatchStatus.NOT_STARTED.name)
                .executeAndReturnGeneratedKeys("id")
                .mapTo(Int::class.java)
                .one()

        return getMatchById(matchId)!!
    }

    override fun getMatchById(id: Int): Match? {
        val match =
            handle
                .createQuery(
                    """
            SELECT id, lobbyId, currentRound, ante, totalRounds, status
            FROM dbo.MATCH
            WHERE id = :id
            """,
                ).bind("id", id)
                .map { rs, _, _ ->
                    Match(
                        id = rs.getInt("id"),
                        lobbyId = rs.getInt("lobbyId"),
                        players = emptyList(),
                        currentRound = rs.getInt("currentRound"),
                        ante = rs.getInt("ante"),
                        totalRounds = rs.getInt("totalRounds"),
                        status = MatchStatus.valueOf(rs.getString("status")),
                    )
                }.singleOrNull()

        if (match != null) {
            val players =
                handle
                    .createQuery(
                        """
                SELECT u.id, u.name, u.password_validation, u.balance
                FROM dbo.USER u
                INNER JOIN dbo.MATCH_PLAYER mp ON mp.user_id = u.id
                WHERE mp.match_id = :matchId
                ORDER BY u.id
                """,
                    ).bind("matchId", id)
                    .map(UserRowMapper())
                    .list()

            // CORREÇÃO CRÍTICA: Carregar as rondas e injetá-las no objeto Match
            val rounds = getRoundsByMatch(id)

            return match.copy(players = players, rounds = rounds.toMutableList())
        }

        return null
    }

    override fun getMatchByLobbyId(lobbyId: Int): Match? {
        val matchId =
            handle
                .createQuery("SELECT id FROM dbo.MATCH WHERE lobbyId = :lobbyId")
                .bind("lobbyId", lobbyId)
                .mapTo(Int::class.java)
                .singleOrNull()

        return matchId?.let { getMatchById(it) }
    }

    override fun updateStatus(
        matchId: Int,
        status: String,
    ) {
        handle
            .createUpdate(
                """
            UPDATE dbo.MATCH
            SET status = :status
            WHERE id = :matchId
            """,
            ).bind("status", status)
            .bind("matchId", matchId)
            .execute()
    }

    override fun updateMatch(match: Match) {
        handle
            .createUpdate(
                """
            UPDATE dbo.MATCH
            SET currentRound = :currentRound, status = :status
            WHERE id = :matchId
            """,
            ).bind("currentRound", match.currentRound)
            .bind("status", match.status.name)
            .bind("matchId", match.id)
            .execute()
    }

    override fun addPlayerToMatch(
        matchId: Int,
        playerId: Int,
    ) {
        handle
            .createUpdate(
                """
            INSERT INTO dbo.MATCH_PLAYER (match_id, user_id)
            VALUES (:matchId, :playerId)
            """,
            ).bind("matchId", matchId)
            .bind("playerId", playerId)
            .execute()
    }

    override fun removePlayerFromMatch(
        matchId: Int,
        playerId: Int,
    ) {
        handle
            .createUpdate(
                """
            DELETE FROM dbo.MATCH_PLAYER
            WHERE match_id = :matchId AND user_id = :playerId
            """,
            ).bind("matchId", matchId)
            .bind("playerId", playerId)
            .execute()
    }

    override fun createRound(round: Round): Int =
        handle
            .createUpdate(
                """
            INSERT INTO dbo.ROUND (match_id, round_number, pot, winner_Id, curr_player_id)
            VALUES (:matchId, :roundNumber, :pot, :winnerId, :currPlayerId)
            """,
            ).bind("matchId", round.matchId)
            .bind("roundNumber", round.roundNumber)
            .bind("pot", round.pot)
            .bind("winnerId", round.winnerId)
            .bind("currPlayerId", round.currPlayerId)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getRoundById(roundId: Int): Round? {
        val round =
            handle
                .createQuery(
                    "SELECT id, match_id, round_number, pot, winner_id, curr_player_id FROM dbo.ROUND WHERE id = :roundId",
                ).bind("roundId", roundId)
                .map(RoundRowMapper())
                .singleOrNull() ?: return null

        val players =
            handle
                .createQuery(
                    """
            SELECT u.id, u.name, u.password_validation, u.balance
            FROM dbo.USER u
            INNER JOIN dbo.MATCH_PLAYER mp ON mp.user_id = u.id
            WHERE mp.match_id = :matchId
            ORDER BY u.id
            """,
                ).bind("matchId", round.matchId)
                .map(UserRowMapper())
                .list()

        val turns =
            handle
                .createQuery(
                    """
            SELECT id, round_id, user_id, final_hand, hand_rank
            FROM dbo.TURN
            WHERE round_id = :roundId
            ORDER BY id
            """,
                ).bind("roundId", roundId)
                .map { rs, _ ->
                    TurnResult(
                        turnId = rs.getInt("id"),
                        playerId = rs.getInt("user_id"),
                        finalHand = rs.getString("final_hand") ?: "",
                        score = rs.getInt("hand_rank"),
                    )
                }.list()

        return round.copy(players = players, turns = turns.toMutableList())
    }

    override fun getRoundsByMatch(matchId: Int): List<Round> {
        // 1. Carrega as rondas base da base de dados
        val baseRounds =
            handle
                .createQuery(
                    """
        SELECT id, match_id, round_number, pot, winner_id, curr_player_id
        FROM dbo.ROUND
        WHERE match_id = :matchId
        ORDER BY id
        """,
                ).bind("matchId", matchId)
                .map(RoundRowMapper())
                .list()

        // 2. Carrega os jogadores da partida UMA VEZ para ser mais eficiente
        val playersForMatch =
            handle
                .createQuery(
                    """
        SELECT u.id, u.name, u.password_validation, u.balance
        FROM dbo.USER u
        INNER JOIN dbo.MATCH_PLAYER mp ON mp.user_id = u.id
        WHERE mp.match_id = :matchId
        ORDER BY u.id
        """,
                ).bind("matchId", matchId)
                .map(UserRowMapper())
                .list()

        // 3. Usa .map para construir a lista final de rondas, agora com jogadores e turnos
        return baseRounds.map { round ->
            val turns =
                handle
                    .createQuery(
                        """
            SELECT id, round_id, user_id, final_hand, hand_rank
            FROM dbo.TURN
            WHERE round_id = :roundId
            ORDER BY id
            """,
                    ).bind("roundId", round.id)
                    .map { rs, _ ->
                        TurnResult(
                            turnId = rs.getInt("id"),
                            playerId = rs.getInt("user_id"),
                            finalHand = rs.getString("final_hand") ?: "",
                            score = rs.getInt("hand_rank"),
                        )
                    }.list()

            // Devolve uma CÓPIA da ronda com as listas de jogadores e turnos preenchidas
            round.copy(
                players = playersForMatch,
                turns = turns.toMutableList(),
            )
        }
    }

    override fun setRoundWinner(
        roundId: Int,
        playerId: Int,
    ) {
        handle
            .createUpdate(
                """
            UPDATE dbo.ROUND
            SET winner_Id = :playerId
            WHERE id = :roundId
            """,
            ).bind("playerId", playerId)
            .bind("roundId", roundId)
            .execute()
    }

    override fun saveRound(round: Round) {
        handle
            .createUpdate(
                """
        UPDATE dbo.ROUND
        SET 
            pot = :pot, 
            winner_id = :winnerId,
            curr_player_id = :currPlayerId 
        WHERE id = :id
        """,
            )
            .bind("pot", round.pot)
            .bind("winnerId", round.winnerId)
            .bind("currPlayerId", round.currPlayerId)
            .bind("id", round.id)
            .execute()
    }

    override fun saveRoundResult(result: RoundResult) {
        handle
            .createUpdate(
                """
            UPDATE dbo.ROUND
            SET 
                pot = :pot, 
                winner_Id = :winnerId,
            WHERE id = :roundId
            """,
            ).bind("pot", result.pot)
            .bind("winnerId", result.winnerId)
            .bind("roundId", result.roundId)
            .execute()
    }

    override fun createTurn(
        roundId: Int,
        turn: TurnResult,
    ): Int =
        handle
            .createUpdate(
                """
            INSERT INTO dbo.TURN (round_id, user_id, final_hand, hand_rank)
            VALUES (:roundId, :playerId, :finalHand, :handRank)
            """,
            ).bind("roundId", roundId)
            .bind("playerId", turn.playerId)
            .bind("finalHand", turn.finalHand)
            .bind("handRank", turn.score)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getTurnsByRound(roundId: Int): List<Turn> =
        handle
            .createQuery(
                """
            SELECT id, round_id, user_id, final_hand, rolls_json, hand_rank, rolls_count
            FROM dbo.TURN
            WHERE round_id = :roundId
            """,
            ).bind("roundId", roundId)
            .map(TurnRowMapper())
            .list()

    override fun saveTurn(turn: TurnResult) {
        handle
            .createUpdate(
                """
            UPDATE dbo.TURN
            SET final_hand = :finalHand, hand_rank = :handRank
            WHERE id = :id
            """,
            ).bind("finalHand", turn.finalHand)
            .bind("handRank", turn.score)
            .bind("id", turn.turnId)
            .execute()
    }

    private class UserRowMapper : RowMapper<User> {
        override fun map(
            rs: java.sql.ResultSet,
            ctx: StatementContext,
        ): User =
            User(
                id = rs.getInt("id"),
                name = rs.getString("name"),
                password = PasswordValidationInfo(rs.getString("password_validation")),
                balance = rs.getInt("balance"),
            )
    }

    private class RoundRowMapper : RowMapper<Round> {
        override fun map(
            rs: java.sql.ResultSet,
            ctx: StatementContext,
        ): Round =
            Round(
                id = rs.getInt("id"),
                matchId = rs.getInt("match_id"),
                roundNumber = rs.getInt("round_number"),
                pot = rs.getInt("pot"),
                players = emptyList(),
                turns = mutableListOf(),
                winnerId = rs.getObject("winner_id") as? Int,
                currPlayerId = rs.getObject("curr_player_id") as? Int,
            )
    }

    private inner class TurnRowMapper : RowMapper<Turn> {
        override fun map(
            rs: java.sql.ResultSet,
            ctx: StatementContext,
        ): Turn =
            Turn(
                id = rs.getInt("id"),
                roundId = rs.getInt("round_id"),
                playerId = rs.getInt("user_id"),
                finalHand = rs.getString("final_hand"),
            )
    }
}
