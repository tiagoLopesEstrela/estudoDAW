package transaction.Repository

import domain.poker.PasswordValidationInfo
import domain.poker.Token.TokenValidationInfo
import domain.poker.User.User
import utils.Token
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

interface UserRepository {
    fun createUser(name : String, passwordValidation : PasswordValidationInfo): Int
    fun getUserByName(name: String): User?
    fun doesUserExistByName(name: String): Boolean
    fun createToken(token: Token, maxTokens: Int, )
    fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>?
    @OptIn(ExperimentalTime::class)
    fun updateTokenLastUsed(token: Token, now: Instant, )
    fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int
    //fun createInvite(inviterId: Int, validationInfo: String): Int
    //fun getInvite(validationInfo: String): AppInvite?
    //fun markInviteUsed(validationInfo: String)
}