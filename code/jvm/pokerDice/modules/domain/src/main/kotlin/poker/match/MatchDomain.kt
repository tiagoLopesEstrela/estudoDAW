package poker.match

import org.springframework.stereotype.Component
import poker.Face
import poker.Hand
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import kotlin.random.Random

data class DiceAction(
    val heldIndices: List<Int>,
    val rolls: Int,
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
        diceAction: DiceAction,
        lobbyHostId: Int,
    ): TurnResult {
        require(isPlayerTurn(round, playerId, lobbyHostId)) { "Não é a vez do jogador" }
        require(diceAction.rolls in 0..2) { "Número de rolagens inválido (máximo 2)" }

        var dice = List(5) { rollDie() }
        repeat(diceAction.rolls) {
            dice =
                dice.mapIndexed { idx, face ->
                    if (diceAction.heldIndices.contains(idx)) face else rollDie()
                }
        }

        val hand = Hand(dice)
        val score = hand.rank().strength
        val turn =
            TurnResult(
                turnId = null,
                playerId = playerId,
                finalHand = dice.joinToString(" ") { it.symbol },
                score = score,
            )
        round.turns.add(turn)
        return turn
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
