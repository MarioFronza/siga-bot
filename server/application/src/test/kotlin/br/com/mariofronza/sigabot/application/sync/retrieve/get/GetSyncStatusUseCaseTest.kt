package br.com.mariofronza.sigabot.application.sync.retrieve.get

import br.com.mariofronza.sigabot.domain.sync.SyncFailureReason
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.sync.SyncStatus
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class GetSyncStatusUseCaseTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val student = UserID.generate()
    val syncJobs: SyncJobGateway = mockk()
    val getStatus = DefaultGetSyncStatusUseCase(syncJobs, Clock.fixed(now, ZoneOffset.UTC))

    test("shows the sync status of a student") {
        coEvery { syncJobs.statusOf(student, now) } returns SyncStatus(null, now, running = false, pending = true, attempts = 1, SyncFailureReason.SIGA_UNAVAILABLE)

        getStatus.execute(GetSyncStatusCommand(student)) shouldBe
            SyncStatusOutput(null, now, running = false, pending = true, attempts = 1, SyncFailureReason.SIGA_UNAVAILABLE)
    }

    test("shows nothing when no sync is scheduled") {
        coEvery { syncJobs.statusOf(student, now) } returns null

        getStatus.execute(GetSyncStatusCommand(student)) shouldBe null
    }
})
