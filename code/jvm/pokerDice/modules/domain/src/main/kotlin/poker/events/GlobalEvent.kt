package poker.events

import kotlinx.datetime.Instant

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
