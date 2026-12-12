package br.com.mariofronza.sigabot.infrastructure.persistence

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.sync.SyncJobPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

@Tags("IntegrationTest")
class JooqTransactionRunnerTest : FunSpec({

    val dsl = TestDatabase.dsl
    val users = UserPostgresGateway(dsl)
    val queue = SyncJobPostgresGateway(dsl)
    val transaction = JooqTransactionRunner(dsl)

    fun student(name: String) =
        User.registerStudent(Email.of("$name@tx.test"), "hash", AcademicAccount(InstitutionCode.UDESC, name, "$name-tx".toByteArray(), "password"))

    afterTest { dsl.deleteFrom(USERS).where(USERS.EMAIL.like("%@tx.test")).execute() }

    test("repositories called inside a transaction roll back with it") {
        val ana = student("ana")

        shouldThrow<IllegalStateException> {
            transaction.inTransaction {
                users.save(ana)
                queue.enqueue(ana.id, Instant.parse("2026-11-20T12:00:00Z"))
                error("sync failed")
            }
        }

        users.findById(ana.id).shouldBeNull()
    }

    test("repositories join the transaction after the coroutine hops threads") {
        val caio = student("caio")

        shouldThrow<IllegalStateException> {
            transaction.inTransaction {
                users.save(caio)
                withContext(Dispatchers.Default) { queue.enqueue(caio.id, Instant.parse("2026-11-20T12:00:00Z")) }
                error("sync failed")
            }
        }

        users.findById(caio.id).shouldBeNull()
    }

    test("a nested transaction joins the outer one") {
        val davi = student("davi")

        shouldThrow<IllegalStateException> {
            transaction.inTransaction {
                transaction.inTransaction { users.save(davi) }
                error("sync failed")
            }
        }

        users.findById(davi.id).shouldBeNull()
    }

    test("repositories called inside a transaction commit with it") {
        val bia = student("bia")

        transaction.inTransaction { users.save(bia) }

        users.findById(bia.id).shouldNotBeNull()
    }
})
