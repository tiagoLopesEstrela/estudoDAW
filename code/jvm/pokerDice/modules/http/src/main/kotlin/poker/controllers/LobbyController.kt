package poker.controllers


import poker.user.AuthenticatedUser
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import poker.LobbyError
import poker.LobbyServices
import poker.Routes
import poker.model.CreateLobbyInputModel
import poker.model.CreateLobbyResponse
import poker.model.LobbyListOutputModel
import poker.model.LobbyOutputModel
import poker.model.Problem
import poker.utils.Either

@RestController
class LobbyController(
    private val lobbyService: LobbyServices,
) {
    /*companion object {
        private val log = LoggerFactory.getLogger(LobbyController::class.java)
    }*/

    @PostMapping(Routes.LOBBY.CREATEORGETALL)
    fun createLobby(
        @RequestBody input: CreateLobbyInputModel,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.createLobby(input.name, input.isPublic, user.user.id, input.rounds, input.expectedPlayers, input.ante, input.timeout)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                ResponseEntity.status(201).body(CreateLobbyResponse(lobby.id.id, lobby.name.name, lobby.host.name))
            }

            is Either.Left -> when (res.value) {
                LobbyError.LobbyAlreadyExists ->
                    Problem.response(409, Problem.lobbyAlreadyExists)
                LobbyError.LobbyFull ->
                    Problem.response(409, Problem.dontHavePermission)
                else ->
                    Problem.response(400, Problem.invalidRequestContent)
            }
            else -> Problem.response(500, Problem.invalidRequestContent)
                }
            }

    // LIST all available lobbies
    @GetMapping(Routes.LOBBY.CREATEORGETALL)
    fun listLobbies(): ResponseEntity<*> {
        val res = lobbyService.listAvailableLobbies()
        return when (res) {
            is Either.Right -> {
                val output = LobbyListOutputModel(
                    lobbies = res.value.map { lobby ->
                        LobbyOutputModel(
                            id = lobby.id.id,
                            name = lobby.name.name,
                            isPublic = lobby.description == "Public",
                            hostId = lobby.host.id,
                            players = lobby.players.map { it.id },
                            hostUsername = lobby.host.name,
                        )
                    }
                )
                ResponseEntity.ok(output)
            }
            is Either.Left -> when (res.value) {
                LobbyError.NoLobbiesExist -> Problem.response(404, Problem.nolobbysFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
        }
    }

    // GET a lobby by id
    @GetMapping(Routes.LOBBY.GET)
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        val res = lobbyService.getLobbyById(lobbyId)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                // Se o lobby estiver fechado, retornar 404
                if (lobby.description == "CLOSED") {
                    Problem.response(404, Problem.nolobbysFound)
                } else {
                    ResponseEntity.ok(lobby)
                }
            }
            is Either.Left -> when (res.value) {
                LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
        }
    }

    // JOIN lobby - placeholder (501) até teres método no service
    @PostMapping(Routes.LOBBY.JOIN)
    fun joinLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.joinLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(mapOf("success" to true))
            is Either.Left -> when (res.value) {
                LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                LobbyError.AlreadyInLobby -> Problem.response(409, Problem.userAlreadyInvited)
                LobbyError.LobbyFull -> Problem.response(409, Problem.lobbyIsFull)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
        }
    }

    // LEAVE lobby
    @PostMapping(Routes.LOBBY.LEAVE)
    fun leaveLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.leaveLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(
                mapOf(
                    "success" to true,  3.3
                    "players" to res.value.players.map { it.id },
                    "lobbyStatus" to res.value.status
                )
            )
            is Either.Left -> when (res.value) {
                LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                LobbyError.NotInLobby -> Problem.response(400, Problem.userNotInLobby)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
        }
    }

    // DELETE / close lobby
    @DeleteMapping(Routes.LOBBY.DELETE)
    fun deleteLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.closeLobby(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.noContent().build<Unit>()
            is Either.Left -> when (res.value) {
                LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
            else -> Problem.response(500, Problem.invalidRequestContent)
        }
    }
}