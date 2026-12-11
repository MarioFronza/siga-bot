package br.com.mariofronza.sigabot.infrastructure.persistence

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

fun dslContext(dataSource: DataSource): DSLContext =
    DSL.using(DefaultConfiguration().set(SQLDialect.POSTGRES).set(TransactionAwareConnections(dataSource)))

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
