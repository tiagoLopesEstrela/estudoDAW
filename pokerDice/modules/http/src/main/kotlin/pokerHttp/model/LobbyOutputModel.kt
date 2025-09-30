package pokerHttp.model

data class LobbyOutputModel(
    val id: Int,
    val name: String,
    val isPublic: Boolean,
    val hostId: Int,
    val players: List<Int> = emptyList(), // ids dos jogadores; ajusta se quiseres objects mais ricos
)