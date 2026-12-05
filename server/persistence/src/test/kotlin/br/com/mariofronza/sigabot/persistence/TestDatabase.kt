package br.com.mariofronza.sigabot.persistence

import io.kotest.core.extensions.TestCaseExtension
import io.kotest.core.test.TestCase
import io.kotest.engine.test.TestResult
import kotlinx.coroutines.runBlocking
import org.jooq.DSLContext
import org.testcontainers.postgresql.PostgreSQLContainer

object TestDatabase {
    private val container by lazy { PostgreSQLContainer("postgres:18-alpine").apply { start() } }

    val dataSource by lazy {
        dataSource(container.jdbcUrl, container.username, container.password).also(::migrate)
    }

    val dsl: DSLContext by lazy { dslContext(dataSource) }
}

/** Runs every test inside a transaction that is rolled back, so tests never see each other's rows. */
object RollbackEachTest : TestCaseExtension {
    private class Rollback(val result: TestResult) : RuntimeException()

    override suspend fun intercept(testCase: TestCase, execute: suspend (TestCase) -> TestResult): TestResult =
        try {
            TestDatabase.dsl.joiningTransaction { throw Rollback(runBlocking { execute(testCase) }) }
            error("unreachable")
        } catch (rollback: Rollback) {
            rollback.result
        }
}
