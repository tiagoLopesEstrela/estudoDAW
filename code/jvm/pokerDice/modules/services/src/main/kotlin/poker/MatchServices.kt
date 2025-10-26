package poker

import jakarta.inject.Named
import poker.lobby.LobbyDomain
import poker.match.DiceAction
import poker.match.Match
import poker.match.MatchDomain
import poker.match.MatchState
import poker.match.MatchStatus
import poker.round.Round
import poker.round.RoundResult
import poker.turn.TurnResult
import poker.turn.TurnState
import poker.utils.Either
import poker.utils.success
import transaction.TransactionManager

sealed class MatchError {
    data object MatchNotFound : MatchError()

    data object NotEnoughPlayers : MatchError()

    data object NotLobbyHost : MatchError()

    data object RoundNotFound : MatchError()

    data object NotYourTurn : MatchError()

    data object LobbyHostNotFound : MatchError()

    data object MatchAlreadyStarted : MatchError()
}

typealias MatchResult<T> = Either<MatchError, T>

@Named
class MatchServices(
    private val transactionManager: TransactionManager,
    private val matchDomain: MatchDomain,
    private val lobbyDomain: LobbyDomain,
) {
    fun createMatch(
        lobbyId: Int,
        requesterId: Int,
    ): MatchResult<Match> =
        transactionManager.run { tx ->
            val lobby =
                tx.lobbyRepository.getLobbyById(lobbyId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val host = lobby.host ?: return@run Either.Left(MatchError.LobbyHostNotFound)
            if (host.id != requesterId) {
                return@run Either.Left(MatchError.NotLobbyHost)
            }

            val existingMatch = tx.matchRepository.getMatchByLobbyId(lobbyId)
            if (existingMatch != null) {
                return@run Either.Left(MatchError.MatchAlreadyStarted)
            }

            val currentTime = System.currentTimeMillis()
            if (!lobbyDomain.canStartMatch(lobby, currentTime)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            val match =
                tx.matchRepository.createMatch(
                    lobbyId = lobbyId,
                    ante = lobby.ante,
                    totalRounds = lobby.rounds,
                )

            lobby.players.forEach { player ->
                tx.matchRepository.addPlayerToMatch(match.id, player.id)
            }

            val matchWithPlayers = tx.matchRepository.getMatchById(match.id)!!

            val firstRound = startRoundInternal(tx, matchWithPlayers)

            if (firstRound is Either.Left) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            success(matchWithPlayers)
        }

    private fun startRoundInternal(
        tx: transaction.Transaction,
        match: Match,
    ): MatchResult<Round> {
        val round = matchDomain.startNewRound(match)
        val savedRoundId = tx.matchRepository.createRound(round)
        val savedRound = round.copy(id = savedRoundId)
        match.rounds.removeLastOrNull()
        match.rounds.add(savedRound)
        tx.matchRepository.updateMatch(match)
        return Either.Right(savedRound)
    }

    fun playTurn(
        matchId: Int,
        playerId: Int,
        action: DiceAction,
    ): MatchResult<TurnState> =
        transactionManager.run { tx ->
            val match =
                tx.matchRepository.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val round =
                match.rounds.lastOrNull()
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val lobbyHost =
                tx.lobbyRepository.getLobbyById(match.lobbyId)?.host
                    ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            if (!matchDomain.isPlayerTurn(round, playerId)) {
                return@run Either.Left(MatchError.NotYourTurn)
            }

            val turnState = matchDomain.playTurn(round, playerId, action)

            success(turnState)
        }

    fun endPlayerTurn(
        matchId: Int,
        playerId: Int,
    ): MatchResult<TurnResult> =
        transactionManager.run { tx ->
            val match =
                tx.matchRepository.getMatchById(matchId)
                    ?: return@run Either.Left(MatchError.MatchNotFound)

            val round =
                match.rounds.lastOrNull()
                    ?: return@run Either.Left(MatchError.RoundNotFound)

            val lobbyHost =
                tx.lobbyRepository.getLobbyById(match.lobbyId)?.host
                    ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            val turnResult = matchDomain.endPlayerTurn(round, playerId)

            // CORREÇÃO: Usa 'round.id!!' para forçar a não anulação, resolvendo o erro de compilação
            val turnId = tx.matchRepository.createTurn(round.id!!, turnResult)
            val finalTurnResult = turnResult.copy(turnId = turnId)

            tx.matchRepository.saveRound(round)
            if (round.currPlayerId == null) {
                // 5. Domínio: Processa o fim da ronda (encontra vencedor, atualiza balances)
                val roundResult = matchDomain.endRound(match, round)

                // 6. Repositório: Salva o resultado da ronda (vencedor, pote)
                tx.matchRepository.saveRoundResult(roundResult)

                // 7. Repositório: Salva as alterações da partida (balances dos jogadores, status da partida)
                tx.matchRepository.updateMatch(match)

                // 8. Verifica se a PARTIDA inteira terminou
                if (match.status == MatchStatus.ONGOING) {
                    // Se não terminou, inicia a PRÓXIMA ronda automaticamente
                    startRoundInternal(tx, match)
                }
            }

            // Retorna o resultado do turno que o jogador acabou de fazer
            success(finalTurnResult)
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
