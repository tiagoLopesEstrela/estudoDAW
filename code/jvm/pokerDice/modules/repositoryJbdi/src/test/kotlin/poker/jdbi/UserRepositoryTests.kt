package poker.jdbi

import poker.TestClock
import poker.PasswordValidationInfo
import poker.jbdi.JbdiUserRepository
import poker.newTestUserName
import poker.newTokenValidationData
import poker.testWithHandleAndRollback
import poker.token.TokenValidationInfo
import poker.user.User
import poker.utils.Token
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail


class JdbiUserRepositoryTests {
    @Test
    fun `can create and retrieve user`() =
        testWithHandleAndRollback { handle ->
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
        testWithHandleAndRollback { handle ->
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
}
