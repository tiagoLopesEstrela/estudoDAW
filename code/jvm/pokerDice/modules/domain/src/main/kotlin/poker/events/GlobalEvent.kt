package poker.events

import kotlinx.datetime.Instant

// (Certifique-se que o build.gradle.kts do 'domain'
// tem a dependência: implementation("org.jetbrains.kotlinx:kotlinx-datetime-jvm:0.4.1"))

sealed class GlobalEvent(
    val type: String,
) {
    data class InviteReceived(
        val fromUsername: String,
        val lobbyId: Int,
        val lobbyName: String,
    ) : GlobalEvent("invite_received")

    data class KeepAlive(
        val timestamp: Instant,
    ) : GlobalEvent("keep_alive")
}
