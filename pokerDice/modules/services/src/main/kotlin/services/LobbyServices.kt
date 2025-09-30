package Services

import domain.poker.lobby.Lobby
import domain.poker.lobby.LobbyDomain
import transaction.TransactionManager
import utils.Either
import utils.failure
import utils.success

sealed class LobbyError {
    data object LobbyNotFound : LobbyError()
    data object LobbyFull : LobbyError()
    data object LobbyAlreadyExists : LobbyError()
    data object NoLobbiesExist : LobbyError()
    data object AlreadyInLobby : LobbyError()
    data object NotInLobby : LobbyError()
}

typealias LobbyResult<T> = Either<LobbyError, T>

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

    fun listAvailableLobbies(): Any =
        transactionManager.run {
            val lobbies = it.lobbyRepository.listAvailableLobbies() ?: failure(LobbyError.NoLobbiesExist)//return@run Either.Left(LobbyError.NoLobbiesExist)
            success(lobbies )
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