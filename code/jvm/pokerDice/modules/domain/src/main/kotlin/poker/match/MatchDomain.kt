package poker.match

import org.springframework.stereotype.Component
import poker.Face
import poker.Hand
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import poker.turn.TurnState
import kotlin.random.Random

data class DiceAction(
    val heldIndices: List<Int>,
)

@Component
class MatchDomain {
    fun isMatchFinished(match: Match): Boolean =
        match.currentRound >= match.totalRounds || match.players.count { it.balance >= match.ante } <= 1

    fun startNewRound(match: Match): Round {
        if (match.status == MatchStatus.NOT_STARTED) {
            match.status = MatchStatus.ONGOING
        }
        val hostId = match.players.firstOrNull()?.id ?: 0
        val activePlayers =
            match.players
                .filter { it.balance >= match.ante }
                .sortedWith(compareBy({ it.id != hostId }, { it.id }))
                .toMutableList()

        val pot = activePlayers.size * match.ante
        activePlayers.forEach { it.balance -= match.ante }

        val newRound =
            Round(
                matchId = match.id,
                roundNumber = match.currentRound + 1,
                pot = pot,
                players = activePlayers.toList(),
                turns = mutableListOf(),
                winnerId = null,
            )
        match.rounds.add(newRound)
        match.currentRound += 1

        return newRound
    }

    fun isPlayerTurn(
        round: Round,
        playerId: Int,
        lobbyHostId: Int,
    ): Boolean {
        val playedIds = round.turns.map { it.playerId }.toSet()
        val sortedPlayers = round.players.sortedWith(compareBy({ it.id != lobbyHostId }, { it.id }))
        val nextPlayer = sortedPlayers.firstOrNull { it.id !in playedIds }
        return nextPlayer?.id == playerId
    }

    fun getMatchState(match: Match): MatchState =
        MatchState(
            matchId = match.id,
            currentRound = match.currentRound,
            status = match.status,
            players = match.players,
            rounds = match.rounds,
        )

    fun playTurn(
        round: Round,
        playerId: Int,
        action: DiceAction,
        lobbyHostId: Int
    ): TurnState {
        require(isPlayerTurn(round, playerId, lobbyHostId)) { "Não é a vez do jogador" }

        // Se não há um turno em progresso para esta ronda, é a primeira rolagem.
        val turnState = round.currentTurnState ?: TurnState(
            playerId = playerId,
            currentDice = List(5) { rollDie() }, // Rola 5 dados novos
            rollsLeft = 2 // O jogador tem 2 re-rolagens após esta
        ).also {
            // Guarda o estado inicial na ronda para as próximas chamadas
            round.currentTurnState = it
            return it // Retorna imediatamente após a primeira rolagem
        }

        // Se já existe um estado, é uma re-rolagem.
        require(turnState.rollsLeft > 0) { "Não há mais rolagens disponíveis." }

        // Atualiza os dados, rolando apenas os que não foram segurados
        turnState.currentDice = turnState.currentDice.mapIndexed { idx, face ->
            if (action.heldIndices.contains(idx)) face else rollDie()
        }
        // Decrementa as rolagens restantes
        turnState.rollsLeft -= 1

        return turnState
    }

    fun endPlayerTurn(round: Round, playerId: Int): TurnResult {
        val turnState = round.currentTurnState

        // Validações
        require(turnState != null) { "Nenhum turno em progresso para finalizar." }
        require(turnState.playerId == playerId) { "Não pode finalizar o turno de outro jogador." }

        // Cria o resultado final a partir do estado atual
        val finalHand = Hand(turnState.currentDice)
        val score = finalHand.rank().strength
        val turnResult = TurnResult(
            turnId = null,
            playerId = playerId,
            finalHand = turnState.currentDice.joinToString(" ") { it.symbol },
            score = score
        )

        // Adiciona o resultado FINAL à lista de turnos da ronda
        round.turns.add(turnResult)

        // Limpa o estado do turno atual, preparando para o próximo jogador
        round.currentTurnState = null

        return turnResult
    }

    fun endRound(
        match: Match,
        round: Round,
    ): RoundResult {
        val turns = round.turns
        if (turns.isEmpty()) {
            return RoundResult(roundId = round.roundNumber, winnerId = null, pot = round.pot)
        }

        var maxScore = turns.maxOf { it.score }
        var tiedPlayers = turns.filter { it.score == maxScore }.map { it.playerId }

        while (tiedPlayers.size > 1) {
            val rerollTurns =
                tiedPlayers.map { playerId ->
                    val rerollDice = List(5) { rollDie() }
                    val hand = Hand(rerollDice)
                    val score = hand.rank().strength
                    TurnResult(
                        turnId = null,
                        playerId = playerId,
                        finalHand = rerollDice.joinToString(" ") { it.symbol },
                        score = score,
                    )
                }
            round.turns.addAll(rerollTurns)
            val newMax = rerollTurns.maxOf { it.score }
            tiedPlayers = rerollTurns.filter { it.score == newMax }.map { it.playerId }
            maxScore = newMax
        }

        val winnerId = tiedPlayers.first()
        val winnerUser = match.players.find { it.id == winnerId }
        winnerUser?.balance = (winnerUser?.balance ?: 0) + round.pot
        round.winnerId = winnerId
        match.players = match.players.filter { it.balance >= match.ante }

        val shouldFinish = match.currentRound >= match.totalRounds || match.players.size <= 1
        match.status = if (shouldFinish) MatchStatus.FINISHED else MatchStatus.ONGOING

        return RoundResult(roundId = round.roundNumber, winnerId = winnerId, pot = round.pot)
    }

    private fun rollDie(): Face {
        val faces = Face.values()
        return faces[Random.nextInt(faces.size)]
    }
}
