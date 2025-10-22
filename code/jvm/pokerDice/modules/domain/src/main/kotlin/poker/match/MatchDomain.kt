package poker.match

import org.springframework.stereotype.Component
import poker.Face
import poker.Hand
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import poker.turn.TurnState
import kotlin.random.Random
import poker.user.User
import java.util.concurrent.ConcurrentHashMap

data class DiceAction(
    val heldIndices: List<Int>,
)

@Component
class MatchDomain {
    private val activeTurns = ConcurrentHashMap<Int?, TurnState>()
    fun isMatchFinished(match: Match): Boolean =
        match.currentRound >= match.totalRounds || match.players.count { it.balance >= match.ante } <= 1

    fun startNewRound(match: Match): Round {
        if (match.status == MatchStatus.NOT_STARTED) {
            match.status = MatchStatus.ONGOING
        }

        val hostId = match.players.firstOrNull()?.id ?: 0

        val eligiblePlayers = match.players.filter { it.balance >= match.ante }

        val initialStartPlayerId = if (match.currentRound == 0) {
            eligiblePlayers.minOfOrNull { it.id } ?: hostId
        } else {
            val previousStartPlayerId = match.rounds.lastOrNull()?.players?.firstOrNull()?.id ?: eligiblePlayers.minOfOrNull { it.id } ?: hostId
            val previousStartIndex = eligiblePlayers.indexOfFirst { it.id == previousStartPlayerId }
            val nextStartIndex = (previousStartIndex + 1) % eligiblePlayers.size
            eligiblePlayers[nextStartIndex].id
        }

        val sortedPlayersForRound = eligiblePlayers.sortedWith(compareBy { it.id != initialStartPlayerId })

        val pot = sortedPlayersForRound.size * match.ante
        sortedPlayersForRound.forEach { it.balance -= match.ante }

        val newRound =
            Round(
                matchId = match.id,
                roundNumber = match.currentRound + 1,
                pot = pot,
                players = sortedPlayersForRound.toList(),
                turns = mutableListOf(),
                winnerId = null,
            )

        newRound.currPlayerId = sortedPlayersForRound.first().id

        match.rounds.add(newRound)
        match.currentRound += 1

        return newRound
    }

    fun isPlayerTurn(
        round: Round,
        playerId: Int,
        //lobbyHostId: Int,
    ): Boolean {
        /*val playedCount = round.turns.size

        if (playedCount >= round.players.size) {
            return false
        }

        if (round.currentTurnState != null) {
            return round.currentTurnState!!.playerId == playerId
        }

        val nextPlayerId = round.players.getOrNull(playedCount)?.id
        */
        println("DEBUG TURN: Next ID expected: ${round.currPlayerId}, Recebido: $playerId")
        return round.currPlayerId == playerId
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
        //lobbyHostId: Int
    ): TurnState {
        require(isPlayerTurn(round, playerId)) { "Não é a vez do jogador" }

        val turnState = activeTurns[round.id] ?: TurnState(
            playerId = playerId,
            currentDice = List(5) { rollDie() },
            rollsLeft = 2
        )/*.also {
            round.currentTurnState = it
            return it
        }*/
        require(turnState.rollsLeft > 0) { "Não há mais rolagens disponíveis." }
        turnState.currentDice = turnState.currentDice.mapIndexed { idx, face ->
            if (action.heldIndices.contains(idx)) face else rollDie()
        }
        turnState.rollsLeft -= 1
        activeTurns[round.id] = turnState

        return turnState
    }

    fun endPlayerTurn(round: Round, playerId: Int): TurnResult {
        val turnState = activeTurns[round.id]
        require(turnState != null) { "Nenhum turno em progresso para finalizar." }
        require(turnState.playerId == playerId) { "Não pode finalizar o turno de outro jogador." }
        val finalHand = Hand(turnState.currentDice)
        val score = finalHand.rank().strength
        val turnResult = TurnResult(
            turnId = null,
            playerId = playerId,
            finalHand = turnState.currentDice.joinToString(" ") { it.symbol },
            score = score
        )

        round.turns.add(turnResult)
        activeTurns.remove(round.id)

        val currentPlayerIndex = round.players.indexOfFirst { it.id == playerId }
        val nextPlayerIndex = currentPlayerIndex + 1


        if (nextPlayerIndex < round.players.size) {
            round.currPlayerId = round.players[nextPlayerIndex].id
        } else {
            round.currPlayerId = null
        }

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