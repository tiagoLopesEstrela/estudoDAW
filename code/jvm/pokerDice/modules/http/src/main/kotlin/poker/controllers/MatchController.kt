package poker.controllers

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import poker.MatchError
import poker.MatchServices
import poker.Routes
import poker.match.DiceAction
import poker.model.EndRoundModel
import poker.model.EndTurnOutputModel
import poker.model.MatchByIdModel
import poker.model.MatchStateOutputModel
import poker.model.PlayTurnResultModel
import poker.model.PlayerActionModel
import poker.model.PlayerMatchOutputModel
import poker.model.Problem
import poker.model.RoundOutputModel
import poker.model.TurnResultOutputModel
import poker.user.AuthenticatedUser
import poker.user.User
import poker.utils.Either

@RestController
class MatchController(
    private val matchService: MatchServices,
) {
    @GetMapping(Routes.MATCH.GET)
    fun getMatchById(
        @PathVariable matchid: Int,
    ): ResponseEntity<MatchByIdModel> {
        val match =
            matchService.getMatchById(matchid)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            MatchByIdModel(
                matchid,
            ),
        )
    }

    // CREATE e START foram movidos para o LobbyController

    @PostMapping(Routes.MATCH.PLAY)
    fun playTurn(
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
        @RequestBody actionModel: PlayerActionModel,
    ): ResponseEntity<*> {
        val playerId = user.user.id
        val action = DiceAction(heldIndices = actionModel.heldIndices)

        return when (val result = matchService.playTurn(matchId, playerId, action)) {
            is Either.Left -> ResponseEntity.badRequest().body(result.value.toString())
            is Either.Right -> {
                val turnState = result.value
                val responseModel =
                    PlayTurnResultModel(
                        playerId = turnState.playerId,
                        dice = turnState.currentDice.map { it.symbol },
                        rollsLeft = turnState.rollsLeft,
                    )
                ResponseEntity.ok(responseModel)
            }
        }
    }

    @PostMapping(Routes.MATCH.END_TURN)
    fun endTurn(
        @PathVariable matchId: Int,
        user: AuthenticatedUser,
    ): ResponseEntity<*> {
        val res = matchService.endPlayerTurn(matchId, user.user.id)
        return when (res) {
            is Either.Right -> ResponseEntity.ok(EndTurnOutputModel(matchId = matchId, finalHand = res.value.finalHand))
            is Either.Left ->
                when (res.value) {
                    MatchError.RoundNotFound -> Problem.response(404, Problem.roundNotFound)
                    MatchError.NotYourTurn -> Problem.response(403, Problem.notYourTurn)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
        }
    }

    @GetMapping(Routes.MATCH.RESULT)
    fun getMatchState(
        @PathVariable matchId: Int,
    ): ResponseEntity<*> {
        val stateResult = matchService.getMatchState(matchId)

        return when (stateResult) {
            is Either.Left ->
                when (stateResult.value) {
                    MatchError.MatchNotFound -> Problem.response(404, Problem.matchNotFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }

            is Either.Right -> {
                val matchStateDomain = stateResult.value

                val matchStateOutput =
                    MatchStateOutputModel(
                        matchId = matchStateDomain.matchId,
                        currentRound = matchStateDomain.currentRound,
                        status = matchStateDomain.status.toString(),
                        players = matchStateDomain.players.map { it.toPlayerMatchOutputModel() },
                        rounds =
                            matchStateDomain.rounds.map { round ->
                                RoundOutputModel(
                                    roundNumber = round.roundNumber,
                                    pot = round.pot,
                                    winnerId = round.winnerId,
                                    currentPlayerId = round.currPlayerId,
                                    turns =
                                        round.turns.map { turn ->
                                            TurnResultOutputModel(
                                                playerId = turn.playerId,
                                                finalHand = turn.finalHand,
                                                score = turn.score,
                                            )
                                        },
                                )
                            }, // matchStateDomain.rounds
                    )

                ResponseEntity.ok(matchStateOutput)
            }
        }
    }

    @PostMapping(Routes.MATCH.END)
    fun endRound(
        @PathVariable matchId: Int,
        @PathVariable roundId: Int,
    ): ResponseEntity<*> {
        val result = matchService.endRound(matchId, roundId)
        return when (result) {
            is Either.Left ->
                when (result.value) {
                    MatchError.MatchNotFound -> Problem.response(404, Problem.matchNotFound)
                    MatchError.RoundNotFound -> Problem.response(404, Problem.roundNotFound)
                    else -> Problem.response(400, Problem.invalidRequestContent)
                }
            is Either.Right ->
                ResponseEntity
                    .status(200)
                    .body(EndRoundModel(matchId = matchId, roundId = roundId))
        }
    }
}

private fun User.toPlayerMatchOutputModel() =
    PlayerMatchOutputModel(
        id = this.id,
        name = this.name,
        balance = this.balance,
    )
