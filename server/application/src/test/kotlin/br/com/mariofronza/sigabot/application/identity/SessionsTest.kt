package br.com.mariofronza.sigabot.application.identity

import br.com.mariofronza.sigabot.application.assertRaised
import br.com.mariofronza.sigabot.application.identity.port.RefreshTokenRepository
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.succeeding
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.session.RefreshToken
import br.com.mariofronza.sigabot.domain.session.SessionID
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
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

class SessionsTest : FunSpec({

    class InMemoryTokens : RefreshTokenRepository {
        val all = mutableMapOf<SessionID, RefreshToken>()
        override suspend fun save(token: RefreshToken) { all[token.id] = token }
        override suspend fun findByHash(tokenHash: ByteArray) = all.values.firstOrNull { it.tokenHash.contentEquals(tokenHash) }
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
    val users: UserRepository = mockk()
    coEvery { users.findById(user.id) } returns user

    fun sessions(tokens: RefreshTokenRepository): Pair<OpenSession, RefreshSession> {
        val open = OpenSession(tokens, { "access-for-${it.email}" }, clock)
        return open to RefreshSession(tokens, users, open, transaction, clock)
    }

    test("opens a session with an access token and a refresh token") {
        val (open, _) = sessions(InMemoryTokens())

        val session = open(user)

        session.accessToken shouldBe "access-for-ana@test.com"
        session.userId shouldBe user.id
    }

    test("rotates the refresh token and refuses the old one afterwards") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val first = open(user)

        val second = succeeding { refresh(first.refreshToken) }

        second.refreshToken shouldNotBe first.refreshToken
        succeeding { refresh(second.refreshToken) }.userId shouldBe user.id
    }

    test("revokes the whole session when a rotated token is reused") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val first = open(user)
        val second = succeeding { refresh(first.refreshToken) }

        assertRaised { refresh(first.refreshToken) }.shouldBeInstanceOf<InvalidRefreshToken>()
        assertRaised { refresh(second.refreshToken) }.shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("refuses an unknown refresh token") {
        val (_, refresh) = sessions(InMemoryTokens())

        assertRaised { refresh("forged") }.shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("refuses an expired refresh token") {
        val tokens = InMemoryTokens()
        val (open, _) = sessions(tokens)
        val session = open(user)
        val later = RefreshSession(tokens, users, open, transaction, Clock.fixed(now.plusSeconds(31L * 24 * 3600), ZoneOffset.UTC))

        assertRaised { later(session.refreshToken) }.shouldBeInstanceOf<InvalidRefreshToken>()
    }

    test("logs out by revoking the session of a refresh token") {
        val tokens = InMemoryTokens()
        val (open, refresh) = sessions(tokens)
        val session = open(user)

        RevokeSession(tokens, clock)(session.refreshToken)

        assertRaised { refresh(session.refreshToken) }.shouldBeInstanceOf<InvalidRefreshToken>()
    }
})
