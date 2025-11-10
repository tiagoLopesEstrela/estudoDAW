package poker.sse

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import poker.events.EventEmitter
import poker.events.GlobalEvent
import poker.events.LobbyEvent

/**
 * Esta é a classe "Adaptador".
 * Ela implementa a nossa interface EventEmitter de domínio e,
 * "por baixo dos panos", usa o SseEmitter do Spring.
 */
class SseEmitterAdapter(
    private val sseEmitter: SseEmitter,
) : EventEmitter {
    override fun emit(event: LobbyEvent) {
        val sseEventBuilder =
            SseEmitter
                .event()
                .name(event.type) // Define o nome do evento (ex: "player_joined")

        when (event) {
            // Para estes eventos, enviamos o objeto de dados completo
            is LobbyEvent.PlayerJoined,
            is LobbyEvent.PlayerLeft,
            is LobbyEvent.MatchStarted,
            -> sseEventBuilder.data(event)

            // Para o keep-alive, um simples comentário basta
            is LobbyEvent.KeepAlive -> sseEventBuilder.comment(event.timestamp.toString())
        }

        try {
            // Envia o evento para o cliente
            sseEmitter.send(sseEventBuilder)
        } catch (e: Exception) {
            // Se falhar (ex: cliente desconectou), o onCompletion/onError tratará
            // de remover este listener da lista no LobbyServices.
        }
    }

    override fun emit(event: GlobalEvent) {
        val sseEventBuilder =
            SseEmitter
                .event()
                .name(event.type) // ex: "invite_received"

        when (event) {
            is GlobalEvent.InviteReceived -> sseEventBuilder.data(event)
            is GlobalEvent.KeepAlive -> sseEventBuilder.comment(event.timestamp.toString())
        }

        sseEmitter.send(sseEventBuilder)
    }

    // Apenas delegamos as chamadas de gestão de ciclo de vida
    override fun onCompletion(callback: () -> Unit) = sseEmitter.onCompletion(callback)

    override fun onError(callback: (Throwable) -> Unit) = sseEmitter.onError(callback)

    override fun complete() = sseEmitter.complete()
}
