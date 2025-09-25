
import domain.poker.transaction.UserRepository
import org.jdbi.v3.core.Handle
import transaction.MatchRepository
import transaction.Transaction

class JdbiTransaction(
    private val handle: Handle,
) : Transaction {
    override val usersRepository: UserRepository = JdbiUserRepository(handle)
    override val matchRepository: MatchRepository = JdbiMatchRepository(handle)

    override fun rollback() {
        handle.rollback()
    }
}