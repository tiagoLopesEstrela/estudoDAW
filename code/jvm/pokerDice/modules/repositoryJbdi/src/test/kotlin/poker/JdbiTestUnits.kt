package poker

import JbdiTransaction
import org.jdbi.v3.core.Handle
import org.jdbi.v3.core.Jdbi
import org.postgresql.ds.PGSimpleDataSource
import poker.jbdi.configureWithAppRequirements
import transaction.Transaction
import transaction.TransactionManager
import kotlin.math.abs
import kotlin.random.Random

private val jdbi =
    Jdbi.create(
        PGSimpleDataSource().apply {
            setURL("jdbc:postgresql://localhost:5432/daw?user=postgres&password=tubarao&currentSchema=dbo")
        },
    ).configureWithAppRequirements()

fun newTestUserName() = "user-${abs(Random.nextLong())}"
fun newTokenValidationData() = "token-${abs(Random.nextLong())}"

fun testWithHandleAndRollback(block: (Handle) -> Unit) =
    jdbi.useTransaction<Exception> { handle ->
        block(handle)
        handle.rollback()
    }

fun testWithTransactionManagerAndRollback(block: (TransactionManager) -> Unit) =
    jdbi.useTransaction<Exception> { handle ->

        val transaction = JbdiTransaction(handle)

        // a test TransactionManager that never commits
        val transactionManager =
            object : TransactionManager {
                override fun <R> run(block: (Transaction) -> R): R {
                    return block(transaction)
                    // n.b. no commit happens
                }
            }
        block(transactionManager)

        // finally, we rollback everything
        handle.rollback()
    }
