package transaction.Jdbi

import domain.poker.PasswordValidationInfo
import domain.poker.invite.InviteDomain
import domain.poker.token.TokenValidationInfo
import domain.poker.user.User
import kotlinx.datetime.Instant
import transaction.repository.UserRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import utils.Token

class JbdiUserRepository(private val handle: Handle) : UserRepository {
    override fun createUser(name: String, passwordValidation: PasswordValidationInfo): Int =
        handle.createUpdate(
            """
            insert into dbo.User (name, password_validation) values (:name, :password_validation)
            """,
        )
            .bind("name", name)
            .bind("password_validation", passwordValidation.validationInfo)
            .executeAndReturnGeneratedKeys()
            .mapTo<Int>()
            .one()

    override fun getUserByName(name: String): User? =
        handle.createQuery("select * from dbo.User where name = :name")
            .bind("name", name)
            .mapTo<User>()
            .singleOrNull()

    override fun getTokenByTokenValidationInfo(tokenValidationInfo: TokenValidationInfo): Pair<User, Token>? =
        handle.createQuery(
            """
                select id, name, password_validation, token_validation, created_at, last_used_at
                from dbo.User as users 
                inner join dbo.Tokens as tokens 
                on users.id = tokens.user_id
                where token_validation = :validation_information
            """,
        )
            .bind("validation_information", tokenValidationInfo.validationInfo)
            .mapTo<UserAndTokenModel>()
            .singleOrNull()
            ?.userAndToken

    override fun doesUserExistByName(name: String): Boolean =
        handle.createQuery("select count(*) from dbo.User where name = :name")
            .bind("name", name)
            .mapTo<Int>()
            .single() == 1

    override fun createToken(token: Token, maxTokens: Int) {
        val deletions =
            handle.createUpdate(
                """
                delete from dbo.Tokens 
                where user_id = :user_id 
                    and token_validation in (
                        select token_validation from dbo.Tokens where user_id = :user_id 
                            order by last_used_at desc offset :offset
                    )
                """.trimIndent(),
            )
                .bind("user_id", token.userId)
                .bind("offset", maxTokens - 1)
                .execute()
        handle.createUpdate(
            """
            insert into dbo.Tokens(user_id, token_validation, created_at, last_used_at) 
            values (:user_id, :token_validation, :created_at, :last_used_at)
            """.trimIndent(),
        )
            .bind("user_id", token.userId)
            .bind("token_validation", token.tokenValidationInfo.validationInfo)
            .bind("created_at", token.createdAt.epochSeconds)
            .bind("last_used_at", token.lastUsedAt.epochSeconds)
            .execute()

    }


    override fun updateTokenLastUsed(
        token: Token,
        now: Instant,
    ) {
        handle.createUpdate(
            """
            update dbo.Tokens
            set last_used_at = :last_used_at
            where token_validation = :validation_information
            """.trimIndent(),
        )
            .bind("last_used_at", now.epochSeconds)
            .bind("validation_information", token.tokenValidationInfo.validationInfo)
            .execute()
    }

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

    override fun createInvite(userId: Int, code: String, createdAt: Instant, expiresAt: Instant): Int =
        handle.createUpdate(
            """
        insert into dbo.Invites(user_id, code, created_at, expires_at, used) 
        values (:user_id, :code, :created_at, :expires_at, 0)
        """.trimIndent(),
        )
            .bind("user_id", userId)
            .bind("code", code)
            .bind("created_at", createdAt.epochSeconds)
            .bind("expires_at", expiresAt.epochSeconds)
            .executeAndReturnGeneratedKeys()
            .mapTo<Int>()
            .one()

    override fun getInviteByCode(code: String): InviteDomain? =
        handle.createQuery(
            """
        select id, user_id, code, created_at, expires_at, used
        from dbo.Invites
        where code = :code
        """.trimIndent(),
        )
            .bind("code", code)
            .mapTo<InviteDomain>()
            .singleOrNull()

    override fun markInviteAsUsed(code: String): Int =
        handle.createUpdate(
            """
        update dbo.Invites
        set used = 1
        where code = :code and used = 0
        """.trimIndent(),
        )
            .bind("code", code)
            .execute()

    private data class UserAndTokenModel(
        val id: Int,
        val name: String,
        val passwordValidation: PasswordValidationInfo,
        val tokenValidation: TokenValidationInfo,
        val createdAt: Long,
        val lastUsedAt: Long,
    ) {
        val userAndToken: Pair<User, Token>
            get() =
                Pair(
                    User(id, name, passwordValidation),
                    Token(
                        tokenValidation,
                        id,
                        kotlinx.datetime.Instant.fromEpochSeconds(createdAt),
                        kotlinx.datetime.Instant.fromEpochSeconds(lastUsedAt),
                    ),
                )
    }



}