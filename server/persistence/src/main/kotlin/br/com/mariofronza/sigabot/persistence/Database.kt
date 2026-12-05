package br.com.mariofronza.sigabot.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.jooq.DSLContext
import org.jooq.SQLDialect
import org.jooq.impl.DSL
import org.jooq.impl.DataSourceConnectionProvider
import org.jooq.impl.DefaultConfiguration
import org.jooq.impl.ThreadLocalTransactionProvider
import javax.sql.DataSource

fun dataSource(url: String, username: String, password: String): HikariDataSource =
    HikariDataSource(HikariConfig().apply {
        jdbcUrl = url
        this.username = username
        this.password = password
    })

fun migrate(dataSource: DataSource) {
    Flyway.configure().dataSource(dataSource).load().migrate()
}

/**
 * Statements run on the connection of the transaction open on the calling thread, so repositories called
 * inside [JooqTransactionRunner.inTransaction] join it.
 */
fun dslContext(dataSource: DataSource): DSLContext =
    DSL.using(
        DefaultConfiguration()
            .set(SQLDialect.POSTGRES)
            .set(ThreadLocalTransactionProvider(DataSourceConnectionProvider(dataSource), false)),
    )
