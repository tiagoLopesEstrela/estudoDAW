package poker.lobby

import org.springframework.stereotype.Component
import poker.poker.Player

@Component
class LobbyDomain() {
    fun canStartMatch(lobby: Lobby): Boolean {
        return lobby.players.size >= 2 &&
                lobby.players.size == lobby.expectedPlayers.count
    }
    fun addPlayer(lobby: Lobby, player: Player): Lobby {
        require(lobby.players.size < lobby.expectedPlayers.count) {
            "Lobby já está cheio"
        }
        return lobby.copy(players = lobby.players + player)
    }
    fun removePlayer(lobby: Lobby, playerId: Int): Lobby {
        return lobby.copy(players = lobby.players.filterNot { it.user.id == playerId })
    }
    fun canCloseLobby(lobby: Lobby, userId: Int): Boolean {
        return lobby.host.id == userId
    }

    fun isPlayerInLobby(lobby: Lobby, playerId: Int): Boolean {
        return lobby.players.any { it.user.id == playerId }
    }
}