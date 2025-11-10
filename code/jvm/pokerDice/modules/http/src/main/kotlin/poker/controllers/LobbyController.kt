package poker.controllers

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import poker.LobbyError
import poker.LobbyServices
import poker.MatchError
import poker.MatchServices
import poker.Routes
import poker.lobby.Lobby
import poker.lobby.LobbyStatus
import poker.model.CreateLobbyInputModel
import poker.model.LobbyDetailOutputModel
import poker.model.LobbyListOutputModel
import poker.model.LobbySummaryOutputModel
import poker.model.MatchByIdModel
import poker.model.PlayerOutputModel
import poker.model.Problem
import poker.sse.SseEmitterAdapter
import poker.user.AuthenticatedUser
import poker.user.User
import poker.utils.Either
import java.util.concurrent.TimeUnit

@RestController
class LobbyController(
    private val lobbyService: LobbyServices,
    private val matchService: MatchServices,
) {
    @PostMapping(Routes.LOBBY.CREATE)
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

    @GetMapping(Routes.LOBBY.GET_ALL)
    fun listLobbies(): ResponseEntity<*> {
        val res = lobbyService.listAvailableLobbies()
        return when (res) {
            is Either.Right -> {
                ResponseEntity.ok(
                    LobbyListOutputModel(
                        lobbies = res.value.map { it.toSummaryOutputModel() },
                    ),
                )
            }
            is Either.Left ->
                when (res.value) {
                    LobbyError.NoLobbiesExist -> Problem.response(404, Problem.nolobbysFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @GetMapping(Routes.LOBBY.GET_BY_ID)
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        val res = lobbyService.getLobbyById(lobbyId)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                if (lobby.status == LobbyStatus.CLOSED) {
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
        val res = lobbyService.joinLobby(lobbyId, user.user)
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
    ): ResponseEntity<*> {
        val res = lobbyService.deleteLobby(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.ok("Lobby apagado com sucesso.")
            is Either.Left ->
                when (res.value) {
                    LobbyError.LobbyNotFound -> Problem.response(404, Problem.nolobbysFound)
                    LobbyError.NotLobbyHost -> Problem.response(403, Problem.notLobbyHost)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @PostMapping(Routes.LOBBY.START)
    fun startMatch(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> =
        when (val createResult = matchService.startMatch(user, lobbyId)) {
            is Either.Left -> {
                when (createResult.value) {
                    is MatchError.NotLobbyHost ->
                        Problem.response(403, Problem.notLobbyHost)
                    is MatchError.NotEnoughPlayers ->
                        Problem.response(409, Problem.notEnoughPlayers)
                    is MatchError.MatchAlreadyStarted ->
                        Problem.response(409, Problem.matchAlreadyStarted)
                    is MatchError.MatchNotFound ->
                        Problem.response(404, Problem.matchNotFound)
                    else ->
                        Problem.response(400, Problem.invalidRequestContent)
                }
            }
            is Either.Right -> {
                val match = createResult.value
                lobbyService.notifyMatchStarted(lobbyId, match.matchId)
                ResponseEntity
                    .status(201)
                    .body(MatchByIdModel(match.matchId))
            }
        }

    @GetMapping(Routes.LOBBY.LISTEN)
    fun listenToLobby(
        @PathVariable lobbyId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<SseEmitter> {
        // 1. Criar um SseEmitter (a "ponte" do Spring) com um timeout longo
        val sseEmitter = SseEmitter(TimeUnit.HOURS.toMillis(1))

        // 2. Criar o nosso "Tradutor" com essa ponte
        val eventEmitterAdapter = SseEmitterAdapter(sseEmitter)

        // 3. Registar o tradutor no serviço, associado a este lobby
        lobbyService.addLobbyListener(lobbyId, eventEmitterAdapter)

        // 4. Enviar uma resposta HTTP 200 para estabelecer a ligação
        return ResponseEntity
            .status(200)
            .header("Content-Type", "text/event-stream; charset=utf-8")
            .header("Connection", "keep-alive")
            .header("X-Accel-Buffering", "no") // Importante para proxies
            .body(sseEmitter)
    }
}

private fun Lobby.toDetailOutputModel() =
    LobbyDetailOutputModel(
        id = this.id.id,
        name = this.name.name,
        description = this.description,
        host = this.host.toPlayerOutputModel(),
        rounds = this.rounds,
        ante = this.ante,
        expectedPlayers = this.expectedPlayers.count,
        state = this.status.name,
        players = this.players.map { it.toPlayerOutputModel() },
    )

private fun Lobby.toSummaryOutputModel() =
    LobbySummaryOutputModel(
        id = this.id.id,
        name = this.name.name,
        hostUsername = this.host.name,
        currentPlayerCount = this.players.size,
        expectedPlayers = this.expectedPlayers.count,
        state = this.status.name,
    )

private fun User.toPlayerOutputModel() =
    PlayerOutputModel(
        id = this.id,
        name = this.name,
    )
