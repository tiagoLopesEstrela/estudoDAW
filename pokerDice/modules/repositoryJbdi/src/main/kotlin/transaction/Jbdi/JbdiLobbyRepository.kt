package transaction.Jbdi

import domain.poker.Player
import domain.poker.lobby.Lobby
import domain.poker.user.User
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import transaction.repository.LobbyRepository
import utils.Description
import utils.ExpectedPlayers
import utils.Id
import utils.Name
import utils.Rounds
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class JbdiLobbyRepository(private val handle: Handle) : LobbyRepository {

    override fun createLobby(name: String, isPublic: Boolean, hostId: Int): Lobby {
        val defaultRounds = 5
        val defaultExpectedPlayers = 4
        val defaultTimeoutMs = 0L

        val id = handle.createUpdate(
            """
            INSERT INTO dbo.LOBBY (name, description, hostId, rounds, expectedPlayers, timeout)
            VALUES (:name, :description, :hostId, :rounds, :expectedPlayers, :timeout)
            """
        )
            .bind("name", name)
            .bind("description", if (isPublic) "public" else "private")
            .bind("hostId", hostId)
            .bind("rounds", defaultRounds)
            .bind("expectedPlayers", defaultExpectedPlayers)
            .bind("timeout", defaultTimeoutMs)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

        return getLobbyById(id) ?: error("Failed to load lobby after creation")
    }

    override fun getLobbyById(id: Int): Lobby? {
        val lobbyRow = handle.createQuery(
            """
            SELECT id, name, description, hostId, rounds, expectedPlayers, COALESCE(timeout,0) as timeout
            FROM dbo.LOBBY WHERE id = :id
            """
        )
            .bind("id", id)
            .mapTo(LobbyRow::class.java)
            .singleOrNull() ?: return null

        val hostUser = handle.createQuery(
            """
            SELECT id, name, password_validation as password
            FROM dbo.USER
            WHERE id = :hostId
            """
        )
            .bind("hostId", lobbyRow.hostId)
            .mapTo(User::class.java)
            .one()

        val players: List<Player> = handle.createQuery(
            """
            SELECT u.id, u.name, u.password_validation as password
            FROM dbo.LOBBY_PLAYER lp
            JOIN dbo.USER u ON u.id = lp.userId
            WHERE lp.lobbyId = :lobbyId
            """
        )
            .bind("lobbyId", id)
            .mapTo(User::class.java)
            .list()
            .map { user -> Player(user = user, balance = utils.Balance(0)) }

        return Lobby(
            id = Id(lobbyRow.id),
            name = Name(lobbyRow.name),
            host = hostUser,
            description = Description(lobbyRow.description ?: ""),
            rounds = Rounds(lobbyRow.rounds),
            players = players,
            expectedPlayers = ExpectedPlayers(lobbyRow.expectedPlayers),
            timeout = lobbyRow.timeout.milliseconds
        )
    }

    override fun listAvailableLobbies(): List<Lobby> {
        val ids = handle.createQuery(
            """
            SELECT id FROM dbo.LOBBY
            """
        ).mapTo(Int::class.java).list()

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
    }

    override fun closeLobby(lobbyId: Int) {
        handle.createUpdate("DELETE FROM dbo.LOBBY_PLAYER WHERE lobbyId = :lobbyId")
            .bind("lobbyId", lobbyId)
            .execute()
        handle.createUpdate("DELETE FROM dbo.LOBBY WHERE id = :lobbyId")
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

    private data class LobbyRow(
        val id: Int,
        val name: String,
        val description: String?,
        val hostId: Int,
        val rounds: Int,
        val expectedPlayers: Int,
        val timeout: Long
    )
}
