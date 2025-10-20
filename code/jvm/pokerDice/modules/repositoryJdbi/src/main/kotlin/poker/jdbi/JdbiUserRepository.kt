package poker.jdbi

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import org.jdbi.v3.core.Handle
import poker.PasswordValidationInfo
import poker.invite.InviteDomain
import poker.token.TokenValidationInfo
import poker.user.User
import poker.utils.Token
import transaction.repository.UserRepository

class JdbiUserRepository(
    private val handle: Handle,
) : UserRepository {
    override fun createUser(
        name: String,
        passwordValidation: PasswordValidationInfo,
        balance: Int,
    ): Int =
        handle
            .createUpdate(
                """
        INSERT INTO dbo.user (name, password_validation, balance)
        VALUES (:name, :password_validation, :balance)
        """,
            ).bind("name", name)
            .bind("password_validation", passwordValidation.validationInfo)
            .bind("balance", balance)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getUserByName(name: String): User? =
        handle
            .createQuery("SELECT id, name, password_validation, balance FROM dbo.user WHERE name = :name")
            .bind("name", name)
            .map { rs, _, _ ->
                User(
                    rs.getInt("id"),
                    rs.getString("name"),
                    PasswordValidationInfo(rs.getString("password_validation")),
                    rs.getInt("balance"),
                )
            }.singleOrNull()

    override fun doesUserExistByName(name: String): Boolean =
        handle
            .createQuery("SELECT COUNT(*) FROM dbo.user WHERE name = :name")
            .bind("name", name)
            .mapTo(Int::class.java)
            .one() > 0

    override fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>? =
        handle
            .createQuery(
                """
            SELECT u.id, u.name, u.password_validation, u.balance,
                   t.token_validation, t.created_at, t.last_used_at
            FROM dbo.user u
            JOIN dbo.tokens t ON u.id = t.user_id
            WHERE t.token_validation = :validation
            """,
            ).bind("validation", tokenValidationInfo.validationInfo)
            .map { rs, _, _ ->
                val user =
                    User(
                        rs.getInt("id"),
                        rs.getString("name"),
                        PasswordValidationInfo(rs.getString("password_validation")),
                        balance = rs.getInt("balance"),
                    )
                val token =
                    Token(
                        TokenValidationInfo(rs.getString("token_validation")),
                        user.id,
                        Instant.fromEpochSeconds(rs.getTimestamp("created_at").toInstant().epochSecond),
                        Instant.fromEpochSeconds(rs.getTimestamp("last_used_at").toInstant().epochSecond),
                    )
                user to token
            }.singleOrNull()

    override fun createToken(
        token: Token,
        maxTokens: Int,
    ): Int {
        val existingTokenIds =
            handle
                .createQuery(
                    "SELECT id FROM dbo.tokens WHERE user_id = :user_id ORDER BY last_used_at ASC",
                ).bind("user_id", token.userId)
                .mapTo(Int::class.java)
                .list()

        val tokensToRemove = existingTokenIds.size - maxTokens + 1
        if (tokensToRemove > 0) {
            val idsToRemove = existingTokenIds.take(tokensToRemove)
            handle
                .createUpdate(
                    "DELETE FROM dbo.tokens WHERE id IN (<ids>)",
                ).bindList("ids", idsToRemove)
                .execute()
        }
        return handle
            .createUpdate(
                """
        INSERT INTO dbo.tokens(user_id, token_validation, created_at, last_used_at)
        VALUES (:user_id, :token_validation, :created_at, :last_used_at)
        """,
            ).bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidationInfo.validationInfo)
            .bind("created_at", token.createdAt.toJavaInstant())
            .bind("last_used_at", token.lastUsedAt.toJavaInstant())
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()
    }

    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ): Int =
        handle
            .createUpdate(
                """
            UPDATE dbo.tokens
            SET last_used_at = :last_used_at
            WHERE token_validation = :validation
            """,
            ).bind("last_used_at", now.toJavaInstant())
            .bind("validation", token.tokenValidationInfo.validationInfo)
            .execute()

    override fun removeTokenByValidationInfo(tokenValidationInfo: TokenValidationInfo): Int =
        handle
            .createUpdate(
                """
                delete from dbo.Tokens
                where token_validation = :validation_information
            """,
            ).bind("validation_information", tokenValidationInfo.validationInfo)
            .execute()

    override fun createInvite(
        inviterId: Int,
        validationInfo: String,
    ): Int =
        handle
            .createUpdate(
                """
        INSERT INTO dbo.APP_INVITE(inviterId, invite_code, state, createdAt)
        VALUES (:inviterId, :invite_code, 'pending', :createdAt)
        """,
            ).bind("inviterId", inviterId)
            .bind("invite_code", validationInfo)
            .bind("createdAt", Clock.System.now().epochSeconds)
            .executeAndReturnGeneratedKeys("id")
            .mapTo(Int::class.java)
            .one()

    override fun getInviteByCode(validationInfo: String): InviteDomain? =
        handle
            .createQuery("SELECT id, user_id, code, used, created_at FROM invites WHERE code = :code")
            .bind("code", validationInfo)
            .mapTo(InviteDomain::class.java)
            .singleOrNull()

    override fun markInviteUsed(validationInfo: String): Int =
        handle
            .createUpdate("UPDATE invites SET used = true WHERE code = :code AND used = false")
            .bind("code", validationInfo)
            .execute()
}
