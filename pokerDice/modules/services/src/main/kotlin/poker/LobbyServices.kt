package poker

import jakarta.inject.Named
import poker.lobby.Lobby
import poker.lobby.LobbyDomain
import transaction.TransactionManager
import poker.utils.Either
import poker.utils.failure
import poker.utils.success

sealed class LobbyError {
    data object LobbyNotFound : LobbyError()
    data object LobbyFull : LobbyError()
    data object LobbyAlreadyExists : LobbyError()
    data object NoLobbiesExist : LobbyError()
    data object AlreadyInLobby : LobbyError()
    data object NotInLobby : LobbyError()
}

typealias LobbyResult<T> = Either<LobbyError, T>
@Named
class LobbyServices (
    private val transactionManager: TransactionManager,
    private val lobbyDomain: LobbyDomain,
) {
    fun createLobby(name: String, isPublic: Boolean, hostId:Int): LobbyResult<Lobby> =
        transactionManager.run {
            val lobbyRepository = it.lobbyRepository
            if (lobbyRepository.getLobbyByName(name) != null) {
                failure(LobbyError.LobbyAlreadyExists)
            }
            else {
                val lobby = it.lobbyRepository.createLobby(name, isPublic, hostId)
                success(lobby)
            }
        }

    fun getLobbyById(id: Int): LobbyResult<Lobby> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(id)
                ?: return@run Either.Left(LobbyError.LobbyNotFound)
            success(lobby)
        }

    fun listAvailableLobbies(): LobbyResult<List<Lobby>> =
        transactionManager.run {
            val lobbies = it.lobbyRepository.listAvailableLobbies()
            if (lobbies.isEmpty()) failure(LobbyError.NoLobbiesExist) else success(lobbies)
        }


    fun removePlayerFromLobby(lobbyId: Int, userId: Int): LobbyResult<Unit> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                ?: failure(LobbyError.LobbyNotFound)//return@run Either.Left(LobbyError.LobbyNotFound)
            if (!lobbyDomain.isPlayerInLobby(lobby as Lobby, userId)) {
                failure(LobbyError.NotInLobby)//return@run Either.Left(LobbyError.NotInLobby)
            }
            it.lobbyRepository.removePlayerFromLobby(lobbyId, userId)
            success(Unit)
        }

    fun closeLobby(lobbyId: Int): LobbyResult<Unit> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                ?: failure(LobbyError.LobbyNotFound)//@run Either.Left(LobbyError.LobbyNotFound)
            it.lobbyRepository.closeLobby(lobbyId)
            success(Unit)
            }


}