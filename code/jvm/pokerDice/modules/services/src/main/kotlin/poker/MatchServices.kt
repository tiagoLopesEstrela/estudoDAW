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
    data object MatchAlreadyStarted : MatchError() // Para lobbies que já iniciaram
}

typealias MatchResult<T> = Either<MatchError, T>

@Named
class MatchServices(
    private val transactionManager: TransactionManager,
    private val matchDomain: MatchDomain,
    private val lobbyDomain: LobbyDomain,
) {
    // FUNÇÃO CHAMADA PELO LOBBY CONTROLLER PARA INICIAR O JOGO
    fun createMatch(lobbyId: Int, requesterId: Int): MatchResult<Match> =
        transactionManager.run { tx ->
            val lobby =
                tx.lobbyRepository.getLobbyById(lobbyId)
                    ?: return@run Either.Left(MatchError.MatchNotFound) // Lobby não existe

            // 1. Verificação de Host
            val host = lobby.host ?: return@run Either.Left(MatchError.LobbyHostNotFound)
            if (host.id != requesterId) {
                return@run Either.Left(MatchError.NotLobbyHost)
            }

            // 2. Verifica se o Match já existe
            val existingMatch = tx.matchRepository.getMatchById(lobbyId)
            if (existingMatch != null) {
                return@run Either.Left(MatchError.MatchAlreadyStarted)
            }

            // 3. Verificação de Jogadores
            val currentTime = System.currentTimeMillis()
            if (!lobbyDomain.canStartMatch(lobby, currentTime)) {
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            // 4. Criação do Match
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

            // 5. Inicia a PRIMEIRA Ronda Imediatamente
            val firstRound = startRoundInternal(tx, matchWithPlayers)

            // CORREÇÃO: Usar 'is Either.Left' em vez de '.isLeft'
            if (firstRound is Either.Left) {
                // Isto só deve acontecer se houver um erro grave na BD ou lógica
                // Neste caso, se a primeira ronda falhar, é razoável supor que os dados estão errados.
                return@run Either.Left(MatchError.NotEnoughPlayers)
            }

            success(matchWithPlayers)
        }

    // LÓGICA INTERNA PARA INICIAR UMA RONDA
    private fun startRoundInternal(tx: transaction.Transaction, match: Match): MatchResult<Round> {
        val round = matchDomain.startNewRound(match)
        val savedRoundId = tx.matchRepository.createRound(round)
        val savedRound = round.copy(id = savedRoundId)
        tx.matchRepository.updateMatch(match)
        return Either.Right(savedRound)
    }

    // ... (restante das funções de MatchServices, como playTurn, endTurn, etc., permanecem inalteradas,
    // usando MatchResult<T> ou MatchError)

    // Removidas as implementações de createMatch e startRound antigas que não eram usadas

    fun playTurn(
        matchId: Int,
        playerId: Int,
        action: DiceAction,
    ): MatchResult<TurnState> =
        transactionManager.run { tx ->
            val match = tx.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)

            val round = match.rounds.lastOrNull()
                ?: return@run Either.Left(MatchError.RoundNotFound)

            val lobbyHost = tx.lobbyRepository.getLobbyById(match.lobbyId)?.host
                ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            if (!matchDomain.isPlayerTurn(round, playerId, lobbyHost.id)) {
                return@run Either.Left(MatchError.NotYourTurn)
            }

            val turnState = matchDomain.playTurn(round, playerId, action, lobbyHost.id)

            tx.matchRepository.saveRound(round, lobbyHost.id)

            success(turnState)
        }

    fun endPlayerTurn(matchId: Int, playerId: Int): MatchResult<TurnResult> =
        transactionManager.run { tx ->
            val match = tx.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)

            val round = match.rounds.lastOrNull()
                ?: return@run Either.Left(MatchError.RoundNotFound)

            val lobbyHost = tx.lobbyRepository.getLobbyById(match.lobbyId)?.host
                ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            val turnResult = matchDomain.endPlayerTurn(round, playerId)

            tx.matchRepository.saveRound(round, lobbyHost.id)

            success(turnResult)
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