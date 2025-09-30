package pokerHttp.controllers

import Services.LobbyServices
import com.sun.org.slf4j.internal.LoggerFactory
import domain.poker.user.AuthenticatedUser
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pokerHttp.Routes
import pokerHttp.model.CreateLobbyInputModel
import utils.Either

@RestController
class LobbyController(
    private val lobbyService: LobbyServices,
) {
    companion object {
        private val log = LoggerFactory.getLogger(LobbyController::class.java)
    }

    @PostMapping(Routes.LOBBY.CREATEORGETALL)
    fun createLobby(
        @RequestBody input: CreateLobbyInputModel,
        user: AuthenticatedUser, // assume resolver fornece
    ): ResponseEntity<*> {
        val res = lobbyService.createLobby(input.name, input.isPublic, user.user.id)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                // tenta mapear propriedades (ajusta se a tua classe Lobby tiver outro shape)
                val id = try { (lobby as Any).javaClass.getMethod("getId").invoke(lobby) as Int } catch (e: Exception) {
                    // fallback: se a Lobby for um data class com "id" público
                    val prop = lobby::class.members.firstOrNull { it.name == "id" }?.call(lobby)
                    (prop as? Int) ?: 0
                }
                ResponseEntity
                    .status(201)
                    .header("Location", Routes.LOBBY.GET.replace("{lobbyId}", id.toString()))
                    .build<Unit>()
            }

            is Either.Left -> {
                when (res.value) {
                    Services.LobbyError.LobbyAlreadyExists ->
                        ResponseEntity.status(409).body(ErrorOutput("Lobby already exists"))
                    Services.LobbyError.LobbyFull ->
                        ResponseEntity.status(409).body(ErrorOutput("Lobby is full"))
                    else ->
                        ResponseEntity.status(400).body(ErrorOutput("Unknown error"))
                }
            }
            else -> ResponseEntity.status(500).body(ErrorOutput("Invalid response from service"))
        }
    }

    // LIST all available lobbies
    @GetMapping(Routes.LOBBY.CREATEORGETALL)
    fun listLobbies(): ResponseEntity<*> {
        val res = lobbyServices.listAvailableLobbies()
        // lidar com Either<LobbyError, List<Lobby>> ou com lista direta
        return when (res) {
            is Either.Right -> ResponseEntity.ok(res.value)
            is Either.Left -> when (res.value) {
                Services.LobbyError.NoLobbiesExist -> ResponseEntity.status(204).build<Unit>()
                else -> ResponseEntity.status(400).body(ErrorOutput("Error listing lobbies"))
            }
            else -> {
                // se o service devolveu uma lista directa
                ResponseEntity.ok(res)
            }
        }
    }

    // GET a lobby by id
    @GetMapping(Routes.LOBBY.GET)
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        val res = lobbyServices.getLobbyById(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(res.value)
            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyNotFound -> ResponseEntity.status(404).body(ErrorOutput("Lobby not found"))
                else -> ResponseEntity.status(400).body(ErrorOutput("Error fetching lobby"))
            }
            else -> ResponseEntity.status(500).body(ErrorOutput("Invalid response from service"))
        }
    }

    // JOIN lobby - TODO: precisa de método em LobbyServices (ex: addPlayerToLobby)
    @PostMapping(Routes.LOBBY.JOIN)
    fun joinLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        // Ainda não existe método de "join" no LobbyServices que partilhaste.
        // Quando adicionares (por exemplo) fun joinLobby(lobbyId: Int, userId: Int): LobbyResult<Unit>
        // substitui o corpo abaixo por chamada ao service.
        return ResponseEntity.status(501).body(ErrorOutput("Join not implemented yet. Add a join method to LobbyServices."))
    }

    // LEAVE lobby
    @PostMapping(Routes.LOBBY.LEAVE)
    fun leaveLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyServices.removePlayerFromLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(LeaveOutput(true))
            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyNotFound -> ResponseEntity.status(404).body(ErrorOutput("Lobby not found"))
                Services.LobbyError.NotInLobby -> ResponseEntity.status(400).body(ErrorOutput("User not in lobby"))
                else -> ResponseEntity.status(400).body(ErrorOutput("Error leaving lobby"))
            }
            else -> ResponseEntity.status(500).body(ErrorOutput("Invalid response from service"))
        }
    }

    // DELETE / close lobby
    @DeleteMapping(Routes.LOBBY.DELETE)
    fun deleteLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        // opcional: verificar se user.user.id é o host — essa lógica pode estar no service
        val res = lobbyServices.closeLobby(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.noContent().build<Unit>()
            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyNotFound -> ResponseEntity.status(404).body(ErrorOutput("Lobby not found"))
                else -> ResponseEntity.status(400).body(ErrorOutput("Error closing lobby"))
            }
            else -> ResponseEntity.status(500).body(ErrorOutput("Invalid response from service"))
        }
    }
}