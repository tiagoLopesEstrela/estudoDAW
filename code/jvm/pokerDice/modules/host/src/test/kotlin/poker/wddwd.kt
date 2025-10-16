package poker

import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.returnResult
import kotlin.test.Test

data class TokenResponse(val token: String)
data class InviteCodeResponse(val inviteCode: String)
data class CreateLobbyResponse(val lobbyId: Int, val name: String, val hostUsername: String)
data class LobbyInfo(val id: Int, val name: String, val hostUsername: String, val currentPlayers: Int, val maxPlayers: Int, val rounds: Int)
data class LobbiesResponse(val lobbies: List<LobbyInfo>)


@SpringBootTest(classes = [PokerDiceApplication::class], webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PresentationTests {
    companion object {
        val log = LoggerFactory.getLogger(PresentationTests::class.java)
        private const val ADMIN_USERNAME = "admin"
        private const val ADMIN_PASSWORD = "Admin123!"
        private const val NEW_USER_USERNAME = "PokerUserTest"
        private const val NEW_USER_PASSWORD = "UserPassword123!"
        private const val LOBBY_NAME = "TestLobby"
    }

    @LocalServerPort
    var port: Int = 0

    @Test
    fun `test user authentication and lobby lifecycle`() {
        val client = WebTestClient.bindToServer()
            .baseUrl("http://localhost:$port${Routes.BASE}")
            .build()

        var adminToken: String? = null
        var newUserToken: String? = null
        var inviteCode: String? = null
        var lobbyId: Int? = null

        // --- 1. Register Admin ---
        log.info("--- 1. Registering Admin User ---")
        client.post().uri(Routes.User.REGISTER.removePrefix(Routes.BASE))
            .bodyValue(mapOf("name" to ADMIN_USERNAME, "password" to ADMIN_PASSWORD))
            .exchange()
            .expectStatus().isCreated
        log.info("Admin user '$ADMIN_USERNAME' registered successfully.")

        // --- 2. Admin login ---
        log.info("--- 1. Testing Admin Login ---")
        adminToken = client.post().uri(Routes.User.LOGIN.removePrefix(Routes.BASE))
            .bodyValue(mapOf("name" to ADMIN_USERNAME, "password" to ADMIN_PASSWORD))
            .exchange()
            .expectStatus().isOk
            .returnResult<TokenResponse>()
            .responseBody.blockFirst()?.token
        check(adminToken != null) { "Admin Token is null" }
        log.info("Admin Token received: $adminToken")

        // --- 3. Create Invite Code ---
        log.info("--- 2. Creating User Invite Code ---")
        inviteCode = client.post().uri(Routes.User.INVITE.removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $adminToken")
            .exchange()
            .expectStatus().isCreated
            .returnResult<InviteCodeResponse>()
            .responseBody.blockFirst()?.inviteCode
        check(inviteCode != null) { "Invite Code is null" }
        log.info("Invite Code: $inviteCode")

        // --- 4. Register New User ---
        log.info("--- 3. Registering New User ---")
        client.post().uri(Routes.User.REGISTER.removePrefix(Routes.BASE))
            .bodyValue(mapOf(
                "name" to NEW_USER_USERNAME,
                "password" to NEW_USER_PASSWORD,
                "inviteCode" to inviteCode
            ))
            .exchange()
            .expectStatus().isCreated
        log.info("User '$NEW_USER_USERNAME' registered successfully.")

        // --- 5. New User login ---
        log.info("--- 4. Testing Login with New User ---")
        newUserToken = client.post().uri(Routes.User.LOGIN.removePrefix(Routes.BASE))
            .bodyValue(mapOf("name" to NEW_USER_USERNAME, "password" to NEW_USER_PASSWORD))
            .exchange()
            .expectStatus().isOk
            .returnResult<TokenResponse>()
            .responseBody.blockFirst()?.token
        check(newUserToken != null) { "New User Token is null" }
        log.info("New User Token received: $newUserToken")

        // --- 6. Create Lobby ---
        log.info("--- 5. Creating Lobby ---")
        val lobbyRequest = mapOf(
            "name" to LOBBY_NAME,
            "isPublic" to true,
            "rounds" to 3,
            "expectedPlayers" to 4,
            "ante" to 10,
            "timeout" to 60000L
        )
        lobbyId = client.post().uri(Routes.LOBBY.CREATEORGETALL.removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $newUserToken")
            .bodyValue(lobbyRequest)
            .exchange()
            .expectStatus().isCreated
            .returnResult<CreateLobbyResponse>()
            .responseBody.blockFirst()?.lobbyId
        check(lobbyId != null) { "Lobby ID is null" }
        log.info("Lobby created with ID: $lobbyId")

        // --- 7. Admin joins lobby ---
        log.info("--- 6. Admin Joining Lobby ---")
        client.post().uri(Routes.LOBBY.JOIN.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $adminToken")
            .exchange()
            .expectStatus().isOk
        log.info("Admin joined lobby ID: $lobbyId")

        // --- 7a. New User (Host) joins lobby ---
        log.info("--- 7a. Host (New User) Joining Lobby ---")
        client.post().uri(Routes.LOBBY.JOIN.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $newUserToken")
            .exchange()
            .expectStatus().isOk
        log.info("Host '$NEW_USER_USERNAME' joined lobby ID: $lobbyId")

        // --- 8. Host leaves lobby ---
        log.info("--- 8. Host (New User) Leaving Lobby ---")
        client.post().uri(Routes.LOBBY.LEAVE.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $newUserToken")
            .exchange()
            .expectStatus().isOk
        log.info("Host '$NEW_USER_USERNAME' left and closed lobby ID: $lobbyId")

        // --- 9. Verify lobby is closed ---
        log.info("--- 9. Attempting to get closed Lobby Info ---")
        client.get().uri(Routes.LOBBY.GET.replace("{lobbyId}", lobbyId.toString()).removePrefix(Routes.BASE))
            .header("Authorization", "Bearer $adminToken")
            .exchange()
            .expectStatus().isNotFound
        log.info("Lobby access failed as expected (Lobby Closed).")
    }
}