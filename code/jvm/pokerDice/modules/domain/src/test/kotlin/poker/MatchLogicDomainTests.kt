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
        val players =
            mutableListOf(
                User(
                    id = 1,
                    name = "Luka",
                    password = PasswordValidationInfo("luka123456dW"),
                    balance = 10,
                ),
                User(
                    id = 2,
                    name = "Lamasu",
                    password = PasswordValidationInfo("lamasu12345wdwd"),
                    balance = 10,
                ),
            )

        val match =
            Match(
                id = 1,
                lobbyId = 1,
                players = players,
                currentRound = 0,
                ante = 1,
                totalRounds = 3,
                status = MatchStatus.NOT_STARTED,
            )

        val domain = MatchDomain()
        val lobbyHostId = players.first().id

        while (!domain.isMatchFinished(match)) {
            val round = domain.startNewRound(match)
            println("\n--- Round ${round.roundNumber} ---")
            println("Pot: €${round.pot}")
            println("Players: ${round.players.joinToString { "${it.name} (€${it.balance})" }}")

            for (player in round.players) {
                val action =
                    DiceAction(
                        heldIndices = emptyList(),
                        rolls = 2,
                    )
                val turn = domain.playTurn(round, player.id, action, lobbyHostId)
                println("${player.name} rolled: ${turn.finalHand} (score: ${turn.score})")
            }

            val result = domain.endRound(match, round)
            assertNotNull(result.winnerId)
            val winner = players.find { it.id == result.winnerId }!!
            println("Winner: ${winner.name} won €${result.pot}")
            println("Balances: ${match.players.joinToString { "${it.name}: €${it.balance}" }}")
        }

        println("Status: ${match.status}")
        println("Total rounds: ${match.currentRound}")
        println("Final balances: ${match.players.joinToString { "${it.name}: €${it.balance}" }}")

        if (match.players.isNotEmpty()) {
            val finalWinner = match.players.maxBy { it.balance }
            println("Champion: ${finalWinner.name} with €${finalWinner.balance}")
        }

        assertEquals(MatchStatus.FINISHED, match.status)
        assertTrue(match.currentRound >= match.totalRounds || match.players.size <= 1)
    }
}
