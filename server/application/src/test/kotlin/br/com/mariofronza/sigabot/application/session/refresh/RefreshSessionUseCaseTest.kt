package br.com.mariofronza.sigabot.application.session.refresh

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.session.revoke.DefaultRevokeSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.RevokeSessionCommand
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.session.SessionID
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class RefreshSessionUseCaseTest : FunSpec({

    class InMemoryTokens : SessionGateway {
        val all = mutableMapOf<SessionID, RefreshToken>()
        override suspend fun save(token: RefreshToken) { all[token.id] = token }
        override suspend fun findByHash(tokenHash: ByteArray) = all.values.firstOrNull { it.tokenHash.contentEquals(tokenHash) }
        override suspend fun revokeAllOf(userId: br.com.mariofronza.sigabot.domain.user.UserID, now: Instant) {
            all.replaceAll { _, token -> if (token.userId == userId) token.revoke(now) else token }
        }
        override suspend fun revokeFamily(familyId: UUID, now: Instant) {
            all.replaceAll { _, token -> if (token.familyId == familyId) token.revoke(now) else token }
        }
    }

    val now = Instant.parse("2026-11-20T12:00:00Z")
    val clock = Clock.fixed(now, ZoneOffset.UTC)
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
    }
    val user = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))
    val users: UserGateway = mockk()
    coEvery { users.findById(user.id) } returns user

    fun sessions(tokens: SessionGateway): Pair<SessionIssuer, RefreshSessionUseCase> {
        val issuer = SessionIssuer(tokens, { "access-for-${it.email}" }, clock)
        return issuer to DefaultRefreshSessionUseCase(tokens, users, issuer, transaction, clock)
    }

    suspend fun RefreshSessionUseCase.refresh(token: String) = execute(RefreshSessionCommand(token))

    test("issues a session with an access token and a refresh token") {
        val (issuer, _) = sessions(InMemoryTokens())

        val session = issuer.issue(user)

        session.accessToken shouldBe "access-for-ana@test.com"
        session.userId shouldBe user.id
    }

    test("rotates the refresh token and refuses the old one afterwards") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val first = open.issue(user)

        val second = refresh.refresh(first.refreshToken).success()

        second.refreshToken shouldNotBe first.refreshToken
        refresh.refresh(second.refreshToken).success().userId shouldBe user.id
    }

    test("revokes the whole session when a rotated token is reused") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val first = open.issue(user)
        val second = refresh.refresh(first.refreshToken).success()

        refresh.refresh(first.refreshToken).failure().shouldBeInstanceOf<InvalidRefreshToken>()
        refresh.refresh(second.refreshToken).failure().shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("refuses an unknown refresh token") {
        val (_, refresh) = sessions(InMemoryTokens())

        refresh.refresh("forged").failure().shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("refuses an expired refresh token") {
        val tokens = InMemoryTokens()
        val (open, _) = sessions(tokens)
        val session = open.issue(user)
        val later = DefaultRefreshSessionUseCase(tokens, users, open, transaction, Clock.fixed(now.plusSeconds(31L * 24 * 3600), ZoneOffset.UTC))

        later.refresh(session.refreshToken).failure().shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("logs out by revoking the session of a refresh token") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val session = open.issue(user)

        DefaultRevokeSessionUseCase(tokens, clock).execute(RevokeSessionCommand(session.refreshToken))

        refresh.refresh(session.refreshToken).failure().shouldBeInstanceOf<InvalidRefreshToken>()
    }
})
