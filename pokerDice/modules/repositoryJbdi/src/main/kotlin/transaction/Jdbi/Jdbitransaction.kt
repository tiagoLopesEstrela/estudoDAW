
import transaction.Repository.MatchRepository
import transaction.Repository.UserRepository
import org.jdbi.v3.core.Handle
import transaction.Jdbi.JbdiLobbyRepository
import transaction.Jdbi.JbdiUserRepository
import transaction.Jdbi.JdbiMatchRepository
import transaction.Repository.LobbyRepository
import transaction.Transaction

class JdbiTransaction(
    private val handle: Handle,
) : Transaction {
    override val usersRepository: UserRepository = JbdiUserRepository(handle)
    override val matchRepository: MatchRepository = JdbiMatchRepository(handle)
    override val lobbyRepository: LobbyRepository = JbdiLobbyRepository(handle)

    override fun rollback() {
        handle.rollback()
    }
}