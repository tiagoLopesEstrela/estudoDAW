package poker
import poker.lobby.LobbyDomain
import poker.match.DiceAction
import poker.match.Match
import jakarta.inject.Named
import poker.match.MatchDomain
import poker.match.MatchState
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import transaction.TransactionManager
import poker.utils.Either
import poker.utils.success
import kotlin.math.round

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
            val currentTime = System.currentTimeMillis()
            if (!lobbyDomain.canStartMatch(lobby, currentTime)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }
            val match = it.matchRepository.createMatch(lobbyId, lobby.ante, lobby.rounds)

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

    fun playTurn(roundId: Int, playerId: Int, diceAction: DiceAction): MatchResult<TurnResult> =
        transactionManager.run {
            val round = it.matchRepository.getRoundById(roundId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            if (!matchDomain.isPlayerTurn(round, playerId)) {
                return@run Either.Left(MatchError.NotYourTurn)
            }
            val result = matchDomain.playTurn(round, playerId, diceAction)
            it.matchRepository.saveTurn(result)
            success(result)
        }

    fun endRound(matchId: Int,roundId: Int): MatchResult<RoundResult> =
        transactionManager.run {
            val match = it.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            val round = it.matchRepository.getRoundById(roundId)
                ?: return@run Either.Left(MatchError.MatchNotFound)
            val result = matchDomain.endRound(match,round)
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