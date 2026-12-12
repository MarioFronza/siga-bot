package br.com.mariofronza.sigabot.application.sync.request

import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RequestSyncUseCaseTest : FunSpec({

    test("queues the requested sync to run now") {
        val now = Instant.parse("2026-11-20T12:00:00Z")
        val student = UserID.generate()
        val syncJobs: SyncJobGateway = mockk(relaxed = true)

        DefaultRequestSyncUseCase(syncJobs, Clock.fixed(now, ZoneOffset.UTC)).execute(RequestSyncCommand(student, SyncScope.Everything))

        coVerify { syncJobs.request(student, SyncScope.Everything, now) }
    }
})
