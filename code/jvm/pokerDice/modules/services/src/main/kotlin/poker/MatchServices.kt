package poker

import jakarta.inject.Named
import poker.lobby.LobbyDomain
import poker.match.DiceAction
import poker.match.Match
import poker.match.MatchDomain
import poker.match.MatchState
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import poker.utils.Either
import poker.utils.success
import transaction.TransactionManager

sealed class MatchError {
    data object MatchNotFound : MatchError()

    data object NotEnoughPlayers : MatchError()

    data object AlreadyStarted : MatchError()

    data object RoundNotFound : MatchError()

    data object NotYourTurn : MatchError()

    data object LobbyHostNotFound : MatchError()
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
            val lobby =
                it.lobbyRepository.getLobbyById(lobbyId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val currentTime = System.currentTimeMillis()
            if (!lobbyDomain.canStartMatch(lobby, currentTime)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            val match =
                it.matchRepository.createMatch(
                    lobbyId = lobbyId,
                    ante = lobby.ante,
                    totalRounds = lobby.rounds,
                )

            lobby.players.forEach { player ->
                it.matchRepository.addPlayerToMatch(match.id, player.id)
            }

            val matchWithPlayers = it.matchRepository.getMatchById(match.id)!!
            success(matchWithPlayers)
        }

    fun startRound(matchId: Int): MatchResult<Round> =
        transactionManager.run {
            val match =
                it.matchRepository.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val round = matchDomain.startNewRound(match)
            val savedRoundId = it.matchRepository.createRound(round)
            val savedRound = round.copy(id = savedRoundId)
            it.matchRepository.updateMatch(match)

            Either.Right(savedRound)
        }

    fun playTurn(
        roundId: Int,
        playerId: Int,
        diceAction: DiceAction,
    ): MatchResult<TurnResult> =
        transactionManager.run { tx ->
            val round =
                tx.matchRepository.getRoundById(roundId)
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val match =
                tx.matchRepository.getMatchById(round.matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val lobbyHost =
                tx.lobbyRepository.getLobbyById(match.lobbyId)?.host
                    ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            val lobbyHostId = lobbyHost.id

            if (!matchDomain.isPlayerTurn(round, playerId, lobbyHostId)) {
                return@run Either.Left(MatchError.NotYourTurn)
            }

            val turnResult = matchDomain.playTurn(round, playerId, diceAction, lobbyHostId)
            val turnId = tx.matchRepository.createTurn(roundId, turnResult)
            val savedTurn = turnResult.copy(turnId = turnId)

            success(savedTurn)
        }

    fun endRound(
        matchId: Int,
        roundId: Int,
    ): MatchResult<RoundResult> =
        transactionManager.run { tx ->
            val match =
                tx.matchRepository.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)
            val round =
                tx.matchRepository.getRoundById(roundId)
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val result = matchDomain.endRound(match, round)
            tx.matchRepository.saveRoundResult(result)

            val originalPlayers = tx.matchRepository.getMatchById(matchId)?.players ?: emptyList()
            val playersToRemove = originalPlayers.filter { it.balance < match.ante }

            playersToRemove.forEach { player ->
                tx.matchRepository.removePlayerFromMatch(matchId, player.id)
            }

            tx.matchRepository.updateMatch(match)

            success(result)
        }

    fun getMatchState(matchId: Int): MatchResult<MatchState> =
        transactionManager.run {
            val match =
                it.matchRepository.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)
            success(matchDomain.getMatchState(match))
        }

    fun getMatchById(matchId: Int): Match? {
        if (matchId < 0) return null
        return transactionManager.run {
            it.matchRepository.getMatchById(matchId)
        }
    }
}
