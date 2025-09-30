import jakarta.inject.Named
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant

import domain.poker.user.User
import domain.poker.user.UsersDomain

import transaction.TransactionManager

import utils.Either
import utils.Token
import utils.success
import utils.failure

data class TokenExternalInfo(
    val tokenValue: String,
    val tokenExpiration: Instant,
)

sealed class UserRegistrationError {
    data object UserAlreadyExists : UserRegistrationError()

    data object InsecurePassword : UserRegistrationError()
}
sealed class UserRegisterError {
    data object InvitationDontExist : UserRegisterError()

    data object InvitationExpired : UserRegisterError()

    data object InvitationUsed : UserRegisterError()

    data object UserAlreadyExists : UserRegisterError()

    data object InsecurePassword : UserRegisterError()
}
typealias UserCreationResult = Either<UserRegistrationError, Int>

sealed class TokenCreationError {
    data object UserOrPasswordAreInvalid : TokenCreationError()
}
typealias TokenCreationResult = Either<TokenCreationError, TokenExternalInfo>

@Named
class UsersService(
    private val transactionManager: TransactionManager,
    private val usersDomain: UsersDomain,
    private val clock: Clock,
) {
    fun register(
        username: String,
        password: String,
    ): UserCreationResult {
        if (!usersDomain.isSafePassword(password)) {
            return failure(UserRegistrationError.InsecurePassword)
        }

        val passwordValidationInfo = usersDomain.createPasswordValidationInformation(password)

        return transactionManager.run {
            val usersRepository = it.usersRepository
            if (usersRepository.getUserByName(username) != null) {
                failure(UserRegistrationError.UserAlreadyExists)
            } else {
                val id = usersRepository.createUser(username, passwordValidationInfo)
                success(id)
            }
        }
    }

    fun createToken(
        username: String,
        password: String,
    ): TokenCreationResult {
        if (username.isBlank() || password.isBlank()) {
            failure(TokenCreationError.UserOrPasswordAreInvalid)
        }
        return transactionManager.run {
            val usersRepository = it.usersRepository
            val user: User =
                usersRepository.getUserByName(username)
                    ?: return@run failure(TokenCreationError.UserOrPasswordAreInvalid)
            if (!usersDomain.validatePassword(password, user.password.toString())) {
                if (!usersDomain.validatePassword(password, user.password.toString())) {
                    return@run failure(TokenCreationError.UserOrPasswordAreInvalid)
                }
            }
            val tokenValue = usersDomain.generateTokenValue()
            val now = clock.now()
            val newToken =
                Token(
                    usersDomain.createTokenValidationInformation(tokenValue),
                    user.id,
                    createdAt = now,
                    lastUsedAt = now,
                )
            usersRepository.createToken(newToken, usersDomain.maxNumberOfTokensPerUser)
            Either.Right(
                TokenExternalInfo(
                    tokenValue,
                    usersDomain.getTokenExpiration(newToken),
                ),
            )
        }
    }

    fun getUserByToken(token: String): User? {
        if (!usersDomain.canBeToken(token)) {
            return null
        }
        return transactionManager.run {
            val usersRepository = it.usersRepository
            val tokenValidationInfo = usersDomain.createTokenValidationInformation(token)
            val userAndToken = usersRepository.getTokenByTokenValidationInfo(tokenValidationInfo)
            if (userAndToken != null && usersDomain.isTokenTimeValid(clock, userAndToken.second)){
                usersRepository.updateTokenLastUsed(userAndToken.second, clock.now())
                userAndToken.first
            } else {
                null
            }
        }
    }

    fun revokeToken(token: String): Boolean {
        val tokenValidationInfo = usersDomain.createTokenValidationInformation(token)
        return transactionManager.run {
            it.usersRepository.removeTokenByValidationInfo(tokenValidationInfo)
            true
        }
    }

    fun getUserByName(username: String): User? {
        if (username.isBlank()) return null

        return transactionManager.run {
            val usersRepository = it.usersRepository
            usersRepository.getUserByName(username)
        }
    }

    fun createInvite(userId: Int): String {
        val inviteCode = java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8)
        transactionManager.run {
            val usersRepository = it.usersRepository
            usersRepository.createInvite(
                userId = userId,
                code = inviteCode,
                createdAt = clock.now(),
                used = false,
                expiresAt = clock.now().plus(7, java.time.temporal.ChronoUnit.DAYS)
            )
        }

        return inviteCode
    }

    fun refreshToken(oldToken: String): TokenExternalInfo? {
        val user = getUserByToken(oldToken) ?: return null
        val tokenValue = usersDomain.generateTokenValue()
        val now = clock.now()
        val newToken = Token(
            usersDomain.createTokenValidationInformation(tokenValue),
            user.id,
            createdAt = now,
            lastUsedAt = now
        )
        transactionManager.run {
            it.usersRepository.createToken(newToken, usersDomain.maxNumberOfTokensPerUser)
        }
        return TokenExternalInfo(tokenValue, usersDomain.getTokenExpiration(newToken))
    }
}
