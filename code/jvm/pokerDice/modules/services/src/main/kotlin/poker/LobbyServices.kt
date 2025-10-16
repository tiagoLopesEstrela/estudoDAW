package poker

import jakarta.inject.Named
import poker.lobby.Lobby
import poker.lobby.LobbyDomain
import poker.lobby.LobbyStatus
import poker.utils.Either
import poker.utils.failure
import poker.utils.success
import transaction.TransactionManager
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.run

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
    private val lock = ReentrantLock()

    fun createLobby(name: String, isPublic: Boolean, hostId: Int, rounds: Int, expectedPlayers: Int, ante: Int, timeout: Long): LobbyResult<Lobby> =
        lock.withLock {
            transactionManager.run {
                val lobbyRepository = it.lobbyRepository
                if (lobbyRepository.getLobbyByName(name) != null) {
                    failure(LobbyError.LobbyAlreadyExists)
                } else {
                    val lobby = lobbyRepository.createLobby(name, isPublic, hostId, rounds, expectedPlayers, ante, timeout)
                    success(lobby)
                }
            }
        }


    fun getLobbyById(id: Int): LobbyResult<Lobby> =
        lock.withLock {
            transactionManager.run {
                val lobby = it.lobbyRepository.getLobbyById(id)
                    ?: return@run Either.Left(LobbyError.LobbyNotFound)
                success(lobby)
            }
        }

    fun listAvailableLobbies(): LobbyResult<List<Lobby>> =
        lock.withLock {
            transactionManager.run {
                val lobbies = it.lobbyRepository.listAvailableLobbies()
                if (lobbies.isEmpty()) failure(LobbyError.NoLobbiesExist) else success(lobbies)
            }
        }


    fun leaveLobby(lobbyId: Int, userId: Int): LobbyResult<Unit> =
        lock.withLock {
            transactionManager.run {
                val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                    ?: return@run failure(LobbyError.LobbyNotFound)

                if (!lobbyDomain.isPlayerInLobby(lobby, userId)) {
                    return@run failure(LobbyError.NotInLobby)
                }

                // Remove o jogador do lobby
                it.lobbyRepository.removePlayerFromLobby(lobbyId, userId)

                var updatedLobby = lobbyDomain.removePlayer(lobby, userId)

                // Se o host saiu e o lobby ainda não começou
                if (lobby.host.id == userId && lobby.status == LobbyStatus.OPEN) {
                    updatedLobby = lobbyDomain.closeLobby(lobby, userId)
                    it.lobbyRepository.save(updatedLobby) // Salva o status atualizado

                    // Notifica os jogadores restantes
                    updatedLobby.players.forEach { player ->
                        notifyPlayerLobbyClosed(player.id, updatedLobby.id.id)
                    }
                }

                success(Unit)
            }
        }

    // Exemplo simples de notificação
    fun notifyPlayerLobbyClosed(playerId: Int, lobbyId: Int) {
        // Aqui podes usar WebSocket, eventos, mensagens push, etc.
        println("Notifying player $playerId: Lobby $lobbyId has been closed")
    }

    fun closeLobby(lobbyId: Int): LobbyResult<Unit> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                ?: failure(LobbyError.LobbyNotFound)//@run Either.Left(LobbyError.LobbyNotFound)
            it.lobbyRepository.closeLobby(lobbyId)
            success(Unit)
            }

    fun joinLobby(lobbyId: Int, userId: Int): LobbyResult<Unit> =
            lock.withLock {
                transactionManager.run {
                    val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                        ?: return@run failure(LobbyError.LobbyNotFound)

                    if (lobbyDomain.isPlayerInLobby(lobby, userId)) {
                        return@run failure(LobbyError.AlreadyInLobby)
                    }

                    if (lobby.players.size >= lobby.expectedPlayers.count) {
                        return@run failure(LobbyError.LobbyFull)
                    }

                    it.lobbyRepository.addPlayerToLobby(lobbyId, userId)
                    success(Unit)
                }
            }

}