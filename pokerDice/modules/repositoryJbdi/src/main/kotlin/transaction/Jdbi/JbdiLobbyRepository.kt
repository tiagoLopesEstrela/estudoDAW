package transaction.Jdbi

import utils.Balance
import domain.poker.Lobby.Lobby
import domain.poker.PasswordValidationInfo
import domain.poker.user.User
import domain.poker.Player
import org.jdbi.v3.core.Handle
import transaction.Repository.LobbyRepository
import utils.Id
import utils.Name
import utils.Description
import utils.Rounds
import utils.ExpectedPlayers
import kotlin.time.Duration

class JbdiLobbyRepository(private val handle: Handle) : LobbyRepository {

    override fun createLobby(lobby: Lobby): Int {
        return handle.createUpdate(
            """
            INSERT INTO dbo.LOBBY (name, description, hostId, rounds, expectedPlayers, timeout)
            VALUES (:name, :description, :hostId, :rounds, :expectedPlayers, :timeout)
            """
        )
            .bind("name", lobby.name)
            .bind("description", lobby.description)
            .bind("hostId", lobby.host.id)
            .bind("rounds", lobby.rounds)
            .bind("expectedPlayers", lobby.expectedPlayers.count)
            .bind("timeout", lobby.timeout.inWholeMilliseconds)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()
    }

    override fun getLobbyById(id: Int): Lobby? {
        val lobbyRow = handle.createQuery(
            """
            SELECT * FROM dbo.LOBBY WHERE id = :id
            """
        )
            .bind("id", id)
            .mapTo(LobbyRow::class.java)
            .singleOrNull() ?: return null

        val players = handle.createQuery(
            """
            SELECT p.id, u.id as userId, u.name, p.balance
            FROM dbo.LOBBY_PLAYER lp
            JOIN dbo.PLAYER p ON lp.userId = p.userId
            JOIN dbo.USER u ON p.userId = u.id
            WHERE lp.lobbyId = :lobbyId
            """
        )
            .bind("lobbyId", id)
            .mapTo(PlayerRow::class.java)
            .list()
            .map { it.toPlayer() }

        val hostUser = handle.createQuery(
            """
            SELECT id, name, password_validation
            FROM dbo.USER
            WHERE id = :hostId
            """
        )
            .bind("hostId", lobbyRow.hostId)
            .mapTo(UserRow::class.java)
            .one()
            .toUser()

        return Lobby(
            id = Id(lobbyRow.id),
            name = Name(lobbyRow.name),
            host = hostUser,
            description = Description(lobbyRow.description ?: ""),
            rounds = Rounds(lobbyRow.rounds),
            players = players,
            expectedPlayers = ExpectedPlayers(lobbyRow.expectedPlayers),
            timeout = Duration.parse(lobbyRow.timeout.toString() + "ms")
        )
    }

    override fun listAvailableLobbies(): List<Lobby> {
        val lobbies = handle.createQuery(
            """
            SELECT * FROM dbo.LOBBY
            """
        ).mapTo(LobbyRow::class.java).list()

        return lobbies.mapNotNull { getLobbyById(it.id) }
    }

    override fun addPlayerToLobby(lobbyId: Int, userId: Int) {
        handle.createUpdate(
            """
            INSERT INTO dbo.LOBBY_PLAYER (lobbyId, userId)
            VALUES (:lobbyId, :userId)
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
        handle.createUpdate(
            """
            DELETE FROM dbo.LOBBY WHERE id = :lobbyId
            """
        )
            .bind("lobbyId", lobbyId)
            .execute()
        handle.createUpdate(
            """
            DELETE FROM dbo.LOBBY_PLAYER WHERE lobbyId = :lobbyId
            """
        )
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
        val timeout: Long
    )

    private data class PlayerRow(
        val userId: Int,
        val name: String,
        val balance: Int
    ) {
        fun toPlayer() = Player(
            user = User(userId, name, PasswordValidationInfo("")),
            balance = Balance(balance)
        )
    }

    private data class UserRow(
        val id: Int,
        val name: String,
        val password_validation: String
    ) {
        fun toUser() = User(id, name, PasswordValidationInfo(password_validation))
    }
}
