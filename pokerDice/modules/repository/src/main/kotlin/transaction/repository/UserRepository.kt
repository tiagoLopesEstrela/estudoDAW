package transaction.repository

import domain.poker.PasswordValidationInfo
import domain.poker.invite.InviteDomain
import domain.poker.token.TokenValidationInfo
import domain.poker.user.User
import utils.Token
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