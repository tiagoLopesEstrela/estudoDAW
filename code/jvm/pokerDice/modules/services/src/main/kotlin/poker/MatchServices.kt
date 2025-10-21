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

    fun startRound(matchId: Int, requesterId: Int): MatchResult<Round> =
        transactionManager.run { tx ->
            // 1. Obter a partida da base de dados
            val match = tx.matchRepository.getMatchById(matchId)
                ?: return@run Either.Left(MatchError.MatchNotFound)

            // 2. Obter o lobby associado para encontrar o anfitrião
            val lobby = tx.lobbyRepository.getLobbyById(match.lobbyId)
                ?: return@run Either.Left(MatchError.MatchNotFound) // Erro: O lobby correspondente não foi encontrado

            // 3. Verificação de segurança para evitar NullPointerException
            // Primeiro, garante que o objeto 'host' dentro do lobby não é nulo.
            val host = lobby.host ?: return@run Either.Left(MatchError.LobbyHostNotFound)

            // 4. Verificação de permissão
            // Só depois de sabermos que o anfitrião existe é que comparamos o seu ID.
            if (host.id != requesterId) {
                return@run Either.Left(MatchError.NotLobbyHost) // Erro: O requerente não é o anfitrião
            }

            // 5. Se todas as validações passarem, continua com a lógica do jogo
            val round = matchDomain.startNewRound(match)
            val savedRoundId = tx.matchRepository.createRound(round)
            val savedRound = round.copy(id = savedRoundId) // Assume que a tua classe Round tem um 'id'

            // É importante também atualizar o estado da partida, se a lógica de startNewRound o alterar
            tx.matchRepository.updateMatch(match)

            // Retorna a ronda criada com sucesso
            Either.Right(savedRound)
        }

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

            // ALTERAÇÃO: Usar saveRound para persistir o estado atualizado da ronda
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

            // ALTERAÇÃO: Usar saveRound para persistir a ronda (com o turnResult adicionado e currentTurnState a null)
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
