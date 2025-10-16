package poker

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.web.reactive.server.WebTestClient
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserRegisterTest {
    @LocalServerPort
    var port: Int = 0
    private fun newTestUserName() = "user-${abs(Random.nextLong())}"
    @Test
    fun `can create an user`() {
        val client = WebTestClient.bindToServer().baseUrl("http://localhost:$port/api").build()

        val name = newTestUserName()
        val password = "Lamasu27@!jjh"

        client.post().uri("/register")
            .bodyValue(
                mapOf(
                    "name" to name,
                    "password" to password
                ),
            )
            .exchange()
            .expectStatus().isCreated
            .expectHeader().value("location") {
                assertTrue(it.startsWith("/api/login"))
            }
    }

}

