package services
import domain.poker.LobbyDomain
import domain.poker.Match
import jakarta.inject.Named
import domain.poker.MatchDomain
import domain.poker.User
import domain.poker.UsersDomain
import transaction.Repository.MatchRepository
import transaction.TransactionManager
import utils.Either
import kotlinx.datetime.Clock
import kotlin.run

sealed class MatchError {
    data object MatchNotFound : MatchError()
    data object NotEnoughPlayers : MatchError()
    data object AlreadyStarted : MatchError()
    data object NotYourTurn : MatchError()
    data object InvalidAction : MatchError()
    data object InsufficientBalance : MatchError()
}

typealias MatchResult<T> = Either<MatchError, T>

@Named
class MatchServices(
    private val transactionManager: TransactionManager,
    private val matchDomain: MatchDomain,
    private val lobbyDomain: LobbyDomain,
    private val userDomain: UsersDomain,
    private val clock: Clock,
) {
    fun createMatch(lobbyId: Int, hostId: Int): MatchResult<Match> =
        transactionManager.run {
            val lobby = it.lobbyRepository.getLobbyById(lobbyId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            if (!lobbyDomain.canStartMatch(lobby)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }
            val match = it.matchRepository.createMatch(Match(
                id = TODO(),
                lobbyId = TODO(),
                players = TODO(),
                currentRound = TODO(),
                status = TODO(),
                rounds = TODO()
            ))
            Either.success(match)
        }

    fun startRound(matchId: Int): MatchResult<Round> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.failure(MatchError.MatchNotFound)
            if (matchDomain.isMatchStarted(match)) {
                return@run Either.failure(MatchError.AlreadyStarted)
            }
            val round = matchDomain.startNewRound(match)
            it.matchRepository.saveRound(round)
            Either.success(round)
        }

    fun playTurn(matchId: Int, playerId: Int, diceAction: DiceAction): MatchResult<TurnResult> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.failure(MatchError.MatchNotFound)
            if (!matchDomain.isPlayerTurn(match, playerId)) {
                return@run Either.failure(MatchError.NotYourTurn)
            }
            val result = matchDomain.playTurn(match, playerId, diceAction)
            it.matchRepository.saveTurn(result)
            Either.success(result)
        }

    fun endRound(matchId: Int): MatchResult<RoundResult> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.failure(MatchError.MatchNotFound)
            val result = matchDomain.endRound(match)
            it.matchRepository.saveRoundResult(result)
            Either.success(result)
        }

    fun getMatchState(matchId: Int): MatchResult<MatchState> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.failure(MatchError.MatchNotFound)
            Either.success(matchDomain.getMatchState(match))
        }
}