package poker.match

import poker.match.MatchState
import org.springframework.stereotype.Component
import poker.Face
import poker.poker.Hand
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
        match.status == MatchStatus.WAITING

    fun startNewRound(match: Match): Round =
        Round(
            matchId = match.id,
            roundNumber = match.currentRound + 1,
            pot = match.players.size
        )

    fun isPlayerTurn(match: Match, playerId: Int): Boolean =
        match.players.any { it.user.id == playerId }

    fun getMatchState(match: Match): MatchState =
        MatchState(
            matchId = match.id,
            currentRound = match.currentRound,
            status = match.status,
            players = match.players,
            rounds = match.rounds
        )

    fun playTurn(match: Match, playerId: Int, diceAction: DiceAction): TurnResult {
        var dice = List(5) { rollDie() }
        repeat(diceAction.rolls) {
            dice = dice.mapIndexed { idx, face ->
                if (diceAction.heldIndices.contains(idx)) face else rollDie()
            }
        }
        val hand = Hand(dice)
        val score = hand.rank().strength
        return TurnResult(
            turnId = Random.nextInt(1000),
            playerId = playerId,
            finalHand = dice.joinToString(" ") { it.symbol },
            score = score
        )
    }

    fun endRound(match: Match): RoundResult {
        val turns = match.rounds.lastOrNull()?.let { round ->
            // Aqui deveria buscar os TurnResult reais do round
            match.players.map { player ->
                val dice = List(5) { rollDie() }
                val hand = Hand(dice)
                TurnResult(
                    turnId = Random.nextInt(1000),
                    playerId = player.user.id,
                    finalHand = dice.joinToString(" ") { it.symbol },
                    score = hand.rank().strength
                )
            }
        } ?: emptyList()

        val winner = turns.maxByOrNull { it.score }
        return RoundResult(
            roundId = match.currentRound,
            winnerId = winner?.playerId ?: -1,
            pot = match.players.size // ante total
        )
    }

    private fun rollDie(): Face {
        val faces = Face.values()
        return faces[Random.nextInt(faces.size)]
    }
}