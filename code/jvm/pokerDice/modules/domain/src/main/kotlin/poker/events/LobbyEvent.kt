package poker.events

import java.time.Instant

/**
 * Define todos os eventos que podem acontecer num Lobby e que
 * os clientes (browsers) precisam de saber.
 */
sealed class LobbyEvent(
    val type: String,
) {
    data class PlayerJoined(
        val lobbyId: Int,
        val userId: Int,
        val username: String,
    ) : LobbyEvent("player_joined")

    data class PlayerLeft(
        val lobbyId: Int,
        val userId: Int,
        val username: String,
    ) : LobbyEvent("player_left")

    data class MatchStarted(
        val lobbyId: Int,
        val matchId: Int,
    ) : LobbyEvent("match_started")

    // Evento de "heartbeat" para manter a ligação aberta
    data class KeepAlive(
        val timestamp: Instant,
    ) : LobbyEvent("keep_alive")
}
