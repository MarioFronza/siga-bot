package br.com.mariofronza.sigabot.infrastructure.persistence

import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import org.jooq.DSLContext

class JooqTransactionRunner(private val dsl: DSLContext) : TransactionRunner {

    override suspend fun <T> inTransaction(block: suspend () -> T): T = dsl.inTransaction(block)
}
