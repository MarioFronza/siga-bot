package br.com.mariofronza.sigabot.application.session.revoke

import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class RevokeSessionUseCaseTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val sessions: SessionGateway = mockk(relaxed = true)
    val revoke = DefaultRevokeSessionUseCase(sessions, Clock.fixed(now, ZoneOffset.UTC))

    beforeTest { clearMocks(sessions, answers = false) }

    test("revokes the family of a known refresh token") {
        val (token, raw) = RefreshToken.issue(UserID.generate(), familyId = null, now, Duration.ofDays(30))
        coEvery { sessions.findByHash(any()) } returns token

        revoke.execute(RevokeSessionCommand(raw))

        coVerify { sessions.revokeFamily(token.familyId, now) }
    }

    test("ignores an unknown refresh token") {
        coEvery { sessions.findByHash(any()) } returns null

        revoke.execute(RevokeSessionCommand("forged"))

        coVerify(exactly = 0) { sessions.revokeFamily(any(), any()) }
    }
})
