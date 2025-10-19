package poker.model

data class LobbyOutputModel(
    val id: Int,
    val name: String,
    val isPublic: Boolean,
    val hostId: Int,
    val hostUsername: String,
    val players: List<Int> = emptyList(),
)
