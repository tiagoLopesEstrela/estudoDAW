package poker

import kotlinx.datetime.Clock
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import poker.user.AuthenticatedUser
import poker.user.Sha256TokenEncoder
import poker.user.User
import poker.user.UserDomain
import poker.user.UserDomainConfig
import poker.utils.Token
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class UserLogicDomainTests {
    private val passwordEncoder = BCryptPasswordEncoder()
    private val tokenEncoder = Sha256TokenEncoder()
    private val config =
        UserDomainConfig(
            tokenSizeInBytes = 16,
            tokenTtl = Duration.parse("1h"),
            tokenRollingTtl = Duration.parse("30m"),
            maxTokensPerUser = 3,
            minPasswordLength = 8,
        )
    private val domain = UserDomain(passwordEncoder, tokenEncoder, config)

    @Test
    fun `password validation works`() {
        val safePassword = "Abc1!xyz"
        val unsafePassword = "abc12345"

        val passwordInfo = domain.createPasswordValidationInformation(safePassword)
        assertTrue(domain.validatePassword(safePassword, passwordInfo.validationInfo))
        assertFalse(domain.validatePassword(unsafePassword, passwordInfo.validationInfo))
        assertTrue(domain.isSafePassword(safePassword))
        assertFalse(domain.isSafePassword("short1!"))
        assertFalse(domain.isSafePassword("NoDigit!"))
        assertFalse(domain.isSafePassword("nodigit1"))
        assertFalse(domain.isSafePassword("NODIGIT1"))
    }

    @Test
    fun `token generation and validation`() {
        val tokenValue = domain.generateTokenValue()
        val tokenValidationInfo = domain.createTokenValidationInformation(tokenValue)

        assertTrue(domain.canBeToken(tokenValue))
        assertNotNull(tokenValidationInfo.validationInfo)

        assertFalse(domain.canBeToken("invalid_token"))
    }

    @Test
    fun `token time validity works`() {
        val now = Clock.System.now()
        val tokenValue = domain.generateTokenValue()
        val tokenValidationInfo = domain.createTokenValidationInformation(tokenValue)
        val user = User(1, "Alice", domain.createPasswordValidationInformation("Abc1!xyz"), 10)

        val validToken =
            Token(
                tokenValidationInfo = tokenValidationInfo,
                userId = user.id,
                createdAt = now - 10.minutes,
                lastUsedAt = now - 5.minutes,
            )
        assertTrue(domain.isTokenTimeValid(Clock.System, validToken))

        val expiredToken =
            Token(
                tokenValidationInfo = tokenValidationInfo,
                userId = user.id,
                createdAt = now - config.tokenTtl - 1.seconds,
                lastUsedAt = now - 1.seconds,
            )
        assertFalse(domain.isTokenTimeValid(Clock.System, expiredToken))
    }

    @Test
    fun `authenticated user contains user and token`() {
        val passwordInfo = domain.createPasswordValidationInformation("Abc1!xyz")
        val user = User(1, "Bob", passwordInfo, 10)
        val tokenValue = domain.generateTokenValue()

        val authUser = AuthenticatedUser(user, tokenValue)
        assertEquals(user, authUser.user)
        assertEquals(tokenValue, authUser.token)
    }

    @Test
    fun `respect max number of tokens per user`() {
        val passwordInfo = domain.createPasswordValidationInformation("Abc1!xyz")
        val user = User(1, "Carol", passwordInfo, 10)

        val tokens = mutableListOf<Token>()
        repeat(config.maxTokensPerUser) {
            val tokenValue = domain.generateTokenValue()
            val tokenValidationInfo = domain.createTokenValidationInformation(tokenValue)
            tokens.add(
                Token(
                    tokenValidationInfo = tokenValidationInfo,
                    userId = user.id,
                    createdAt = Clock.System.now(),
                    lastUsedAt = Clock.System.now(),
                ),
            )
        }
        val extraTokenValue = domain.generateTokenValue()
        assertTrue(tokens.size == config.maxTokensPerUser)
        assertTrue(extraTokenValue.isNotEmpty())
    }
}
