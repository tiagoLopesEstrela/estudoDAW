package transaction

import transaction.repository.LobbyRepository
import transaction.repository.UserRepository
import transaction.repository.MatchRepository

interface Transaction {
    val usersRepository: UserRepository

    val matchRepository: MatchRepository

    val lobbyRepository: LobbyRepository

    fun rollback()
}