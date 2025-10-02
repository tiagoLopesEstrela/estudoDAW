package pokerHttp.controllers

import Services.LobbyServices
import com.sun.org.slf4j.internal.LoggerFactory
import domain.poker.user.AuthenticatedUser
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import pokerHttp.Routes
import pokerHttp.model.CreateLobbyInputModel
import pokerHttp.model.Problem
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
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = lobbyService.createLobby(input.name, input.isPublic, user.user.id)
        return when (res) {
            is Either.Right -> {
                val lobby = res.value
                val id = try { (lobby as Any).javaClass.getMethod("getId").invoke(lobby) as Int } catch (e: Exception) {
                    val prop = lobby::class.members.firstOrNull { it.name == "id" }?.call(lobby)
                    (prop as? Int) ?: 0
                }
                ResponseEntity
                    .status(201)
                    .header("Location", Routes.LOBBY.GET.replace("{lobbyId}", id.toString()))
                    .build<Unit>()
            }

            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyAlreadyExists ->
                    Problem.response(409, Problem.channelAlreadyExists)
                Services.LobbyError.LobbyFull ->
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
            is Either.Right<*> -> ResponseEntity.ok(res.value)
            is Either.Left<*> -> when (res.value) {
                Services.LobbyError.NoLobbiesExist -> Problem.response(404, Problem.noChannelsFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
            else -> ResponseEntity.ok(res) // service devolveu algo directo (tipo Any)
        }
    }

    // GET a lobby by id
    @GetMapping(Routes.LOBBY.GET)
    fun getLobby(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<*> {
        val res = lobbyService.getLobbyById(lobbyId)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(res.value)
            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyNotFound -> Problem.response(404, Problem.noChannelsFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
            else -> Problem.response(500, Problem.invalidRequestContent)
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
                Services.LobbyError.LobbyNotFound -> Problem.response(404, Problem.noChannelsFound)
                Services.LobbyError.AlreadyInLobby -> Problem.response(409, Problem.userAlreadyInvited)
                Services.LobbyError.LobbyFull -> Problem.response(409, Problem.lobbyIsFull)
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
        val res = lobbyService.removePlayerFromLobby(lobbyId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(mapOf("success" to true))
            is Either.Left -> when (res.value) {
                Services.LobbyError.LobbyNotFound -> Problem.response(404, Problem.noChannelsFound)
                Services.LobbyError.NotInLobby -> Problem.response(400, Problem.userNotInChannel)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
            else -> Problem.response(500, Problem.invalidRequestContent)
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
                Services.LobbyError.LobbyNotFound -> Problem.response(404, Problem.noChannelsFound)
                else -> Problem.response(400, Problem.invalidRequestContent)
            }
            else -> Problem.response(500, Problem.invalidRequestContent)
        }
    }
}