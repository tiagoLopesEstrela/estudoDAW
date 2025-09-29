package domain.poker.Lobby

import domain.poker.Player
import domain.poker.User.User
import utils.Description
import utils.ExpectedPlayers
import utils.Id
import utils.Name
import utils.Rounds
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
        require(players.size > 2) { "Expected players must be at least 2" }
        require(players.size <= expectedPlayers.count) {"Max players exceeded"}
    }
}