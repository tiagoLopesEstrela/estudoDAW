package poker

import org.springframework.stereotype.Component
import poker.match.DiceAction
import poker.match.Match
import poker.match.MatchDomain
import poker.match.MatchState
import poker.match.MatchStatus
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import poker.turn.TurnState
import poker.user.AuthenticatedUser
import poker.utils.Either
import transaction.TransactionManager
import java.util.concurrent.ConcurrentHashMap

sealed class MatchError {
    object MatchNotFound : MatchError()

    object NotLobbyHost : MatchError()

    object NotEnoughPlayers : MatchError()

    object MatchAlreadyStarted : MatchError()

    object RoundNotFound : MatchError()

    object NotYourTurn : MatchError()

    object LobbyNotFound : MatchError()
}

@Component
class MatchServices(
    private val transactionManager: TransactionManager,
    private val matchDomain: MatchDomain,
) {
    private val activeTurns = ConcurrentHashMap<Pair<Int, Int>, TurnState>()

    fun startMatch(
        user: AuthenticatedUser,
        lobbyId: Int,
    ): Either<MatchError, Match> {
        return transactionManager.run {
            val lobbyRepo = it.lobbyRepository
            val matchRepo = it.matchRepository

            val lobby =
                lobbyRepo.getLobbyById(lobbyId)
                    ?: return@run Either.Left(MatchError.LobbyNotFound)

            if (lobby.host.id != user.user.id) {
                return@run Either.Left(MatchError.NotLobbyHost)
            }

            if (lobby.players.size < 2) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            val existingMatch = matchRepo.getMatchByLobbyId(lobbyId)
            if (existingMatch != null && existingMatch.status != MatchStatus.NOT_STARTED) {
                return@run Either.Left(MatchError.MatchAlreadyStarted)
            }

            val createdMatch = matchRepo.createMatch(lobby.id.id, lobby.ante, lobby.rounds)

            lobby.players.forEach { player ->
                matchRepo.addPlayerToMatch(createdMatch.matchId, player.id)
            }

            val finalMatch =
                matchRepo.getMatchById(createdMatch.matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            lobbyRepo.updateLobbyState(lobby.id.id, "CLOSED")
            Either.Right(finalMatch)
        }
    }

    fun startNewRound(
        user: AuthenticatedUser,
        matchId: Int,
    ): Either<MatchError, Round> {
        return transactionManager.run {
            val matchRepo = it.matchRepository
            val lobbyRepo = it.lobbyRepository

            val match =
                matchRepo.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val lobby =
                lobbyRepo.getLobbyById(match.lobbyId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            if (lobby.host.id != user.user.id) {
                return@run Either.Left(MatchError.NotLobbyHost)
            }

            val newRound = matchDomain.startNewRound(match)
            matchRepo.createRound(newRound)
            matchRepo.updateMatch(match)

            Either.Right(newRound)
        }
    }

    fun playTurn(
        user: AuthenticatedUser,
        matchId: Int,
        roundNumber: Int,
        heldIndices: List<Int>?,
    ): Either<MatchError, TurnState> {
        return transactionManager.run {
            val matchRepo = it.matchRepository
            val match =
                matchRepo.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val round =
                match.rounds.find { r -> r.roundNumber == roundNumber }
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val action = DiceAction(heldIndices ?: emptyList())
            val turnKey = Pair(matchId, roundNumber)
            val currentTurnState = activeTurns[turnKey]

            try {
                val newTurnState = matchDomain.playTurn(round, user.user.id, action, currentTurnState)
                activeTurns[turnKey] = newTurnState
                Either.Right(newTurnState)
            } catch (e: IllegalArgumentException) {
                Either.Left(MatchError.NotYourTurn)
            }
        }
    }

    fun endTurn(
        user: AuthenticatedUser,
        matchId: Int,
        roundNumber: Int,
    ): Either<MatchError, TurnResult> {
        return transactionManager.run {
            val matchRepo = it.matchRepository
            val match =
                matchRepo.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val round =
                match.rounds.find { r -> r.roundNumber == roundNumber }
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val turnKey = Pair(matchId, roundNumber)
            val turnState = activeTurns[turnKey]
            if (turnState == null || turnState.playerId != user.user.id) {
                return@run Either.Left(MatchError.NotYourTurn)
            }

            val turnResult = matchDomain.endPlayerTurn(round, user.user.id, turnState)
            activeTurns.remove(turnKey)

            matchRepo.saveRound(round)
            val createdTurnId = matchRepo.createTurn(matchId, roundNumber, turnResult)

            Either.Right(turnResult.copy(turnId = createdTurnId))
        }
    }

    fun endRound(
        user: AuthenticatedUser,
        matchId: Int,
        roundNumber: Int,
    ): Either<MatchError, RoundResult> {
        return transactionManager.run {
            val matchRepo = it.matchRepository
            val lobbyRepo = it.lobbyRepository

            val match = matchRepo.getMatchById(matchId) ?: return@run Either.Left(MatchError.MatchNotFound)

            val lobby = lobbyRepo.getLobbyById(match.lobbyId) ?: return@run Either.Left(MatchError.MatchNotFound)

            val hostId = lobby.host.id
            if (user.user.id != hostId) return@run Either.Left(MatchError.NotLobbyHost)

            val round = match.rounds.find { it.roundNumber == roundNumber } ?: return@run Either.Left(MatchError.RoundNotFound)

            val result = matchDomain.endRound(match, round)
            matchRepo.saveRoundResult(matchId, result)
            matchRepo.updateMatch(match)

            Either.Right(result)
        }
    }

    fun getMatchState(matchId: Int): Either<MatchError, MatchState> {
        return transactionManager.run {
            val matchRepo = it.matchRepository
            val match = matchRepo.getMatchById(matchId)
            if (match == null) {
                Either.Left(MatchError.MatchNotFound)
            } else {
                Either.Right(matchDomain.getMatchState(match))
            }
        }
    }
}
