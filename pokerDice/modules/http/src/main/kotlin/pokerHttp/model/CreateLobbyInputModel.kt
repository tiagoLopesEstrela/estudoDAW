package pokerHttp.model

data class CreateLobbyInputModel(
    val name: String,
    val isPublic: Boolean,
)