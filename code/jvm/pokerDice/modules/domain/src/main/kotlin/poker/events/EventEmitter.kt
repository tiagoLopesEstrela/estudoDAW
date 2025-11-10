package poker.events

interface EventEmitter {
    fun emit(event: LobbyEvent)
    // Pode adicionar MatchEvent aqui mais tarde
    // fun emit(event: MatchEvent)

    fun complete()

    fun onCompletion(callback: () -> Unit)

    fun onError(callback: (Throwable) -> Unit)
}
