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
import poker.model.CreateMatchModel
import poker.model.EndRoundModel
import poker.model.MatchByIdModel
import poker.model.MatchStateModel
import poker.model.PlayTurnResultModel
import poker.model.PlayerActionModel
import poker.model.StartRoundModel
import poker.user.AuthenticatedUser
import poker.utils.Either

@RestController
class MatchController(
    private val matchService: MatchServices,
) {
    @GetMapping(Routes.MATCH.GET)
    fun getMatchById(
        @PathVariable id: Int,
    ): ResponseEntity<MatchByIdModel> {
        val match =
            matchService.getMatchById(id)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            MatchByIdModel(
                id,
            ),
        )
    }

    @PostMapping(Routes.MATCH.CREATE)
    fun createMatch(
        @PathVariable lobbyId: Int,
    ): ResponseEntity<CreateMatchModel> {
        val match =
            matchService.createMatch(lobbyId)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(CreateMatchModel(lobbyId = lobbyId))
    }

    @PostMapping(Routes.MATCH.START)
    fun startRound(
        @PathVariable matchId: Int,
        user: AuthenticatedUser // <-- ADICIONA ISTO!
    ): ResponseEntity<*> { // Mudei para <*> para poder devolver erros

        val playerId = user.user.id // <-- Obtém o ID do utilizador que fez o pedido

        // Agora passamos o playerId para a camada de serviço
        return when (val result = matchService.startRound(matchId, playerId)) {
            is Either.Left -> {
                // Devolve um erro claro se a lógica falhar
                when (result.value) {
                    is MatchError.NotLobbyHost ->
                        ResponseEntity.status(403).body("Apenas o anfitrião do lobby pode iniciar a partida.") // 403 Forbidden
                    else ->
                        ResponseEntity.notFound().build<Unit>()
                }
            }
            is Either.Right -> {
                // Se tudo correr bem, devolve o sucesso
                ResponseEntity.ok(StartRoundModel(matchId))
            }
        }
    }

    @PostMapping(Routes.MATCH.PLAY)
    fun playTurn(
        @PathVariable matchId: Int,
        user: AuthenticatedUser, // <-- A tua pipeline de autenticação vai preencher isto automaticamente.
        @RequestBody actionModel: PlayerActionModel,
    ): ResponseEntity<*> {

        val playerId = user.user.id // <-- Perfeito! Obténs o ID de forma segura.
        val action = DiceAction(heldIndices = actionModel.heldIndices)

        return when (val result = matchService.playTurn(matchId, playerId, action)) {
            is Either.Left -> ResponseEntity.badRequest().body(result.value.toString())
            is Either.Right -> {
                val turnState = result.value
                val responseModel = PlayTurnResultModel(
                    playerId = turnState.playerId,
                    dice = turnState.currentDice.map { it.symbol }, // ou it.name
                    rollsLeft = turnState.rollsLeft
                )
                ResponseEntity.ok(responseModel)
            }
        }
    }

    @PostMapping(Routes.MATCH.END_TURN) // Lembra-te de adicionar esta rota ao teu ficheiro Routes
    fun endTurn(
        @PathVariable matchId: Int,
        user: AuthenticatedUser, // <-- A injeção funciona aqui também.
    ): ResponseEntity<*> {
        val playerId = user.user.id

        return when (val result = matchService.endPlayerTurn(matchId, playerId)) {
            is Either.Left -> ResponseEntity.badRequest().body(result.value.toString())
            is Either.Right -> ResponseEntity.ok().body("Turno finalizado com sucesso.")
        }
    }


    @PostMapping(Routes.MATCH.RESULT)
    fun getMatchState(
        @PathVariable matchId: Int,
    ): ResponseEntity<MatchStateModel> {
        val state =
            matchService.getMatchState(matchId)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            MatchStateModel(
                matchId,
            ),
        )
    }

    @PostMapping(Routes.MATCH.END)
    fun endRound(
        @PathVariable matchId: Int,
        @PathVariable roundId: Int,
    ): ResponseEntity<EndRoundModel> {
        val result =
            matchService.endRound(matchId, roundId)
                ?: return ResponseEntity.notFound().build()
        return ResponseEntity.ok(
            EndRoundModel(
                matchId,
                roundId,
            ),
        )
    }
}
