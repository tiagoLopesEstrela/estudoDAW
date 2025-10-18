package poker.jdbi

import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import poker.Environment
import poker.TestClock
import poker.PasswordValidationInfo
import poker.jbdi.JbdiUserRepository
import poker.jbdi.configureWithAppRequirements
import poker.token.TokenValidationInfo
import poker.user.User
import poker.utils.Token
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail


class JdbiUserRepositoryTests {
    @Test
    fun `can create and retrieve user`() =
        runWithHandle { handle ->
            val repo = JbdiUserRepository(handle)
            val userName = newTestUserName()
            val passwordValidationInfo = PasswordValidationInfo(newTokenValidationData())
            repo.createUser(userName, passwordValidationInfo, 10)

            val retrievedUser: User? = repo.getUserByName(userName)

            assertNotNull(retrievedUser)
            assertEquals(userName, retrievedUser.name)
            assertEquals(passwordValidationInfo, retrievedUser.password)
            assertTrue(retrievedUser.id >= 0)

            val isUserStored = repo.doesUserExistByName(userName)
            assertTrue(isUserStored)

            val anotherUserStored = repo.doesUserExistByName("another-$userName")
            assertFalse(anotherUserStored)
        }

    @Test
    fun `can create and validate tokens`() =
        runWithHandle { handle ->
            val repo = JbdiUserRepository(handle)
            val clock = TestClock()

            val userName = newTestUserName()
            val passwordValidationInfo = PasswordValidationInfo("not-valid")
            val userId = repo.createUser(userName, passwordValidationInfo, 10)

            val testTokenValidationInfo = TokenValidationInfo(newTokenValidationData())

            val tokenCreationInstant = clock.now()
            val token = Token(
                testTokenValidationInfo,
                userId,
                createdAt = tokenCreationInstant,
                lastUsedAt = tokenCreationInstant
            )
            repo.createToken(token, 1)

            val userAndToken = repo.getTokenByTokenValidationInfo(testTokenValidationInfo)
            val (user, retrievedToken) = userAndToken ?: fail("token and associated user must exist")

            assertEquals(userName, user.name)
            assertEquals(testTokenValidationInfo.validationInfo, retrievedToken.tokenValidationInfo.validationInfo)
            assertEquals(tokenCreationInstant, retrievedToken.createdAt)
        }

    companion object {

        private fun runWithHandle(block: (Handle) -> Unit) = jdbi.useTransaction<Exception>(block)

        private fun newTestUserName() = "user-${abs(Random.nextLong())}"

        private fun newTokenValidationData() = "token-${abs(Random.nextLong())}"
        private val jdbi =
            Jdbi.create(
                PGSimpleDataSource().apply {
                    setURL(Environment.getDbUrl())
                },
            ).configureWithAppRequirements()
    }
}
