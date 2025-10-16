package poker

import poker.lobby.Lobby
import poker.lobby.LobbyDomain
import poker.lobby.LobbyStatus
import poker.user.User
import poker.utils.ExpectedPlayers
import poker.utils.Id
import poker.utils.Name
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LobbyDomainTests {

    private val domain = LobbyDomain()

    private val host = User(id = 1, name = "Host", password = PasswordValidationInfo("host123"), balance = 10)
    private val user2 = User(id = 2, name = "Alice", password = PasswordValidationInfo("alice123") ,balance = 10)
    private val user3 = User(id = 3, name = "Bob", password = PasswordValidationInfo("bob123"), balance = 10)

    private fun createLobby(
        players: List<User> = listOf(host),
        expectedPlayers: Int = 3,
        timeout: Long = 5000L
    ): Lobby {
        return Lobby(
            id = Id(1),
            name = Name("Test Lobby"),
            host = host,
            description = "Friendly game",
            rounds = 3,
            players = players,
            expectedPlayers = ExpectedPlayers(expectedPlayers),
            timeout = kotlin.time.Duration.parse("${timeout}ms"),
            ante = 1
        )
    }
    @Test
    fun `should add player to open lobby`() {
        val lobby = createLobby()
        val updated = domain.addPlayer(lobby, user2)

        assertEquals(2, updated.players.size)
        assertTrue(updated.players.contains(user2))
    }

    @Test
    fun `should not add player to full lobby`() {
        val lobby = createLobby(players = listOf(host, user2, user3))
        assertFailsWith<IllegalArgumentException> {
            domain.addPlayer(lobby, User(4, "Extra", PasswordValidationInfo("pw"), 10))
        }
    }

    @Test
    fun `should remove player from lobby`() {
        val lobby = createLobby(players = listOf(host, user2, user3))
        val updated = domain.removePlayer(lobby, user2.id)

        assertEquals(2, updated.players.size)
        assertFalse(updated.players.any { it.id == user2.id })
    }

    @Test
    fun `host can close lobby`() {
        val lobby = createLobby()
        val closed = domain.deleteLobby(lobby, host.id)

        assertEquals(LobbyStatus.CLOSED, closed.status)
    }

    @Test
    fun `non-host cannot close lobby`() {
        val lobby = createLobby()
        assertFailsWith<IllegalArgumentException> {
            domain.deleteLobby(lobby, user2.id)
        }
    }

    @Test
    fun `can start match when full`() {
        val lobby = createLobby(players = listOf(host, user2, user3))
        val canStart = domain.canStartMatch(lobby, currentTime = 10000L)
        assertTrue(canStart)
    }

    @Test
    fun `can start match after timeout with minimum players`() {
        val lobby = createLobby(players = listOf(host, user2), expectedPlayers = 4, timeout = 5000L)
        val canStart = domain.canStartMatch(lobby, currentTime = 6000L)
        assertTrue(canStart)
    }

    @Test
    fun `cannot start match if not enough players or timeout not reached`() {
        val lobby = createLobby(players = listOf(host), expectedPlayers = 3, timeout = 5000L)
        val canStart = domain.canStartMatch(lobby, currentTime = 1000L)
        assertFalse(canStart)
    }
}