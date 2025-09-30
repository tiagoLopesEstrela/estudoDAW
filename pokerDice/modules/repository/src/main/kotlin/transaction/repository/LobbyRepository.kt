package transaction.repository

import domain.poker.lobby.Lobby

interface LobbyRepository {
    fun createLobby(name: String, isPublic: Boolean, hostId: Int): Lobby
    fun getLobbyById(id: Int): Lobby?
    fun listAvailableLobbies(): List<Lobby>
    fun addPlayerToLobby(lobbyId: Int, userId: Int)
    fun removePlayerFromLobby(lobbyId: Int, userId: Int)
    fun closeLobby(lobbyId: Int)
    fun getLobbyByName(name: String): Lobby?
}