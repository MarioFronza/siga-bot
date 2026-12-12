package br.com.mariofronza.sigabot.infrastructure.sync

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncJob
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.sync.SyncStatus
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
class SyncJobPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val queue = SyncJobPostgresGateway(TestDatabase.dsl)
    private val now = Instant.parse("2026-11-20T12:00:00Z")
    private val lease = Duration.ofMinutes(10)

    private suspend fun student(name: String, active: Boolean = true) = users.save(
        User.registerStudent(Email.of("$name@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, name, name.toByteArray(), "password"))
            .copy(isActive = active)
    )

    init {
        extension(RollbackEachTest)

        test("claims a due job once while its lease lasts") {
            val ana = student("ana")
            queue.enqueue(ana.id, now)

            queue.claimDue(now, 10, lease) shouldBe listOf(SyncJob(ana.id, 0))
            queue.claimDue(now.plusSeconds(60), 10, lease).shouldBeEmpty()
            queue.claimDue(now.plus(lease).plusSeconds(1), 10, lease) shouldBe listOf(SyncJob(ana.id, 0))
        }

        test("leaves out jobs that are not due and inactive students") {
            queue.enqueue(student("later").id, now.plusSeconds(3600))
            queue.enqueue(student("gone", active = false).id, now)

            queue.claimDue(now, 10, lease).shouldBeEmpty()
            queue.countDue(now) shouldBe 0
        }

        test("claims the most overdue jobs first, up to the limit") {
            val ana = student("ana")
            val bia = student("bia")
            queue.enqueue(ana.id, now.minusSeconds(60))
            queue.enqueue(bia.id, now.minusSeconds(600))

            queue.claimDue(now, 1, lease) shouldBe listOf(SyncJob(bia.id, 0))
        }

        test("reschedules a completed job and counts the attempts of a failing one") {
            val ana = student("ana")
            queue.enqueue(ana.id, now)
            queue.claimDue(now, 10, lease)
            queue.failed(ana.id, SyncFailureReason.SIGA_UNAVAILABLE, now.plusSeconds(300))

            queue.claimDue(now.plusSeconds(300), 10, lease) shouldBe listOf(SyncJob(ana.id, 1))

            queue.completed(ana.id, now, now.plusSeconds(3600), null)
            queue.claimDue(now.plusSeconds(3599), 10, lease).shouldBeEmpty()
            queue.claimDue(now.plusSeconds(3600), 10, lease) shouldBe listOf(SyncJob(ana.id, 0))
        }

        test("tells when a student was last synced, whether a sync is running and why the last one failed") {
            val ana = student("ana")
            queue.enqueue(ana.id, now)
            queue.statusOf(ana.id, now) shouldBe SyncStatus(lastSyncedAt = null, nextRunAt = now, running = false, pending = false, attempts = 0, lastErrorReason = null)

            queue.claimDue(now, 10, lease)
            queue.statusOf(ana.id, now.plusSeconds(1))?.running shouldBe true

            queue.completed(ana.id, now.plusSeconds(10), now.plusSeconds(3600), null)
            queue.failed(ana.id, SyncFailureReason.SIGA_UNAVAILABLE, now.plusSeconds(4000))

            queue.statusOf(ana.id, now.plusSeconds(20)) shouldBe SyncStatus(
                lastSyncedAt = now.plusSeconds(10),
                nextRunAt = now.plusSeconds(4000),
                running = false,
                pending = false,
                attempts = 1,
                lastErrorReason = SyncFailureReason.SIGA_UNAVAILABLE,
            )
        }

        test("runs a requested scope next and forgets it once fulfilled") {
            val ana = student("ana")
            queue.enqueue(ana.id, now.plusSeconds(3600))
            queue.request(ana.id, SyncScope.Everything, now)

            queue.claimDue(now, 10, lease) shouldBe listOf(SyncJob(ana.id, 0, SyncScope.Everything))
            queue.completed(ana.id, now, now.plusSeconds(3600), SyncScope.Everything)

            queue.claimDue(now.plusSeconds(60), 10, lease).shouldBeEmpty()
            queue.claimDue(now.plusSeconds(3600), 10, lease) shouldBe listOf(SyncJob(ana.id, 0, null))
        }

        test("keeps a request made while a sync is running") {
            val ana = student("ana")
            queue.enqueue(ana.id, now)
            queue.claimDue(now, 10, lease)
            queue.request(ana.id, SyncScope.Period(AcademicPeriod(2026, 1)), now.plusSeconds(1))

            queue.completed(ana.id, now.plusSeconds(2), now.plusSeconds(3600), null)

            queue.claimDue(now.plusSeconds(3), 10, lease) shouldBe listOf(SyncJob(ana.id, 0, SyncScope.Period(AcademicPeriod(2026, 1))))
        }

        test("tells a requested sync is pending until it completes or fails") {
            val ana = student("ana")
            val bia = student("bia")
            queue.request(ana.id, SyncScope.Everything, now)
            queue.request(bia.id, SyncScope.Everything, now)
            queue.statusOf(ana.id, now)?.pending shouldBe true

            queue.claimDue(now, 10, lease)
            queue.statusOf(ana.id, now)?.pending shouldBe true

            queue.completed(ana.id, now, now.plusSeconds(3600), SyncScope.Everything)
            queue.failed(bia.id, SyncFailureReason.SIGA_UNAVAILABLE, now.plusSeconds(300))
            queue.statusOf(ana.id, now)?.pending shouldBe false
            queue.statusOf(bia.id, now)?.pending shouldBe false
        }

        test("pauses a student whose credential was rejected until the job is enqueued again") {
            val ana = student("ana")
            queue.enqueue(ana.id, now)
            queue.claimDue(now, 10, lease)

            queue.credentialRejected(ana.id)

            queue.claimDue(now.plus(Duration.ofDays(1)), 10, lease).shouldBeEmpty()
            queue.countDue(now.plus(Duration.ofDays(1))) shouldBe 0
            queue.request(ana.id, SyncScope.Everything, now)
            queue.statusOf(ana.id, now)?.pending shouldBe false
            queue.statusOf(ana.id, now)?.lastErrorReason shouldBe SyncFailureReason.INVALID_CREDENTIAL

            queue.enqueue(ana.id, now.plusSeconds(60))

            queue.claimDue(now.plusSeconds(60), 10, lease) shouldBe listOf(SyncJob(ana.id, 0))
            queue.statusOf(ana.id, now.plusSeconds(60))?.lastErrorReason shouldBe null
        }

        test("drops a request whose sync failed and retries on the regular scope") {
            val ana = student("ana")
            queue.request(ana.id, SyncScope.Everything, now)
            queue.claimDue(now, 10, lease)

            queue.failed(ana.id, SyncFailureReason.SIGA_UNAVAILABLE, now.plusSeconds(300))

            queue.claimDue(now.plusSeconds(300), 10, lease) shouldBe listOf(SyncJob(ana.id, 1, null))
        }

        test("keeps a single job per student when enqueued again") {
            val ana = student("ana")
            queue.enqueue(ana.id, now.plusSeconds(3600))
            queue.enqueue(ana.id, now)

            queue.countDue(now) shouldBe 1
        }
    }
}
