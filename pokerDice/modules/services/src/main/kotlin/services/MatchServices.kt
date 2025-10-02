package services
import domain.poker.lobby.LobbyDomain
import domain.poker.match.DiceAction
import domain.poker.match.Match
import jakarta.inject.Named
import domain.poker.match.MatchDomain
import domain.poker.match.MatchState
import domain.poker.round.Round
import domain.poker.round.RoundResult
import domain.poker.turn.TurnResult
import transaction.TransactionManager
import utils.Either
import utils.success

sealed class MatchError {
    data object MatchNotFound : MatchError()
    data object NotEnoughPlayers : MatchError()
    data object AlreadyStarted : MatchError()
    data object NotYourTurn : MatchError()
}

typealias MatchResult<T> = Either<MatchError, T>

@Named
class MatchServices(
    private val transactionManager: TransactionManager,
    private val matchDomain: MatchDomain,
    private val lobbyDomain: LobbyDomain,
) {
    fun createMatch(lobbyId: Int): MatchResult<Match> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            if (!lobbyDomain.canStartMatch(lobby)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }
            val match = it.matchRepository.createMatch(lobbyId)
            success(match)
        }

    fun startRound(matchId: Int): MatchResult<Round> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            if (matchDomain.isMatchStarted(match)) {
                return@run Either.Left(MatchError.AlreadyStarted)
            }
            val round = matchDomain.startNewRound(match)
            it.matchRepository.saveRound(round)
            success(round)
        }

    fun playTurn(matchId: Int, playerId: Int, diceAction: DiceAction): MatchResult<TurnResult> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            if (!matchDomain.isPlayerTurn(match, playerId)) {
                return@run Either.Left(MatchError.NotYourTurn)
            }
            val result = matchDomain.playTurn(match, playerId, diceAction)
            it.matchRepository.saveTurn(result)
            success(result)
        }

    fun endRound(matchId: Int): MatchResult<RoundResult> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            val result = matchDomain.endRound(match)
            it.matchRepository.saveRoundResult(result)
            success(result)
        }

    fun getMatchState(matchId: Int): MatchResult<MatchState> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            success(matchDomain.getMatchState(match))
        }

    fun getMatchById(matchId: Int): Match? {
        if (matchId < 0) return null
        return transactionManager.run {
            val matchRepository = it.matchRepository
            matchRepository.getMatchById(matchId)
        }
    }
}