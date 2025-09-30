
import transaction.repository.MatchRepository
import transaction.repository.UserRepository
import org.jdbi.v3.core.Handle
import transaction.Jbdi.JbdiLobbyRepository
import transaction.Jbdi.JbdiUserRepository
import transaction.Jbdi.JdbiMatchRepository
import transaction.repository.LobbyRepository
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