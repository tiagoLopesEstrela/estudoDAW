package poker.services

import org.jdbi.v3.core.Jdbi
import org.junit.jupiter.api.Assertions.assertEquals
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import poker.LobbyError
import poker.LobbyServices
import poker.MatchServices
import poker.TestClock
import poker.UsersServices
import poker.jdbi.JdbiTransactionManager
import poker.lobby.Lobby
import poker.lobby.LobbyDomain
import poker.match.DiceAction
import poker.match.MatchDomain
import poker.match.MatchStatus
import poker.user.Sha256TokenEncoder
import poker.user.UserDomain
import poker.user.UserDomainConfig
import poker.utils.Either
import kotlin.math.absoluteValue
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class MatchAndLobbyServicesTests {
    @Test
    fun `can create lobby, list, get by id and join until full`() {
        TestClock()
        val transactionManager = JdbiTransactionManager(jdbi)
        val lobbyDomain = LobbyDomain()
        val services = LobbyServices(transactionManager, lobbyDomain)
        val hostName = newTestUserName()
        val hostId = createUserInDb(hostName, "HostPass1!")

        val u1 = newTestUserName()
        val u1Id = createUserInDb(u1, "Passw0rd!")
        val u2 = newTestUserName()
        val u2Id = createUserInDb(u2, "Passw0rd2!")

        val lobbyName = "lobby-${Random.nextLong().absoluteValue}"
        val createResult =
            services.createLobby(
                name = lobbyName,
                isPublic = true,
                hostId = hostId,
                rounds = 3,
                expectedPlayers = 3,
                ante = 1,
                timeout = 0L,
            )

        val lobby =
            when (createResult) {
                is Either.Left<*> -> fail("Create lobby failed: ${(createResult as Either.Left<*>).value}")
                is Either.Right<*> -> (createResult as Either.Right<*>).value as Lobby
            }
        assertEquals(lobbyName, lobby.name.name)

        val listed = services.listAvailableLobbies()
        when (listed) {
            is Either.Left<*> -> fail("Expected at least one lobby")
            is Either.Right<List<Lobby>> -> {
                assertTrue(listed.value.isNotEmpty())
            }
        }

        val byId = services.getLobbyById(lobby.id.id)
        when (byId) {
            is Either.Left<*> -> fail("Get lobby by id failed")
            is Either.Right<Lobby> -> {
                val loaded = byId.value
                assertEquals(lobbyName, loaded.name.name)
            }
        }

        val join1 = services.joinLobby(lobby.id.id, u1Id)
        when (join1) {
            is Either.Left<*> -> fail("Join failed for user1: ${(join1 as Either.Left<*>).value}")
            is Either.Right<*> -> {}
        }
        val join2 = services.joinLobby(lobby.id.id, u2Id)
        when (join2) {
            is Either.Left<*> -> fail("Join failed for user2: ${(join2 as Either.Left<*>).value}")
            is Either.Right<*> -> {}
        }

        val extraUser = newTestUserName()
        val extraId = createUserInDb(extraUser, "Another1!")
        val joinExtra = services.joinLobby(lobby.id.id, extraId)
        when (joinExtra) {
            is Either.Left<*> -> {
                val err = joinExtra.value
                assertTrue(err is LobbyError.LobbyFull, "Expected LobbyFull, got $err")
            }
            is Either.Right<*> -> fail("Expected join to fail due to full lobby")
        }
    }

    @Test
    fun `host leaving closes lobby and removes players`() {
        TestClock()
        val transactionManager = JdbiTransactionManager(jdbi)
        val lobbyDomain = LobbyDomain()
        val services = LobbyServices(transactionManager, lobbyDomain)

        val hostName = newTestUserName()
        val hostId = createUserInDb(hostName, "HostPass22!")
        val p1 = newTestUserName()
        val p1Id = createUserInDb(p1, "P11pass!")
        val p2 = newTestUserName()
        val p2Id = createUserInDb(p2, "P22pass!")

        val lobbyName = "lobby-${Random.nextLong().absoluteValue}"
        val created =
            services.createLobby(
                name = lobbyName,
                isPublic = true,
                hostId = hostId,
                rounds = 2,
                expectedPlayers = 3,
                ante = 1,
                timeout = 0L,
            )

        val lobby =
            when (created) {
                is Either.Right<*> -> created.value as Lobby
                is Either.Left<*> -> fail("Failed to create lobby: ${(created as Either.Left<*>).value}")
            }
        services.joinLobby(lobby.id.id, p1Id)
        services.joinLobby(lobby.id.id, p2Id)
        val leave = services.leaveLobby(lobby.id.id, hostId)
        when (leave) {
            is Either.Left<*> -> fail("Host failed to leave: ${(leave as Either.Left<*>).value}")
            is Either.Right<*> -> {}
        }
        val after = services.getLobbyById(lobby.id.id)
        when (after) {
            is Either.Left<*> -> {
                val err = after.value
                assertTrue(err is poker.LobbyError.LobbyNotFound, "Expected LobbyNotFound, got $err")
            }
            is Either.Right<*> -> fail("Expected lobby to be deleted")
        }
    }

    @Test
    fun `full match flow with rerolls and guaranteed winner`() {
        val testClock = TestClock()
        val transactionManager = JdbiTransactionManager(jdbi)
        val lobbyDomain = LobbyDomain()
        val matchDomain = MatchDomain()
        val lobbyServices = LobbyServices(transactionManager, lobbyDomain)
        val matchServices = MatchServices(transactionManager, matchDomain, lobbyDomain)

        val hostId = createUserInDb(newTestUserName(), "StrongPass1!")
        val p1Id = createUserInDb(newTestUserName(), "StrongPass2!")
        val p2Id = createUserInDb(newTestUserName(), "StrongPass3!")

        val ante = 1
        val totalRounds = 3

        val lobbyName = "lobby-${Random.nextLong().absoluteValue}"
        val createLobbyResult =
            lobbyServices.createLobby(
                name = lobbyName,
                isPublic = true,
                hostId = hostId,
                rounds = totalRounds,
                expectedPlayers = 3,
                ante = ante,
                timeout = 0L,
            )
        val lobby = (createLobbyResult as Either.Right).value

        listOf(p1Id, p2Id).forEach { userId ->
            val joinResult = lobbyServices.joinLobby(lobby.id.id, userId)
            assert(joinResult is Either.Right) { "Join failed for user $userId" }
        }

        var matchResult = matchServices.createMatch(lobby.id.id)
        var match = (matchResult as Either.Right).value
        assertEquals(match.lobbyId, lobby.id.id)

        while (!matchDomain.isMatchFinished(match)) {
            val roundResult = matchServices.startRound(match.id)
            val round = (roundResult as Either.Right).value

            println("\n--- Round ${round.roundNumber} ---")
            println("Players: ${round.players.map { "Player ${it.id} (€${it.balance})" }.joinToString(", ")}")

            val sortedPlayers = round.players.sortedWith(compareBy({ it.id != hostId }, { it.id }))
            sortedPlayers.forEach { player ->
                val action = DiceAction(emptyList(), rolls = 2)
                val turnResult = matchServices.playTurn(round.id!!, player.id, action)
                val turn = (turnResult as Either.Right).value
                println("Player ${player.id} rolled: ${turn.finalHand} (score: ${turn.score})")
            }

            val endRoundResult = matchServices.endRound(match.id, round.id!!)
            val roundRes = (endRoundResult as Either.Right).value

            match = matchServices.getMatchById(match.id)!!

            println("Winner: Player ${roundRes.winnerId} wins pot of €${roundRes.pot}")
            println("Remaining players: ${match.players.size}")

            assertNotNull(roundRes.winnerId)
            assertTrue(roundRes.pot >= ante)
        }

        val finalMatch = matchServices.getMatchById(match.id)!!

        println("\n=== MATCH FINISHED ===")
        println("Total rounds played: ${finalMatch.currentRound}")
        println("Final standings:")
        finalMatch.players.sortedByDescending { it.balance }.forEach {
            println("  Player ${it.id}: €${it.balance}")
        }

        assertEquals(MatchStatus.FINISHED, finalMatch.status)
        assertTrue(finalMatch.currentRound >= totalRounds || finalMatch.players.size <= 1)
    }

    companion object {
        private val jdbi =
            Jdbi.create(
                PGSimpleDataSource().apply {
                    setURL("jdbc:postgresql://localhost:5432/daw?user=postgres&password=tubarao&currentSchema=dbo")
                },
            )

        private fun newTestUserName() = "user-${Random.nextLong().absoluteValue}"

        private fun createUserInDb(
            name: String,
            password: String,
        ): Int {
            val tm = JdbiTransactionManager(jdbi)
            val usersDomain =
                UserDomain(
                    BCryptPasswordEncoder(),
                    Sha256TokenEncoder(),
                    UserDomainConfig(
                        tokenSizeInBytes = 256 / 8,
                        tokenTtl = 30.days,
                        tokenRollingTtl = 30.minutes,
                        maxTokensPerUser = 3,
                        minPasswordLength = 6,
                    ),
                )
            val usersServices = UsersServices(tm, usersDomain, TestClock())
            val res = usersServices.register(name, password)
            return when (res) {
                is Either.Left<*> -> throw RuntimeException("Failed to create test user: ${(res as Either.Left<*>).value}")
                is Either.Right<Int> -> res.value
            }
        }
    }
}
