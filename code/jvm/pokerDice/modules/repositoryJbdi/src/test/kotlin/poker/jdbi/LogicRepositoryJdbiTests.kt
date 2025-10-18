package poker.jdbi

import poker.PasswordValidationInfo
import poker.jbdi.JbdiLobbyRepository
import poker.jbdi.JbdiUserRepository
import poker.jbdi.JdbiMatchRepository
import poker.match.MatchStatus
import poker.round.Round
import poker.round.RoundResult
import poker.testWithHandleAndRollback
import poker.turn.TurnResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.math.abs
import kotlin.random.Random

class LogicRepositoryJdbiTests {

    private fun newTestUserName() = "user-${abs(Random.nextLong())}"

    private fun newTokenValidationData() = "token-${abs(Random.nextLong())}"
    @Test
    fun `can create match, add players, rounds, turns and update status`() =
        testWithHandleAndRollback { handle ->

            val userRepo = JbdiUserRepository(handle)
            val matchRepo = JdbiMatchRepository(handle)
            val lobbyRepo = JbdiLobbyRepository(handle)

            val hostId = userRepo.createUser(newTestUserName(), PasswordValidationInfo(newTokenValidationData()), 100)
            val playerId = userRepo.createUser(newTestUserName(), PasswordValidationInfo(newTokenValidationData()), 100)

            val lobby = lobbyRepo.createLobby(
                name = "lobbyTeste",
                isPublic = true,
                hostId = hostId,
                rounds = 2,
                expectedPlayers = 2,
                ante = 1,
                timeout = 60000L
            )

            val match = matchRepo.createMatch(lobby.id.id, ante = 5, totalRounds = 2)
            matchRepo.addPlayerToMatch(match.id, hostId)
            matchRepo.addPlayerToMatch(match.id, playerId)

            val loadedMatch = matchRepo.getMatchById(match.id)
            assertNotNull(loadedMatch)
            assertEquals(2, loadedMatch.players.size)

            val round1 = Round(matchId = match.id, roundNumber = 1, pot = 0, players = loadedMatch.players)
            val round2 = Round(matchId = match.id, roundNumber = 2, pot = 0, players = loadedMatch.players)
            val round1Id = matchRepo.createRound(round1)
            matchRepo.createRound(round2)

            val rounds = matchRepo.getRoundsByMatch(match.id)
            assertEquals(2, rounds.size)

            val turn1 = TurnResult(turnId = null, playerId = hostId, finalHand = "FULL_HOUSE", score = 100)
            val turn2 = TurnResult(turnId = null, playerId = playerId, finalHand = "STRAIGHT", score = 80)
            matchRepo.createTurn(round1Id, turn1)
            matchRepo.createTurn(round1Id, turn2)

            val turns = matchRepo.getTurnsByRound(round1Id)
            assertEquals(2, turns.size)

            matchRepo.setRoundWinner(round1Id, hostId)
            val roundResult = RoundResult(roundId = round1Id, winnerId = hostId, pot = 10)
            matchRepo.saveRoundResult(roundResult)

            val updatedRound = matchRepo.getRoundById(round1Id)
            assertEquals(hostId, updatedRound?.winnerId)
            assertEquals(10, updatedRound?.pot)

            matchRepo.updateStatus(match.id, MatchStatus.FINISHED.name)
            val finishedMatch = matchRepo.getMatchById(match.id)
            assertEquals(MatchStatus.FINISHED, finishedMatch?.status)
        }
}