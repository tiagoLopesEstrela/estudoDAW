package poker

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import poker.match.DiceAction
import poker.match.Match
import poker.match.MatchDomain
import poker.match.MatchStatus
import poker.user.User
import kotlin.test.Test
import kotlin.test.assertNotNull

class MatchLogicDomainTests {
    @Test
    fun pokerMatch() {
        val players = mutableListOf(User(
            id = 1,
            name = "Luka",
            password = PasswordValidationInfo("luka123456dW"),
            balance = 10,
        ), User(
            id = 2,
            name = "Lamasu",
            password = PasswordValidationInfo("lamasu12345wdwd"),
            balance = 10,
        ))
        val match = Match(
            id = 1,
            lobbyId = 1,
            players = players,
            currentRound = 0,
            ante = 1,
            totalRounds = 3,
            status = MatchStatus.ONGOING
        )
        val domain = MatchDomain()

        while (!domain.isMatchFinished(match)) {
            val round = domain.startNewRound(match)
            println("Round ${round.roundNumber} started with pot ${round.pot}")
            for (player in round.players) {
                val action = DiceAction(
                    heldIndices = emptyList(),
                    rolls = 2,
                )
                val turn = domain.playTurn(round, player.id, action)
                println("${player.name} rolled: ${turn.finalHand} => ${turn.score}")
            }
            val result = domain.endRound(match, round)
            assertNotNull(result.winnerId)
            val winner = match.players.find { it.id == result.winnerId }!!
            println("${winner.name} won round ${round.roundNumber} and received pot ${result.pot}")
            println("Balances after round: " + match.players.joinToString { "${it.name}: ${it.balance}" })
        }

        assertEquals(MatchStatus.FINISHED, match.status)
        assertTrue(match.currentRound >= match.totalRounds || match.players.size <= 1)
        val finalWinner = match.players.maxBy { it.balance }
        println("Match finished after ${match.currentRound} rounds")
        println("Final balances: " + match.players.joinToString { "${it.name}: ${it.balance}" })
        println("Final Winner: ${finalWinner.name}")
    }

}