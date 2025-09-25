package transaction.Jdbi

import domain.poker.transaction.UserRepository
import org.jdbi.v3.core.Handle

class JbdiUserRepository(private val handle: Handle) : UserRepository {

}