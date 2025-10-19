package poker

import jakarta.inject.Named
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import poker.user.User
import poker.user.UserDomain
import poker.utils.Either
import poker.utils.Token
import poker.utils.failure
import poker.utils.success
import transaction.TransactionManager
import java.util.UUID

data class TokenExternalInfo(
    val tokenValue: String,
    val tokenExpiration: Instant,
)

sealed class UserError {
    data object UserAlreadyExists : UserError()

    data object InsecurePassword : UserError()

    data object InvitationDontExist : UserError()

    data object InvitationExpired : UserError()

    data object InvitationUsed : UserError()
}

typealias UserCreationResult = Either<UserError, Int>

sealed class TokenCreationError {
    data object UserOrPasswordAreInvalid : TokenCreationError()
}
typealias TokenCreationResult = Either<TokenCreationError, TokenExternalInfo>

@Named
class UsersServices(
    private val transactionManager: TransactionManager,
    private val usersDomain: UserDomain,
    private val clock: Clock,
) {
    fun register(
        name: String,
        password: String,
    ): UserCreationResult {
        if (!usersDomain.isSafePassword(password)) {
            return failure(UserError.InsecurePassword)
        }

        val passwordValidationInfo = usersDomain.createPasswordValidationInformation(password)

        return transactionManager.run {
            val usersRepository = it.usersRepository
            if (usersRepository.getUserByName(name) != null) {
                failure(UserError.UserAlreadyExists)
            } else {
                val id =
                    usersRepository.createUser(
                        name,
                        passwordValidationInfo,
                        balance = 10,
                    )
                success(id)
            }
        }
    }

    fun createToken(
        name: String,
        password: String,
    ): TokenCreationResult {
        if (name.isBlank() || password.isBlank()) {
            return failure(TokenCreationError.UserOrPasswordAreInvalid)
        }

        return transactionManager.run {
            val usersRepository = it.usersRepository
            val user: User =
                usersRepository.getUserByName(name)
                    ?: return@run failure(TokenCreationError.UserOrPasswordAreInvalid)
            val storedHash = user.password.validationInfo
            if (!usersDomain.validatePassword(password, storedHash)) {
                return@run failure(TokenCreationError.UserOrPasswordAreInvalid)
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
            if (userAndToken != null && usersDomain.isTokenTimeValid(clock, userAndToken.second)) {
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

    fun getUserByName(name: String): User? {
        if (name.isBlank()) return null
        return transactionManager.run {
            val usersRepository = it.usersRepository
            usersRepository.getUserByName(name)
        }
    }

    fun createInvite(userId: Int): String {
        val inviteCode =
            UUID
                .randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8)
        transactionManager.run {
            val usersRepository = it.usersRepository
            usersRepository.createInvite(
                inviterId = userId,
                validationInfo = inviteCode,
            )
        }
        return inviteCode
    }

    fun refreshToken(oldToken: String): TokenExternalInfo? {
        val user = getUserByToken(oldToken) ?: return null
        val tokenValue = usersDomain.generateTokenValue()
        val now = clock.now()
        val newToken =
            Token(
                usersDomain.createTokenValidationInformation(tokenValue),
                user.id,
                createdAt = now,
                lastUsedAt = now,
            )
        transactionManager.run {
            it.usersRepository.createToken(newToken, usersDomain.maxNumberOfTokensPerUser)
        }
        return TokenExternalInfo(tokenValue, usersDomain.getTokenExpiration(newToken))
    }
}
