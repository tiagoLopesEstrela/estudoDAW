package poker

import org.slf4j.LoggerFactory
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.returnResult
import poker.match.DiceAction
import poker.model.PlayTurnModel
import kotlin.test.Test

// data class TokenResponse(val token: String)
// data class InviteCodeResponse(val inviteCode: String)
// data class CreateLobbyResponse(val lobbyId: Int, val name: String, val hostUsername: String)
data class CreateMatchModel(val lobbyId: Int)

data class StartRoundModel(val matchId: Int)

data class EndRoundModel(val matchId: Int, val roundId: Int)

data class MatchStateModel(val matchId: Int)

@SpringBootTest(classes = [PokerDiceApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LobbyAndMatchTests {
    companion object {
        val log = LoggerFactory.getLogger(LobbyAndMatchTests::class.java)
        private const val ADMIN_USERNAME = "admin_lobby"
        private const val ADMIN_PASSWORD = "Admin123!"
        private const val PLAYER_USERNAME = "player1"
        private const val PLAYER_PASSWORD = "PlayerPass123!"
        private const val LOBBY_NAME = "LobbyTestMatch"
    }

    @LocalServerPort
    var port: Int = 0

    @Test
    fun `test full lobby and match lifecycle`() {
        val client =
            WebTestClient.bindToServer()
                .baseUrl("http://localhost:$port${Routes.BASE}")
                .build()

        log.info("=== Registering Admin User ===")
        client.post().uri(Routes.User.REGISTER.removePrefix(Routes.BASE))
            .bodyValue(mapOf("name" to ADMIN_USERNAME, "password" to ADMIN_PASSWORD))
            .exchange()
            .expectStatus().isCreated

        val adminToken =
            client.post().uri(Routes.User.LOGIN.removePrefix(Routes.BASE))
                .bodyValue(mapOf("name" to ADMIN_USERNAME, "password" to ADMIN_PASSWORD))
                .exchange()
                .expectStatus().isOk
                .returnResult<TokenResponse>()
                .responseBody.blockFirst()?.token!!
        log.info("Admin token received: $adminToken")

        log.info("=== Creating Invite Code ===")
        val inviteCode =
            client.post().uri(Routes.User.INVITE.removePrefix(Routes.BASE))
                .header("Authorization", "Bearer $adminToken")
                .exchange()
                .expectStatus().isCreated
                .returnResult<InviteCodeResponse>()
                .responseBody.blockFirst()?.inviteCode!!
        log.info("Invite code created: $inviteCode")

        log.info("=== Registering Player 1 ===")
        client.post().uri(Routes.User.REGISTER.removePrefix(Routes.BASE))
            .bodyValue(
                mapOf(
                    "name" to PLAYER_USERNAME,
                    "password" to PLAYER_PASSWORD,
                    "inviteCode" to inviteCode,
                ),
            )
            .exchange()
            .expectStatus().isCreated

        val playerToken =
            client.post().uri(Routes.User.LOGIN.removePrefix(Routes.BASE))
                .bodyValue(mapOf("name" to PLAYER_USERNAME, "password" to PLAYER_PASSWORD))
                .exchange()
                .expectStatus().isOk
                .returnResult<TokenResponse>()
                .responseBody.blockFirst()?.token!!
        log.info("Player token received: $playerToken")

        log.info("=== Creating Lobby ===")
        val lobbyRequest =
            mapOf(
                "name" to LOBBY_NAME,
                "isPublic" to true,
                "rounds" to 3,
                "expectedPlayers" to 2,
                "ante" to 5,
                "timeout" to 30000L,
            )

        val lobbyId =
            client.post().uri(Routes.LOBBY.CREATEORGETALL.removePrefix(Routes.BASE))
                .header("Authorization", "Bearer $adminToken")
                .bodyValue(lobbyRequest)
                .exchange()
                .expectStatus().isCreated
                .returnResult<CreateLobbyResponse>()
                .responseBody.blockFirst()?.lobbyId!!
        log.info("Lobby created with ID: $lobbyId")

        log.info("=== Player 1 joins lobby ===")
        client.post().uri(Routes.LOBBY.JOIN.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $playerToken")
            .exchange()
            .expectStatus().isOk

        log.info("=== Creating Match from Lobby ===")
        val matchResponse =
            client.post().uri(Routes.MATCH.CREATE.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
                .header("Authorization", "Bearer $adminToken")
                .exchange()
                .expectStatus().isOk
                .returnResult<CreateMatchModel>()
                .responseBody.blockFirst()!!
        log.info("Match created for Lobby ID ${matchResponse.lobbyId}")

        val matchId = matchResponse.lobbyId // simplificação, id coincide neste caso

        log.info("=== Starting Round ===")
        val startRound =
            client.post().uri(Routes.MATCH.START.replace("{matchId}", matchId.toString()).removePrefix(Routes.BASE))
                .header("Authorization", "Bearer $adminToken")
                .exchange()
                .expectStatus().isOk
                .returnResult<StartRoundModel>()
                .responseBody.blockFirst()!!
        log.info("Round started for match ID: ${startRound.matchId}")

        val roundId = 1 // para o teste, assumimos round 1

        log.info("=== Player 1 plays turn ===")
        val playTurnBody =
            PlayTurnModel(
                matchId = matchId,
                playerId = 2,
                action =
                    DiceAction(
                        heldIndices = TODO(),
                    ),
            )

        client.post()
            .uri(Routes.MATCH.PLAY.replace("{matchId}", matchId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $playerToken")
            .bodyValue(playTurnBody)
            .exchange()
            .expectStatus().isOk

        log.info("=== Ending Round ===")
        val endRoundResponse =
            client.post()
                .uri(
                    Routes.MATCH.END
                        .replace("{matchId}", matchId.toString())
                        .replace("{roundId}", roundId.toString())
                        .removePrefix(Routes.BASE),
                )
                .header("Authorization", "Bearer $adminToken")
                .exchange()
                .expectStatus().isOk
                .returnResult<EndRoundModel>()
                .responseBody.blockFirst()!!

        log.info("Round ${endRoundResponse.roundId} ended for match ${endRoundResponse.matchId}")

        log.info("=== Checking Match State ===")
        val matchState =
            client.post().uri(Routes.MATCH.GET.replace("{matchId}", matchId.toString()).removePrefix(Routes.BASE))
                .header("Authorization", "Bearer $adminToken")
                .exchange()
                .expectStatus().isOk
                .returnResult<MatchStateModel>()
                .responseBody.blockFirst()!!
        log.info("Match State retrieved for match ID: ${matchState.matchId}")

        log.info("Match lifecycle test completed successfully.")
    }
}
