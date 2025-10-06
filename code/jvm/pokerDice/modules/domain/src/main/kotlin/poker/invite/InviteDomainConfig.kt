package poker.invite

import org.springframework.context.annotation.Configuration
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class InviteDomainConfig(
    val expireInviteTime: Duration,
    val validState: String,
    val expiredState: String,
    val usedState: String,
    val declinedState: String,
) {
    init {
        require(expireInviteTime.isPositive())
        require(validState.isNotBlank())
    }
}