package poker.lobby

import org.springframework.stereotype.Component
import poker.user.User
import kotlin.time.Duration.Companion.milliseconds

@Component
class LobbyDomain() {
    fun canStartMatch(
        lobby: Lobby,
        currentTime: Long,
    ): Boolean {
        val minPlayersMet = lobby.players.size >= 2
        val fullLobby = lobby.players.size == lobby.expectedPlayers.count
        val timeoutElapsed = currentTime.milliseconds >= lobby.timeout
        return minPlayersMet && (fullLobby || timeoutElapsed)
    }

    fun addPlayer(
        lobby: Lobby,
        player: User,
    ): Lobby {
        require(lobby.status == LobbyStatus.OPEN) { "Não é possível entrar em um lobby fechado" }
        require(lobby.players.size < lobby.expectedPlayers.count) { "Lobby já está cheio" }
        return lobby.copy(players = lobby.players + player)
    }

    fun removePlayer(
        lobby: Lobby,
        playerId: Int,
    ): Lobby {
        return lobby.copy(players = lobby.players.filterNot { it.id == playerId })
    }

    fun deleteLobby(
        lobby: Lobby,
        userId: Int,
    ): Lobby {
        require(lobby.host.id == userId) { "Apenas o host pode apagar o lobby" }
        return lobby.copy(
            status = LobbyStatus.CLOSED,
            players = emptyList(),
        )
    }

    fun isPlayerInLobby(
        lobby: Lobby,
        playerId: Int,
    ): Boolean {
        return lobby.players.any { it.id == playerId }
    }
}
