package br.com.mariofronza.sigabot.persistence

import br.com.mariofronza.sigabot.usecases.shared.TransactionRunner
import org.jooq.DSLContext

class JooqTransactionRunner(private val dsl: DSLContext) : TransactionRunner {

    override fun <T> inTransaction(block: () -> T): T = dsl.joiningTransaction(block)
}

private val transactionOpen = ThreadLocal.withInitial { false }

/**
 * Runs [block] in a transaction, or in the one already open on this thread, like Spring's REQUIRED
 * propagation. jOOQ's own nested transactions open savepoints and do not join reliably.
 */
internal fun <T> DSLContext.joiningTransaction(block: () -> T): T =
    if (transactionOpen.get()) block()
    else transactionResult { _ ->
        transactionOpen.set(true)
        try {
            block()
        } finally {
            transactionOpen.set(false)
        }
    }
