package poker

import jakarta.inject.Named
import kotlinx.datetime.Clock
import org.slf4j.LoggerFactory
import poker.events.EventEmitter
import poker.events.GlobalEvent
import poker.events.LobbyEvent
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Interface para serviços que precisam de ser "desligados" graciosamente.
 * Copiado do projeto IMsystem.
 */
interface NeedsShutdown {
    fun shutdown()
}

@Named
class NotificationService : NeedsShutdown {
    companion object {
        private val logger = LoggerFactory.getLogger(NotificationService::class.java)
    }

    // Mapa de UserId para uma lista de Emitters (um user pode ter vários separadores)
    private val listeners = ConcurrentHashMap<Int, MutableList<EventEmitter>>()
    private val lock = ReentrantLock()

    // Scheduler para enviar eventos "keep-alive" e evitar timeouts
    private val scheduler: ScheduledExecutorService =
        Executors.newScheduledThreadPool(1).also {
            // Envia um keep-alive a cada 15 segundos, começando após 15s
            it.scheduleAtFixedRate({ keepAlive() }, 15, 15, TimeUnit.SECONDS)
        }

    override fun shutdown() {
        logger.info("A desligar o NotificationService...")
        scheduler.shutdown()
    }

    fun addEventEmitter(
        listener: EventEmitter,
        userId: Int,
    ) = lock.withLock {
        logger.info("A adicionar listener global para o utilizador {}", userId)
        val userListeners =
            listeners.computeIfAbsent(userId) {
                mutableListOf<EventEmitter>()
            }

        synchronized(userListeners) {
            userListeners.add(listener)
        }

        // Define o que fazer quando a ligação se fecha
        val removalCallback: () -> Unit = {
            lock.withLock {
                logger.info("A remover listener global do utilizador {}", userId)
                synchronized(userListeners) {
                    userListeners.remove(listener)
                    if (userListeners.isEmpty()) {
                        listeners.remove(userId) // Limpa o mapa se for a última ligação
                    }
                }
            }
        }
        listener.onCompletion(removalCallback)
        listener.onError { removalCallback() }
    }

    /**
     * Envia um evento global para um utilizador específico.
     * Chamado pelo UserServices quando, por exemplo, um convite é criado.
     */
    fun sendEventToUser(
        userId: Int,
        event: GlobalEvent,
    ) {
        val userListeners = listeners[userId] ?: return // Utilizador não está online

        logger.info("A enviar evento global {} para o utilizador {}", event.type, userId)
        synchronized(userListeners) {
            userListeners.toList().forEach { emitter ->
                try {
                    emitter.emit(event)
                } catch (e: Exception) {
                    // O callback onError/onCompletion tratará de remover o emitter
                    logger.warn("Falha ao enviar evento para o utilizador {}: {}", userId, e.message)
                }
            }
        }
    }

    /**
     * Envia um evento de keep-alive para TODOS os utilizadores ligados.
     * Isto é crucial para manter as ligações SSE abertas através de proxies.
     */
    private fun keepAlive() =
        lock.withLock {
            val keepAliveEvent = GlobalEvent.KeepAlive(Clock.System.now())
            listeners.values.forEach { list ->
                synchronized(list) {
                    list.toList().forEach { emitter ->
                        try {
                            emitter.emit(keepAliveEvent)
                        } catch (ex: Exception) {
                        }
                    }
                }
            }
        }
}
