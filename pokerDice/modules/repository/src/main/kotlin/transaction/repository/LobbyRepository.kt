package transaction.repository

import domain.poker.lobby.Lobby

interface LobbyRepository {
    fun createLobby(lobby: Lobby): Int
    fun getLobbyById(id: Int): Lobby?
    fun listAvailableLobbies(): List<Lobby>
    fun addPlayerToLobby(lobbyId: Int, userId: Int)
    fun removePlayerFromLobby(lobbyId: Int, userId: Int)
    fun closeLobby(lobbyId: Int)
}