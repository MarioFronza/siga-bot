package br.com.mariofronza.sigabot.domain.passwordreset

import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Instant

class PasswordResetTest : FunSpec({

    val now = Instant.parse("2026-12-22T12:00:00Z")

    test("issues a random token valid for 30 minutes and keeps only its hash") {
        val (reset, raw) = PasswordReset.issue(UserID.generate(), now)

        reset.tokenHash shouldBe PasswordReset.hash(raw)
        PasswordReset.issue(reset.userId, now).second shouldNotBe raw
        reset.expiresAt shouldBe now.plusSeconds(30 * 60)
    }

    test("is usable once and only before it expires") {
        val (reset, _) = PasswordReset.issue(UserID.generate(), now)

        reset.isUsableAt(reset.expiresAt.minusSeconds(1)) shouldBe true
        reset.isUsableAt(reset.expiresAt) shouldBe false
        reset.use(now).isUsableAt(now) shouldBe false
    }
})
