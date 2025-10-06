package transaction.repository

import poker.poker.PasswordValidationInfo
import poker.invite.InviteDomain
import poker.token.TokenValidationInfo
import poker.user.User
import poker.utils.Token
import kotlinx.datetime.Instant

interface UserRepository {
    fun createUser(name : String, passwordValidation : PasswordValidationInfo): Int
    fun getUserByName(name: String): User?
    fun doesUserExistByName(name: String): Boolean
    fun createToken(token: Token, maxTokens: Int): Int
    fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>?
    fun updateTokenLastUsed(token: Token, now: Instant): Int
    fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int
    fun createInvite(inviterId: Int, validationInfo: String): Int
    fun getInviteByCode(validationInfo: String): InviteDomain?
    fun markInviteUsed(validationInfo: String): Int
}