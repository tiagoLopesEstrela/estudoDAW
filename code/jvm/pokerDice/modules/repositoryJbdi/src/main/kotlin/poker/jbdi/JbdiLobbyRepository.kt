package poker.jbdi

import poker.lobby.Lobby
import poker.user.User
import org.jdbi.v3.core.Handle
import poker.PasswordValidationInfo
import poker.lobby.LobbyStatus
import transaction.repository.LobbyRepository
import poker.utils.ExpectedPlayers
import poker.utils.Id
import poker.utils.Name
import kotlin.time.Duration.Companion.milliseconds

class JbdiLobbyRepository(private val handle: Handle) : LobbyRepository {

    override fun createLobby(name: String, isPublic: Boolean, hostId: Int, rounds: Int , expectedPlayers: Int , ante: Int , timeout: Long ): Lobby {
        val id = handle.createUpdate(
            """
            INSERT INTO dbo.LOBBY (name, description, hostId, rounds, expectedPlayers, ante, state, timeout)
            VALUES (:name, :description, :hostId, :rounds, :expectedPlayers, :ante, 'OPEN', :timeout)
            """
        )
            .bind("name", name)
            .bind("description", if (isPublic) "public" else "private")
            .bind("hostId", hostId)
            .bind("rounds", rounds)
            .bind("expectedPlayers", expectedPlayers)
            .bind("ante", ante)
            .bind("timeout", timeout)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

        return getLobbyById(id) ?: error("Failed to load lobby after creation")
    }

    override fun getLobbyById(id: Int): Lobby? {
        val lobbyRow = handle.createQuery(
            """
            SELECT id, name, description, hostId, rounds, expectedPlayers, ante, state, COALESCE(timeout,0) AS timeout
            FROM dbo.LOBBY
            WHERE id = :id
            """
        )
            .bind("id", id)
            .mapTo(LobbyRow::class.java)
            .singleOrNull() ?: return null

        val hostUser = handle.createQuery(
            """
            SELECT id, name, password_validation, balance
            FROM dbo.USER
            WHERE id = :hostId
            """
        )
            .bind("hostId", lobbyRow.hostId)
            .map { rs, _, _ ->
                User(
                    id = rs.getInt("id"),
                    name = rs.getString("name"),
                    password = PasswordValidationInfo(rs.getString("password_validation")),
                    balance = rs.getInt("balance")
                )
            }
            .one()

        val players: List<User> = handle.createQuery(
            """
            SELECT u.id, u.name, u.password_validation, u.balance
            FROM dbo.LOBBY_PLAYER lp
            JOIN dbo.USER u ON u.id = lp.userId
            WHERE lp.lobbyId = :lobbyId
            """
        )
            .bind("lobbyId", id)
            .map { rs, _, _ ->
                User(
                    id = rs.getInt("id"),
                    name = rs.getString("name"),
                    password = PasswordValidationInfo(rs.getString("password_validation")),
                    balance = rs.getInt("balance")
                )
            }
            .list()

        val status = LobbyStatus.valueOf(lobbyRow.state)

        return Lobby(
            id = Id(lobbyRow.id),
            name = Name(lobbyRow.name),
            host = hostUser,
            description = lobbyRow.description ?: "",
            rounds = lobbyRow.rounds,
            players = players,
            expectedPlayers = ExpectedPlayers(lobbyRow.expectedPlayers),
            timeout = lobbyRow.timeout.milliseconds,
            ante = lobbyRow.ante,
            status = status
        )
    }

    override fun listAvailableLobbies(): List<Lobby> {
        val ids = handle.createQuery("SELECT id FROM dbo.LOBBY").mapTo(Int::class.java).list()
        return ids.mapNotNull { getLobbyById(it) }
    }

    override fun addPlayerToLobby(lobbyId: Int, userId: Int) {
        handle.createUpdate(
            """
            INSERT INTO dbo.LOBBY_PLAYER (lobbyId, userId)
            VALUES (:lobbyId, :userId)
            ON CONFLICT DO NOTHING
            """
        )
            .bind("lobbyId", lobbyId)
            .bind("userId", userId)
            .execute()

        updateLobbyStatus(lobbyId)
    }

    override fun removePlayerFromLobby(lobbyId: Int, userId: Int) {
        handle.createUpdate(
            """
            DELETE FROM dbo.LOBBY_PLAYER
            WHERE lobbyId = :lobbyId AND userId = :userId
            """
        )
            .bind("lobbyId", lobbyId)
            .bind("userId", userId)
            .execute()

        updateLobbyStatus(lobbyId)
    }

    override fun closeLobby(lobbyId: Int) {
        handle.createUpdate("UPDATE dbo.LOBBY SET state = 'CLOSED' WHERE id = :lobbyId")
            .bind("lobbyId", lobbyId)
            .execute()
    }

    override fun getLobbyByName(name: String): Lobby? {
        val id = handle.createQuery("SELECT id FROM dbo.LOBBY WHERE name = :name")
            .bind("name", name)
            .mapTo(Int::class.java)
            .singleOrNull()
        return id?.let { getLobbyById(it) }
    }

    private fun updateLobbyStatus(lobbyId: Int) {
        val playerCount = handle.createQuery("SELECT COUNT(*) FROM dbo.LOBBY_PLAYER WHERE lobbyId = :lobbyId")
            .bind("lobbyId", lobbyId)
            .mapTo(Int::class.java)
            .one()

        val expectedPlayers = handle.createQuery("SELECT expectedPlayers FROM dbo.LOBBY WHERE id = :lobbyId")
            .bind("lobbyId", lobbyId)
            .mapTo(Int::class.java)
            .one()

        val newState = when {
            playerCount >= expectedPlayers -> "FULL"
            else -> "OPEN"
        }

        handle.createUpdate("UPDATE dbo.LOBBY SET state = :state WHERE id = :lobbyId")
            .bind("state", newState)
            .bind("lobbyId", lobbyId)
            .execute()
    }

    private data class LobbyRow(
        val id: Int,
        val name: String,
        val description: String?,
        val hostId: Int,
        val rounds: Int,
        val expectedPlayers: Int,
        val ante: Int,
        val state: String,
        val timeout: Long
    )
}