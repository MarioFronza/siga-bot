package br.com.mariofronza.sigabot.infrastructure.notification

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.OutboxMessage
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import java.time.Duration
import java.time.Instant

@Tags("IntegrationTest")
class PushOutboxPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val outbox = PushOutboxPostgresGateway(TestDatabase.dsl)
    private val now = Instant.parse("2026-11-20T12:00:00Z")
    private val lease = Duration.ofMinutes(10)

    private suspend fun student(name: String, active: Boolean = true) = users.save(
        User.registerStudent(Email.of("$name@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, name, name.toByteArray(), "password"))
            .copy(isActive = active)
    )

    init {
        extension(RollbackEachTest)

        test("hands out pending pushes in order, once while their lease lasts") {
            val ana = student("ana")
            val now = Instant.now()
            outbox.add(ana.id, "primeira")
            outbox.add(ana.id, "segunda")

            outbox.claimPending(now, 10, lease, maxAttempts = 3).map(OutboxMessage::message) shouldBe listOf("primeira", "segunda")
            outbox.claimPending(now.plusSeconds(60), 10, lease, maxAttempts = 3).shouldBeEmpty()
            outbox.claimPending(now.plus(lease).plusSeconds(1), 10, lease, maxAttempts = 3).map(OutboxMessage::message) shouldBe listOf("primeira", "segunda")
        }

        test("retries a failed push only when it is due, and gives up after the last attempt") {
            val ana = student("ana")
            val now = Instant.now()
            outbox.add(ana.id, "oi")
            val push = outbox.claimPending(now, 10, lease, maxAttempts = 2).single()

            outbox.failed(push.id, retryAt = now.plusSeconds(30))
            outbox.claimPending(now.plusSeconds(29), 10, lease, maxAttempts = 2).shouldBeEmpty()
            outbox.claimPending(now.plusSeconds(30), 10, lease, maxAttempts = 2).single().attempts shouldBe 1

            outbox.failed(push.id, retryAt = now.plusSeconds(60))
            outbox.claimPending(now.plusSeconds(3600), 10, lease, maxAttempts = 2).shouldBeEmpty()
            outbox.countPending(maxAttempts = 2) shouldBe 0
        }

        test("stops handing out a delivered push") {
            val ana = student("ana")
            val now = Instant.now()
            outbox.add(ana.id, "oi")
            outbox.delivered(outbox.claimPending(now, 10, lease, maxAttempts = 3).single().id)

            outbox.claimPending(now.plus(lease).plusSeconds(1), 10, lease, maxAttempts = 3).shouldBeEmpty()
        }
    }
}
