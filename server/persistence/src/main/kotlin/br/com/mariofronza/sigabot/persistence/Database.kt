package br.com.mariofronza.sigabot.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import org.flywaydb.core.Flyway
import org.jooq.ConnectionProvider
import org.jooq.DSLContext
import org.jooq.SQLDialect
import org.jooq.impl.DSL
import org.jooq.impl.DefaultConfiguration
import java.sql.Connection
import javax.sql.DataSource
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.CoroutineContext

fun dataSource(url: String, username: String, password: String): HikariDataSource =
    HikariDataSource(HikariConfig().apply {
        jdbcUrl = url
        this.username = username
        this.password = password
    })

fun migrate(dataSource: DataSource) {
    Flyway.configure().dataSource(dataSource).load().migrate()
}

/** Statements run on the connection of the transaction [jdbc] bound to the thread, or on a pooled one. */
fun dslContext(dataSource: DataSource): DSLContext =
    DSL.using(DefaultConfiguration().set(SQLDialect.POSTGRES).set(TransactionAwareConnections(dataSource)))

/** The connection of the transaction open in this coroutine, so every repository call inside it joins it. */
private class OpenTransaction(val connection: Connection) : AbstractCoroutineContextElement(Key) {
    companion object Key : CoroutineContext.Key<OpenTransaction>
}

private val boundConnection = ThreadLocal<Connection?>()

private class TransactionAwareConnections(private val dataSource: DataSource) : ConnectionProvider {
    override fun acquire(): Connection = boundConnection.get() ?: dataSource.connection

    override fun release(connection: Connection) {
        if (connection !== boundConnection.get()) connection.close()
    }
}

/**
 * Runs blocking jOOQ work on the IO dispatcher. Inside [inTransaction], the transaction's connection is bound to
 * the thread only while [block] runs, because a coroutine may resume on another thread after each suspension.
 */
internal suspend fun <T> jdbc(block: () -> T): T {
    val transaction = currentCoroutineContext()[OpenTransaction]
    return withContext(Dispatchers.IO) {
        if (transaction == null) {
            block()
        } else {
            boundConnection.set(transaction.connection)
            try {
                block()
            } finally {
                boundConnection.remove()
            }
        }
    }
}

/**
 * Runs [block] in a transaction, or in the one already open in this coroutine, like Spring's REQUIRED propagation.
 * The connection travels in the coroutine context, so the transaction survives thread hops.
 */
internal suspend fun <T> DSLContext.inTransaction(block: suspend () -> T): T {
    if (currentCoroutineContext()[OpenTransaction] != null) return block()
    val connections = configuration().connectionProvider()
    val connection = withContext(Dispatchers.IO) { checkNotNull(connections.acquire()).apply { autoCommit = false } }
    try {
        val result = withContext(OpenTransaction(connection)) { block() }
        withContext(Dispatchers.IO) { connection.commit() }
        return result
    } catch (e: Throwable) {
        withContext(NonCancellable + Dispatchers.IO) { connection.rollback() }
        throw e
    } finally {
        withContext(NonCancellable + Dispatchers.IO) {
            connection.autoCommit = true
            connections.release(connection)
        }
    }
}
