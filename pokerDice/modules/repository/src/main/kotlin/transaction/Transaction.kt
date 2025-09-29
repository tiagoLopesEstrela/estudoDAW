package transaction

import domain.poker.Lobby.Lobby
import transaction.Repository.LobbyRepository
import transaction.Repository.UserRepository
import transaction.Repository.MatchRepository

interface Transaction {
    val usersRepository: UserRepository

    val matchRepository: MatchRepository

    val lobbyRepository: LobbyRepository

    fun rollback()
}