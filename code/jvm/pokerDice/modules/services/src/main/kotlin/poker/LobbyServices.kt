package poker

import jakarta.inject.Named
import poker.events.EventEmitter
import poker.events.LobbyEvent
import poker.lobby.Lobby
import poker.lobby.LobbyDomain
import poker.user.User
import poker.utils.Either
import poker.utils.failure
import poker.utils.success
import transaction.TransactionManager
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

sealed class LobbyError {
    data object LobbyNotFound : LobbyError()

    data object LobbyFull : LobbyError()

    data object LobbyAlreadyExists : LobbyError()

    data object NoLobbiesExist : LobbyError()

    data object AlreadyInLobby : LobbyError()

    data object NotInLobby : LobbyError()

    data object LobbyHostNotFound : LobbyError()

    data object NotLobbyHost : LobbyError()

    data object MatchNotFound : LobbyError()

    // NOVO: Adiciona erros específicos de Match (se necessário) ou confia no Either
    data object NotEnoughPlayers : LobbyError()

    data object MatchAlreadyStarted : LobbyError()
}

typealias LobbyResult<T> = Either<LobbyError, T>

@Named
class LobbyServices(
    private val transactionManager: TransactionManager,
    private val lobbyDomain: LobbyDomain,
) {
    private val lock = ReentrantLock()

    private val lobbyListeners = ConcurrentHashMap<Int, MutableList<EventEmitter>>()

    fun addLobbyListener(
        lobbyId: Int,
        emitter: EventEmitter,
    ) {
        // Obtém a lista de listeners para este lobby, ou cria uma nova
        val listeners =
            lobbyListeners.computeIfAbsent(lobbyId) {
                // Usamos uma lista sincronizada para ser thread-safe
                mutableListOf<EventEmitter>()
            }

        // Adiciona o novo listener
        synchronized(listeners) {
            listeners.add(emitter)
        }

        // Define o que acontece quando o cliente se desconecta (timeout, fechar browser, etc.)
        val removalCallback: () -> Unit = {
            synchronized(listeners) {
                listeners.remove(emitter)
            }
        }
        emitter.onCompletion(removalCallback) // Se fechar normalmente
        emitter.onError { removalCallback() } // Se der erro
    }

    private fun notifyLobby(
        lobbyId: Int,
        event: LobbyEvent,
    ) {
        // Obtém a lista de listeners atual
        val listeners = lobbyListeners[lobbyId] ?: return

        // Envia o evento para cada um
        synchronized(listeners) {
            // Iteramos numa cópia para evitar ConcurrentModificationException
            // se um listener for removido enquanto notificamos
            listeners.toList().forEach { emitter ->
                try {
                    emitter.emit(event)
                } catch (e: Exception) {
                    // Se houver erro, o callback onError será chamado e remove o listener
                }
            }
        }
    }

    fun notifyMatchStarted(
        lobbyId: Int,
        matchId: Int,
    ) {
        notifyLobby(lobbyId, LobbyEvent.MatchStarted(lobbyId, matchId))
    }

    fun createLobby(
        name: String,
        isPublic: Boolean,
        hostId: Int,
        rounds: Int,
        expectedPlayers: Int,
        ante: Int,
        timeout: Long,
    ): LobbyResult<Lobby> =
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
                val lobby =
                    it.lobbyRepository.getLobbyById(id)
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

    fun leaveLobby(
        lobbyId: Int,
        userId: Int,
    ): LobbyResult<Unit> =
        lock.withLock {
            transactionManager.run {
                val lobby =
                    it.lobbyRepository.getLobbyById(lobbyId)
                        ?: return@run failure(LobbyError.LobbyNotFound)

                if (!lobbyDomain.isPlayerInLobby(lobby, userId)) {
                    return@run failure(LobbyError.NotInLobby)
                }
                val username = lobby.players.find { it.id == userId }?.name ?: "Jogador"
                it.lobbyRepository.removePlayerFromLobby(lobbyId, userId)
                if (lobby.host.id == userId) {
                    lobby.players.forEach { player ->
                        if (player.id != userId) {
                            it.lobbyRepository.removePlayerFromLobby(lobbyId, player.id)
                            notifyPlayerLobbyClosed(player.id, lobbyId)
                        }
                    }
                    it.lobbyRepository.deleteLobby(lobbyId)
                }
                notifyLobby(
                    lobbyId,
                    LobbyEvent.PlayerLeft(lobbyId, userId, username),
                )
                success(Unit)
            }
        }

    fun notifyPlayerLobbyClosed(
        playerId: Int,
        lobbyId: Int,
    ) {
        println("A notificar o jogador $playerId: O Lobby $lobbyId foi fechado")
    }

    fun deleteLobby(lobbyId: Int): LobbyResult<Unit> =
        transactionManager.run {
            it.lobbyRepository.getLobbyById(lobbyId)
                ?: return@run failure(LobbyError.LobbyNotFound)
            it.lobbyRepository.deleteLobby(lobbyId)
            success(Unit)
        }

    fun joinLobby(
        lobbyId: Int,
        user: User,
    ): LobbyResult<Unit> =
        lock.withLock {
            transactionManager.run {
                val lobby =
                    it.lobbyRepository.getLobbyById(lobbyId)
                        ?: return@run failure(LobbyError.LobbyNotFound)

                if (lobbyDomain.isPlayerInLobby(lobby, user.id)) {
                    return@run failure(LobbyError.AlreadyInLobby)
                }

                if (lobby.players.size >= lobby.expectedPlayers.count) {
                    return@run failure(LobbyError.LobbyFull)
                }

                it.lobbyRepository.addPlayerToLobby(lobbyId, user.id)

                notifyLobby(
                    lobbyId,
                    LobbyEvent.PlayerJoined(lobbyId, user.id, user.name),
                )

                success(Unit)
            }
        }
}
