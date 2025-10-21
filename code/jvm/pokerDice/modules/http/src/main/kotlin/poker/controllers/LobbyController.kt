package poker.controllers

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
import poker.lobby.Lobby
import poker.model.CreateLobbyInputModel
import poker.model.LobbyDetailOutputModel
import poker.model.LobbyListOutputModel
import poker.model.LobbySummaryOutputModel
import poker.model.PlayerOutputModel
import poker.model.Problem
import poker.user.AuthenticatedUser
import poker.user.User
import poker.utils.Either

@RestController
class LobbyController(
    private val lobbyService: LobbyServices,
) {
    @PostMapping(Routes.LOBBY.CREATEORGETALL)
    fun createLobby(
        @RequestBody input: CreateLobbyInputModel,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res =
            lobbyService.createLobby(
                input.name,
                input.isPublic,
                user.user.id,
                input.rounds,
                input.expectedPlayers,
                input.ante,
                input.timeout,
            )
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                ResponseEntity
                    .status(201)
                    // CORREÇÃO 2: Construir o URL do novo recurso
                    .header("Location", "/api/lobbies/${lobby.id.id}")
                    .body(lobby.toDetailOutputModel())
            }

            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyAlreadyExists ->
                        Problem.response(409, Problem.lobbyAlreadyExists)
                    else ->
                        Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @GetMapping(Routes.LOBBY.CREATEORGETALL)
    fun listLobbies(): ResponseEntity<*> {
        val res = lobbyService.listAvailableLobbies()
        return when (res) {
            is Either.Right -> {
                ResponseEntity.ok(
                    LobbyListOutputModel(
                        lobbies = res.value.map { it.toSummaryOutputModel() }
                    )
                )
            }
            is Either.Left ->
                when (res.value) {
                    LobbyError.NoLobbiesExist -> Problem.response(404, Problem.nolobbysFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @GetMapping(Routes.LOBBY.GET)
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        val res = lobbyService.getLobbyById(lobbyId)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                // CORREÇÃO 1: Usar 'description' para verificar o estado
                if (lobby.description == "CLOSED") {
                    Problem.response(404, Problem.nolobbysFound)
                } else {
                    ResponseEntity.ok(lobby.toDetailOutputModel())
                }
            }
            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @PostMapping(Routes.LOBBY.JOIN)
    fun joinLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.joinLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(mapOf("message" to "Entrou no lobby com sucesso."))
            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                    LobbyError.AlreadyInLobby -> Problem.response(409, Problem.userAlreadyInvited)
                    LobbyError.LobbyFull -> Problem.response(409, Problem.lobbyIsFull)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @PostMapping(Routes.LOBBY.LEAVE)
    fun leaveLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.leaveLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(mapOf("message" to "Saiu do lobby com sucesso."))
            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                    LobbyError.NotInLobby -> Problem.response(400, Problem.userNotInLobby)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @DeleteMapping(Routes.LOBBY.DELETE)
    fun deleteLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.deleteLobby(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.noContent().build<Unit>()
            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    private fun Lobby.toDetailOutputModel() = LobbyDetailOutputModel(
        id = this.id.id,
        name = this.name.name,
        description = this.description,
        host = this.host.toPlayerOutputModel(),
        rounds = this.rounds,
        ante = this.ante,
        expectedPlayers = this.expectedPlayers.count,
        state = this.description, // CORREÇÃO 1: Usar 'description' como 'state'
        players = this.players.map { it.toPlayerOutputModel() }
    )

    private fun Lobby.toSummaryOutputModel() = LobbySummaryOutputModel(
        id = this.id.id,
        name = this.name.name,
        hostUsername = this.host.name,
        currentPlayerCount = this.players.size,
        expectedPlayers = this.expectedPlayers.count,
        state = this.description // CORREÇÃO 1: Usar 'description' como 'state'
    )

    private fun User.toPlayerOutputModel() = PlayerOutputModel(
        id = this.id,
        name = this.name
    )
}

