package poker.services

import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import poker.TestClock
import poker.TokenExternalInfo
import poker.UsersServices
import poker.jdbi.JdbiTransactionManager
import poker.user.Sha256TokenEncoder
import poker.user.UserDomain
import poker.user.UserDomainConfig
import poker.utils.Either
import kotlin.math.absoluteValue
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class UserServicesTest {
    @Test
    fun `can create user, token, and retrieve by token`() {
        val testClock = TestClock()
        val services = createUsersService(testClock)

        val username = newTestUserName()
        val password = "Luka123467!"

        val createUserResult = services.register(username, password)
        val userId: Int =
            when (createUserResult) {
                is Either.Left<*> -> fail("User creation failed: ${createUserResult.value}")
                is Either.Right<Int> -> createUserResult.value
            }
        assertTrue(userId > 0)

        val tokenResult = services.createToken(username, password)
        val tokenExternal: TokenExternalInfo =
            when (tokenResult) {
                is Either.Left<*> -> fail("Token creation failed: ${tokenResult.value}")
                is Either.Right<TokenExternalInfo> -> tokenResult.value
            }

        val tokenValue = tokenExternal.tokenValue
        val user = services.getUserByToken(tokenValue)
        assertNotNull(user)
        assertEquals(username, user.name)
    }

    @Test
    fun `token is valid during rolling period but expires after absolute TTL`() {
        val testClock = TestClock()
        val tokenTtl = 90.minutes
        val tokenRollingTtl = 30.minutes
        val services = createUsersService(testClock, tokenTtl, tokenRollingTtl)

        val username = newTestUserName()
        val password = "Lukita132234!"

        val createUserResult = services.register(username, password)
        when (createUserResult) {
            is Either.Left<*> -> fail("User creation failed")
            is Either.Right<*> -> {}
        }

        val tokenResult = services.createToken(username, password)
        val tokenExternal: TokenExternalInfo =
            when (tokenResult) {
                is Either.Left<*> -> fail("Token creation failed")
                is Either.Right<TokenExternalInfo> -> tokenResult.value
            }

        val tokenValue = tokenExternal.tokenValue
        val startTime = testClock.now()
        while (true) {
            testClock.advance(tokenRollingTtl - 1.seconds)
            if (services.getUserByToken(tokenValue) == null) break
        }

        assertTrue((testClock.now() - startTime) > tokenTtl)
    }

    @Test
    fun `can limit the number of tokens per user`() {
        val testClock = TestClock()
        val maxTokens = 5
        val services = createUsersService(testClock, maxTokensPerUser = maxTokens)

        val username = newTestUserName()
        val password = "Luka12333!"
        val registerResult = services.register(username, password)
        when (registerResult) {
            is Either.Left<*> -> fail("User creation failed")
            is Either.Right<*> -> {}
        }

        val tokens =
            (0 until maxTokens)
                .map {
                    val tokenResult = services.createToken(username, password)
                    val token: TokenExternalInfo =
                        when (tokenResult) {
                            is Either.Left<*> -> fail("Token creation failed")
                            is Either.Right<TokenExternalInfo> -> tokenResult.value
                        }
                    testClock.advance(1.minutes)
                    token
                }.toTypedArray()
                .reversedArray()

        tokens.forEachIndexed { index, t ->
            assertNotNull(services.getUserByToken(t.tokenValue), "Token $index should be valid")
        }

        val newTokenResult = services.createToken(username, password)
        val newToken: TokenExternalInfo =
            when (newTokenResult) {
                is Either.Left<*> -> fail("Token creation failed")
                is Either.Right<TokenExternalInfo> -> newTokenResult.value
            }

        assertNotNull(services.getUserByToken(newToken.tokenValue))
        assertNull(services.getUserByToken(tokens[0].tokenValue))
        (1 until tokens.size).forEach { i ->
            assertNotNull(services.getUserByToken(tokens[i].tokenValue))
        }
    }

    @Test
    fun `can revoke token`() {
        val testClock = TestClock()
        val services = createUsersService(testClock)

        val username = newTestUserName()
        val password = "Change1!"
        val registerResult = services.register(username, password)
        when (registerResult) {
            is Either.Left<*> -> fail("User creation failed")
            is Either.Right<*> -> {}
        }

        val tokenResult = services.createToken(username, password)
        val tokenExternal: TokenExternalInfo =
            when (tokenResult) {
                is Either.Left<*> -> fail("Token creation failed")
                is Either.Right<TokenExternalInfo> -> tokenResult.value
            }

        val tokenValue = tokenExternal.tokenValue
        assertNotNull(services.getUserByToken(tokenValue))

        services.revokeToken(tokenValue)
        assertNull(services.getUserByToken(tokenValue))
    }

    companion object {
        private fun createUsersService(
            testClock: TestClock,
            tokenTtl: Duration = 30.days,
            tokenRollingTtl: Duration = 30.minutes,
            maxTokensPerUser: Int = 3,
        ): UsersServices =
            UsersServices(
                transactionManager = JdbiTransactionManager(jdbi),
                usersDomain =
                    UserDomain(
                        BCryptPasswordEncoder(),
                        Sha256TokenEncoder(),
                        UserDomainConfig(
                            tokenSizeInBytes = 256 / 8,
                            tokenTtl = tokenTtl,
                            tokenRollingTtl = tokenRollingTtl,
                            maxTokensPerUser = maxTokensPerUser,
                            minPasswordLength = 8,
                        ),
                    ),
                clock = testClock,
            )

        private fun newTestUserName() = "user-${Random.nextLong().absoluteValue}"

        private val jdbi =
            Jdbi.create(
                PGSimpleDataSource().apply {
                    setURL("jdbc:postgresql://localhost:5432/daw?user=postgres&password=tubarao&currentSchema=dbo")
                },
            )
    }
}
