package br.com.mariofronza.sigabot.domain.session

import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.time.Duration
import java.time.Instant

class RefreshTokenTest : FunSpec({

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val ttl = Duration.ofDays(30)

    test("issues a random token and keeps only its hash") {
        val (token, raw) = RefreshToken.issue(UserID.generate(), familyId = null, now, ttl)

        token.tokenHash shouldBe RefreshToken.hash(raw)
        RefreshToken.issue(token.userId, null, now, ttl).second shouldNotBe raw
        token.expiresAt shouldBe now.plus(ttl)
    }

    test("keeps the family when rotating") {
        val (first, _) = RefreshToken.issue(UserID.generate(), familyId = null, now, ttl)
        val (second, _) = RefreshToken.issue(first.userId, first.familyId, now, ttl)

        second.familyId shouldBe first.familyId
        second.id shouldNotBe first.id
    }

    test("is usable until it expires or is revoked") {
        val (token, _) = RefreshToken.issue(UserID.generate(), familyId = null, now, ttl)

        token.isUsableAt(now.plus(ttl).minusSeconds(1)) shouldBe true
        token.isUsableAt(now.plus(ttl)) shouldBe false
        token.revoke(now).isUsableAt(now) shouldBe false
    }
})
