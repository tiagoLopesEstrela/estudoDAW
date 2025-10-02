package poker.lobby

import poker.poker.Player
import poker.user.User
import poker.utils.Description
import poker.utils.ExpectedPlayers
import poker.utils.Id
import poker.utils.Name
import poker.utils.Rounds
import kotlin.time.Duration

data class Lobby(
    val id: Id,
    val name: Name,
    val host: User,
    val description: Description,
    val rounds: Rounds,
    val players: List<Player>,
    val expectedPlayers: ExpectedPlayers,
    val timeout: Duration
) {
    init {
        require(expectedPlayers.count >= 2) { "Expected players must be at least 2" }
        require(players.size <= expectedPlayers.count) { "Max players exceeded" }
    }
}