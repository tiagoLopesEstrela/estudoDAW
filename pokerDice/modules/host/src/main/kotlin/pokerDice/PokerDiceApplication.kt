package pokerDice

import domain.poker.UsersDomainConfig
import domain.poker.user.Sha256TokenEncoder
import org.slf4j.LoggerFactory
import kotlinx.datetime.Clock
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import org.springframework.web.servlet.config.annotation.InterceptorRegistry
import org.springframework.web.method.support.HandlerMethodArgumentResolver
import pokerHttp.pipeline.AuthenticatedUserArgumentResolver
import pokerHttp.pipeline.AuthenticationInterceptor
import kotlin.time.Duration.Companion.hours

@SpringBootApplication
open class TicTacToeApplication {
    @Bean
    open fun jdbi() =
        Jdbi
            .create(
            PGSimpleDataSource().apply {
                setURL(Environment.getDbUrl())
            },
        ).configureWithAppRequirements()

    @Bean
    open fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    open fun tokenEncoder() = Sha256TokenEncoder()

    @Bean
    open fun clock() = Clock

    @Bean
    open fun usersDomainConfig() =
        UsersDomainConfig(
            tokenSizeInBytes = 256 / 8,
            tokenTtl = 24.hours,
            tokenRollingTtl = 1.hours,
            maxTokensPerUser = 3,
            minPasswordLength = 2,
        )
}

@Configuration
open class PipelineConfigurer(
    val authenticationInterceptor: AuthenticationInterceptor,
    val authenticatedUserArgumentResolver: AuthenticatedUserArgumentResolver,
) : WebMvcConfigurer {
    override fun addInterceptors(registry: InterceptorRegistry) {
        registry.addInterceptor(authenticationInterceptor)
    }

    override fun addArgumentResolvers(resolvers: MutableList<HandlerMethodArgumentResolver>) {
        resolvers.add(authenticatedUserArgumentResolver)
    }
}

private val logger = LoggerFactory.getLogger("main")

fun main(args: Array<String>) {
    logger.info("Starting app")
    runApplication<TicTacToeApplication>(*args)
}
