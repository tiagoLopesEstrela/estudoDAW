package transaction.Jdbi

import domain.poker.PasswordValidationInfo
import domain.poker.Token.TokenValidationInfo
import domain.poker.User.User
import transaction.Repository.UserRepository
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.kotlin.mapTo
import utils.Token
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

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

    @OptIn(ExperimentalTime::class)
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