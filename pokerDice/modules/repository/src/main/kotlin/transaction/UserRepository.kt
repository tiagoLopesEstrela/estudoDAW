package domain.poker.transaction

import domain.poker.PasswordValidationInfo
import domain.poker.TokenValidationInfo
import domain.poker.User
import utils.Token
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

interface UserRepository {
    fun createUser(name : String, passwordValidation : PasswordValidationInfo): Int

    fun getUserByName(name: String): Int?

    fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>?

    fun doesUserExistByName(name: String): Boolean

    fun createToken(
        token: Token,
        maxTokens: Int,
    )

    @OptIn(ExperimentalTime::class)
    fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    )

    fun deleteToken(userId: Int): Int

}