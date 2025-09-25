package transaction

import domain.poker.transaction.UserRepository

interface Transaction {
    val usersRepository: UserRepository

    val matchRepository: MatchRepository

    fun rollback()
}