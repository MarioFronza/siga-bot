package br.com.mariofronza.sigabot.usecases.academic

import br.com.mariofronza.sigabot.entity.institution.InstitutionCode
import br.com.mariofronza.sigabot.entity.user.AcademicAccount
import br.com.mariofronza.sigabot.entity.user.Email
import br.com.mariofronza.sigabot.entity.user.User
import br.com.mariofronza.sigabot.usecases.academic.port.SigaCredentialRejectedException
import br.com.mariofronza.sigabot.usecases.academic.port.SigaUnavailableException
import br.com.mariofronza.sigabot.usecases.academic.port.SyncFailureReason
import br.com.mariofronza.sigabot.usecases.academic.port.SyncJob
import br.com.mariofronza.sigabot.usecases.academic.port.SyncObserver
import br.com.mariofronza.sigabot.usecases.academic.port.SyncQueue
import br.com.mariofronza.sigabot.usecases.academic.port.SyncScope
import br.com.mariofronza.sigabot.usecases.identity.port.UserRepository
import io.kotest.assertions.throwables.shouldThrow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.coVerify
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class RunDueSyncsTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val clock = Clock.fixed(now, ZoneOffset.UTC)
    val lease = Duration.ofMinutes(10)
    val queue: SyncQueue = mockk(relaxed = true)
    val users: UserRepository = mockk()
    val syncStudentGrades: SyncStudentGrades = mockk(relaxed = true)
    val observer: SyncObserver = mockk(relaxed = true)

    fun student(name: String) =
        User.registerStudent(Email.of("$name@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, name, byteArrayOf(1), "password"))

    val ana = student("ana")
    val bia = student("bia")
    val caio = student("caio")

    fun runDueSyncs(concurrency: Int = 8) =
        RunDueSyncs(queue, users, syncStudentGrades, observer, clock, RunDueSyncs.Settings(concurrency = concurrency))

    // Workers run on Dispatchers.Default but stay children of this scope, so coroutineScope waits for every sync.
    fun CoroutineScope.workers() = CoroutineScope(coroutineContext + Dispatchers.Default)

    suspend fun RunDueSyncs.runAndWait(scope: SyncScope): Int = coroutineScope { this@runAndWait(scope, workers()) }

    beforeTest {
        clearMocks(queue, syncStudentGrades, observer, answers = false)
        listOf(ana, bia, caio).forEach { coEvery { users.findById(it.id) } returns it }
    }

    test("syncs every claimed student and schedules the next sync an interval later") {
        coEvery { queue.claimDue(now, 8, lease) } returns listOf(SyncJob(ana.id, 0), SyncJob(bia.id, 0))

        runDueSyncs().runAndWait(SyncScope.Latest) shouldBe 2

        coVerify { syncStudentGrades(ana, SyncScope.Latest) }
        coVerify { queue.completed(ana.id, now, now.plus(Duration.ofHours(1)), null) }
        coVerify { queue.completed(bia.id, now, now.plus(Duration.ofHours(1)), null) }
    }

    test("runs the scope a student asked for instead of the default one") {
        coEvery { queue.claimDue(now, 8, lease) } returns listOf(SyncJob(ana.id, 0, requested = SyncScope.Everything))

        runDueSyncs().runAndWait(SyncScope.Latest)

        coVerify { syncStudentGrades(ana, SyncScope.Everything) }
        coVerify { queue.completed(ana.id, now, now.plus(Duration.ofHours(1)), SyncScope.Everything) }
    }

    test("backs off a failing student without stopping the others") {
        coEvery { queue.claimDue(any(), any(), any()) } returns listOf(SyncJob(ana.id, 2), SyncJob(bia.id, 0))
        coEvery { syncStudentGrades(ana, any()) } throws SigaUnavailableException("SIGA did not answer")

        runDueSyncs().runAndWait(SyncScope.Latest)

        coVerify { queue.failed(ana.id, SyncFailureReason.SIGA_UNAVAILABLE, now.plus(Duration.ofMinutes(20))) }
        coVerify { queue.completed(bia.id, any(), any(), any()) }
        coVerify { observer.failed(any<SigaUnavailableException>()) }
    }

    test("pauses a student whose SIGA credential was rejected instead of retrying") {
        coEvery { queue.claimDue(any(), any(), any()) } returns listOf(SyncJob(ana.id, 0))
        coEvery { syncStudentGrades(ana, any()) } throws SigaCredentialRejectedException()

        runDueSyncs().runAndWait(SyncScope.Latest)

        coVerify { queue.credentialRejected(ana.id) }
        coVerify(exactly = 0) { queue.failed(any(), any(), any()) }
    }

    test("fills a freed slot while a slow student is still syncing") {
        val slowStarted = CompletableDeferred<Unit>()
        val releaseSlow = CompletableDeferred<Unit>()
        coEvery { syncStudentGrades(ana, any()) } coAnswers { slowStarted.complete(Unit); releaseSlow.await(); emptyList() }
        coEvery { queue.claimDue(now, 2, lease) } returns listOf(SyncJob(ana.id, 0), SyncJob(bia.id, 0))
        coEvery { queue.claimDue(now, 1, lease) } returns listOf(SyncJob(caio.id, 0))
        val run = runDueSyncs(concurrency = 2)

        coroutineScope {
            run(SyncScope.Latest, workers()) shouldBe 2
            slowStarted.await()
            coVerify(timeout = 5_000) { queue.completed(bia.id, any(), any(), any()) }

            run(SyncScope.Latest, workers()) shouldBe 1

            coVerify(timeout = 5_000) { queue.completed(caio.id, any(), any(), any()) }
            coVerify(exactly = 0) { queue.completed(ana.id, any(), any(), any()) }
            releaseSlow.complete(Unit)
        }

        coVerify { queue.completed(ana.id, any(), any(), any()) }
    }

    test("claims nothing while every slot is busy") {
        val release = CompletableDeferred<Unit>()
        coEvery { syncStudentGrades(ana, any()) } coAnswers { release.await(); emptyList() }
        coEvery { queue.claimDue(now, 1, lease) } returns listOf(SyncJob(ana.id, 0))
        val run = runDueSyncs(concurrency = 1)

        coroutineScope {
            run(SyncScope.Latest, workers())
            run(SyncScope.Latest, workers()) shouldBe 0
            release.complete(Unit)
        }

        coVerify(exactly = 1) { queue.claimDue(any(), any(), any()) }
    }

    test("gives the slots back when claiming fails") {
        coEvery { queue.claimDue(any(), any(), any()) } throws IllegalStateException("database down") andThen listOf(SyncJob(ana.id, 0))
        val run = runDueSyncs(concurrency = 2)

        shouldThrow<IllegalStateException> { run.runAndWait(SyncScope.Latest) }
        run.runAndWait(SyncScope.Latest) shouldBe 1

        coVerify { queue.claimDue(now, 2, lease) }
    }

    test("doubles the retry delay up to a ceiling") {
        with(runDueSyncs()) {
            retryDelay(1) shouldBe Duration.ofMinutes(5)
            retryDelay(4) shouldBe Duration.ofMinutes(40)
            retryDelay(30) shouldBe Duration.ofHours(6)
        }
    }
})
