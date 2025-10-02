package pokerHttp.controllers

import TokenExternalInfo
import UserRegisterError
import com.sun.org.slf4j.internal.LoggerFactory
import domain.poker.user.AuthenticatedUser
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import pokerHttp.Routes
import pokerHttp.model.*
import services.MatchError
import services.MatchServices
import utils.Either
import java.util.concurrent.TimeUnit

@RestController
class MatchController(
    private val matchService: MatchServices,
) {
    companion object {
        private val log = LoggerFactory.getLogger(MatchController::class.java)
    }

    @GetMapping(Routes.MATCH.GET)
    fun getMatchById(@PathVariable id: Int): ResponseEntity<MatchByIdModel> {
        val match = matchService.getMatchById(id)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            MatchByIdModel(
                id
            )
        )
    }

    @PostMapping(Routes.MATCH.CREATE)
    fun createMatch(@PathVariable lobbyId: Int): ResponseEntity<CreateMatchModel> {
        val match = matchService.createMatch(lobbyId)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
                CreateMatchModel(
                    lobbyId = lobbyId
                )
            )
    }


    @PostMapping(Routes.MATCH.START)
    fun startRound(@PathVariable matchId: Int): ResponseEntity<StartRoundModel> {
        val round = matchService.startRound(matchId)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            StartRoundModel(
                matchId
            )
        )
    }

    @PostMapping(Routes.MATCH.PLAY)
    fun playTurn(@RequestBody input: PlayTurnModel): ResponseEntity<*> {
        val turn = matchService.playTurn(input.matchId, input.playerId, input.action)
            ?: return ResponseEntity.notFound().build<Unit>()
        return ResponseEntity.ok(
            PlayTurnModel(
                matchId = input.matchId,
                playerId = input.playerId,
                action = input.action
            )
        )
    }

    @PostMapping(Routes.MATCH.RESULT)
    fun getMatchState(@PathVariable matchId: Int): ResponseEntity<MatchStateModel> {
        val state = matchService.getMatchState(matchId)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            MatchStateModel(
                matchId
            )
        )
    }
    @PostMapping(Routes.MATCH.END)
    fun endRound(@PathVariable matchId: Int): ResponseEntity<EndRoundModel> {
        val result = matchService.endRound(matchId)
            ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            EndRoundModel(
                matchId
            )
        )
    }
}

