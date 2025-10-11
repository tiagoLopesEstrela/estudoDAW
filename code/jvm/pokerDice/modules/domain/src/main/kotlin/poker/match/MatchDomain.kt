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
    val rolls: Int
)
@Component
class MatchDomain {

    fun isMatchStarted(match: Match): Boolean =
        match.status == MatchStatus.ONGOING

    fun isMatchFinished(match: Match): Boolean =
        match.currentRound >= match.totalRounds || match.players.count { it.balance >= match.ante } <= 1


    fun startNewRound(match: Match): Round {
        val activePlayers = match.players.filter { it.balance >= match.ante }
        val pot = activePlayers.size * match.ante
        activePlayers.forEach { it.balance -= match.ante }

        match.status = MatchStatus.ONGOING
        val newRound = Round(
            matchId = match.id,
            roundNumber = match.currentRound + 1,
            pot = pot,
            players = activePlayers,
            turns = mutableListOf(),
            winnerId = null
        )

        match.rounds.add(newRound)
        match.currentRound += 1

        return newRound
    }

    fun isPlayerTurn(round: Round, playerId: Int): Boolean {
        val nextPlayer = round.players.getOrNull(round.turns.size)
        return nextPlayer?.id == playerId
    }

    fun getMatchState(match: Match): MatchState =
        MatchState(
            matchId = match.id,
            currentRound = match.currentRound,
            status = match.status,
            players = match.players,
            rounds = match.rounds
        )

    fun playTurn(round: Round, playerId: Int, diceAction: DiceAction): TurnResult {
        require(isPlayerTurn(round, playerId)) { "Não é a vez do jogador" }
        require(diceAction.rolls in 0..2) { "Número de rolagens inválido (máximo 2)" }

        var dice = List(5) { rollDie() }
        repeat(diceAction.rolls) {
            dice = dice.mapIndexed { idx, face ->
                if (diceAction.heldIndices.contains(idx)) face else rollDie()
            }
        }

        val hand = Hand(dice)
        val score = hand.rank().strength

        val turn = TurnResult(
            turnId = null,
            playerId = playerId,
            finalHand = dice.joinToString(" ") { it.symbol },
            score = score
        )

        round.turns.add(turn)
        return turn
    }

    fun endRound(match: Match, round: Round): RoundResult {
        val turns = round.turns
        if (turns.isEmpty()) {
            return RoundResult(roundId = round.roundNumber, winnerId = null, pot = round.pot)
        }

        val maxScore = turns.maxOf { it.score }
        var tiedPlayers = turns.filter { it.score == maxScore }.map { it.playerId }

        while (tiedPlayers.size > 1) { //desempate
            println("Tie detected between players: $tiedPlayers — rerolling to break tie")

            val rerollTurns = mutableListOf<TurnResult>()
            for (playerId in tiedPlayers) {
                val rerollDice = List(5) { rollDie() }
                val hand = Hand(rerollDice)
                val score = hand.rank().strength
                rerollTurns.add(
                    TurnResult(
                        turnId = null,
                        playerId = playerId,
                        finalHand = rerollDice.joinToString(" ") { it.symbol },
                        score = score
                    )
                )
            }

            val newMax = rerollTurns.maxOf { it.score }
            tiedPlayers = rerollTurns.filter { it.score == newMax }.map { it.playerId }

            round.turns.addAll(rerollTurns)
        }
        val winnerId = tiedPlayers.first()

        val user = match.players.find { it.id == winnerId }
        user?.balance = user.balance.plus(round.pot)
        round.winnerId = winnerId
        match.players = match.players.filter { it.balance >= match.ante }

        if (match.players.size <= 1 || match.currentRound >= match.totalRounds) {
            match.status = MatchStatus.FINISHED
        }

        return RoundResult(
            roundId = round.roundNumber,
            winnerId = winnerId,
            pot = round.pot
        )
    }

    private fun rollDie(): Face {
        val faces = Face.values()
        return faces[Random.nextInt(faces.size)]
    }
}