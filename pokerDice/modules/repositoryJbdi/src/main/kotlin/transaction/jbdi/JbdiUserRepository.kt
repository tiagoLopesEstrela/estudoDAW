package transaction.jbdi

import domain.poker.PasswordValidationInfo
import domain.poker.invite.InviteDomain
import domain.poker.token.TokenValidationInfo
import domain.poker.user.User
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import transaction.repository.UserRepository
import org.jdbi.v3.core.Handle
import utils.Token

class JbdiUserRepository(private val handle: Handle) : UserRepository {
    override fun createUser(name: String, passwordValidation: PasswordValidationInfo): Int =
        handle.createUpdate(
            """
            INSERT INTO users (username, password_validation)
            VALUES (:name, :password_validation)
            """
        )
            .bind("name", name)
            .bind("password_validation", passwordValidation.validationInfo)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getUserByName(name: String): User? =
        handle.createQuery("SELECT id, username, password_validation FROM users WHERE username = :name")
            .bind("name", name)
            .map { rs, _, _ ->
                User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    PasswordValidationInfo(rs.getString("password_validation"))
                )
            }
            .singleOrNull()

    override fun doesUserExistByName(name: String): Boolean =
        handle.createQuery("SELECT COUNT(*) FROM users WHERE username = :name")
            .bind("name", name)
            .mapTo(Int::class.java)
            .one() > 0

    override fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>? =
        handle.createQuery(
            """
            SELECT u.id, u.username, u.password_validation,
                   t.token_validation, t.created_at, t.last_used_at
            FROM users u
            JOIN tokens t ON u.id = t.user_id
            WHERE t.token_validation = :validation
            """
        )
            .bind("validation", tokenValidationInfo.validationInfo)
            .map { rs, _, _ ->
                val user = User(
                    rs.getInt("id"),
                    rs.getString("username"),
                    PasswordValidationInfo(rs.getString("password_validation"))
                )
                val token = Token(
                    TokenValidationInfo(rs.getString("token_validation")),
                    user.id,
                    Instant.fromEpochSeconds(rs.getTimestamp("created_at").toInstant().epochSecond),
                    Instant.fromEpochSeconds(rs.getTimestamp("last_used_at").toInstant().epochSecond)
                )
                user to token
            }
            .singleOrNull()


    override fun createToken(token: Token, maxTokens: Int): Int {
        // remover tokens antigos se exceder limite
        handle.createUpdate(
            """
            DELETE FROM tokens
            WHERE user_id = :user_id
              AND id NOT IN (
                SELECT id FROM tokens WHERE user_id = :user_id
                ORDER BY last_used_at DESC
                LIMIT :maxTokens
              )
            """
        )
            .bind("user_id", token.userId)
            .bind("maxTokens", maxTokens - 1)
            .execute()

        return handle.createUpdate(
            """
            INSERT INTO tokens(user_id, token_validation, created_at, last_used_at)
            VALUES (:user_id, :token_validation, :created_at, :last_used_at)
            """
        )
            .bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidationInfo.validationInfo)
            .bind("created_at", token.createdAt.toJavaInstant())
            .bind("last_used_at", token.lastUsedAt.toJavaInstant())
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()
    }


    override fun updateTokenLastUsed(token: Token, now: Instant): Int =
        handle.createUpdate(
            """
            UPDATE tokens
            SET last_used_at = :last_used_at
            WHERE token_validation = :validation
            """
        )
            .bind("last_used_at", now.toJavaInstant())
            .bind("validation", token.tokenValidationInfo.validationInfo)
            .execute()

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int {
        return handle.createUpdate(
            """
                delete from dbo.Tokens
                where token_validation = :validation_information
            """,
        )
            .bind("validation_information", tokenValidationInfo.validationInfo)
            .execute()
    }

    override fun createInvite(inviterId: Int, validationInfo: String): Int =
        handle.createUpdate(
            """
            INSERT INTO invites(user_id, code, used, created_at)
            VALUES (:user_id, :code, false, now())
            """
        )
            .bind("user_id", inviterId)
            .bind("code", validationInfo)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()



    override fun getInviteByCode(validationInfo: String): InviteDomain? =
        handle.createQuery("SELECT id, user_id, code, used, created_at FROM invites WHERE code = :code")
            .bind("code", validationInfo)
            .mapTo(InviteDomain::class.java)
            .singleOrNull()

    override fun markInviteUsed(validationInfo: String): Int =
        handle.createUpdate("UPDATE invites SET used = true WHERE code = :code AND used = false")
            .bind("code", validationInfo)
            .execute()
}