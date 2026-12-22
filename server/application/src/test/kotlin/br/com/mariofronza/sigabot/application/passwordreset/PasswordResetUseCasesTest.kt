package br.com.mariofronza.sigabot.application.passwordreset

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.passwordreset.request.DefaultRequestPasswordResetUseCase
import br.com.mariofronza.sigabot.application.passwordreset.request.RequestPasswordResetCommand
import br.com.mariofronza.sigabot.application.passwordreset.reset.DefaultResetPasswordUseCase
import br.com.mariofronza.sigabot.application.passwordreset.reset.ResetPasswordCommand
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.ResetLinkExpired
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordReset
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetID
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.domain.session.SessionGateway
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class PasswordResetUseCasesTest : FunSpec({

    class InMemoryResets : PasswordResetGateway {
        val all = mutableMapOf<PasswordResetID, PasswordReset>()
        override suspend fun save(reset: PasswordReset) { all[reset.id] = reset }
        override suspend fun findByHash(tokenHash: ByteArray) = all.values.firstOrNull { it.tokenHash.contentEquals(tokenHash) }
    }

    class Outbox : PasswordResetMailer {
        val sent = mutableListOf<Pair<Email, String>>()
        override suspend fun send(to: Email, token: String) { sent += to to token }
    }

    val now = Instant.parse("2026-12-22T12:00:00Z")
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
    }
    val hasher = object : PasswordHasher {
        override suspend fun hash(rawPassword: String) = "hash-of-$rawPassword"
        override suspend fun matches(rawPassword: String, hash: String) = hash == "hash-of-$rawPassword"
    }
    val user = User.registerStudent(Email.of("ana@test.com"), "hash-of-old", AcademicAccount(InstitutionCode.UDESC, "l", byteArrayOf(1), "p"))

    fun users(): UserGateway = mockk {
        coEvery { findByEmail(user.email) } returns user
        coEvery { findByEmail(neq(user.email)) } returns null
        coEvery { findById(user.id) } returns user
        coEvery { save(any()) } answers { firstArg() }
    }

    fun sessions(): SessionGateway = mockk { coEvery { revokeAllOf(any(), any()) } just runs }

    suspend fun requested(resets: InMemoryResets, outbox: Outbox, users: UserGateway = users(), email: String = "ana@test.com") =
        DefaultRequestPasswordResetUseCase(users, resets, outbox, Clock.fixed(now, ZoneOffset.UTC))
            .execute(RequestPasswordResetCommand(email))

    fun reset(resets: InMemoryResets, users: UserGateway, sessions: SessionGateway, at: Instant = now) =
        DefaultResetPasswordUseCase(resets, users, sessions, hasher, transaction, Clock.fixed(at, ZoneOffset.UTC))

    test("emails a reset token to a registered address") {
        val resets = InMemoryResets()
        val outbox = Outbox()

        requested(resets, outbox, email = " ana@test.com ")

        outbox.sent shouldHaveSize 1
        outbox.sent.single().first shouldBe user.email
        resets.findByHash(PasswordReset.hash(outbox.sent.single().second))?.userId shouldBe user.id
    }

    test("sends nothing for an unknown or malformed address") {
        val resets = InMemoryResets()
        val outbox = Outbox()

        requested(resets, outbox, email = "bia@test.com")
        requested(resets, outbox, email = "not an email")

        outbox.sent.shouldBeEmpty()
        resets.all.values.shouldBeEmpty()
    }

    test("sets the new password, spends the token and revokes every session") {
        val resets = InMemoryResets()
        val outbox = Outbox()
        val users = users()
        val sessions = sessions()
        requested(resets, outbox, users)
        val saved = slot<User>()
        coEvery { users.save(capture(saved)) } answers { firstArg() }

        reset(resets, users, sessions).execute(ResetPasswordCommand(outbox.sent.single().second, "new-password")).success()

        saved.captured.passwordHash shouldBe "hash-of-new-password"
        coVerify { sessions.revokeAllOf(user.id, now) }
        reset(resets, users, sessions).execute(ResetPasswordCommand(outbox.sent.single().second, "another-one")).failure() shouldBe ResetLinkExpired
    }

    test("refuses an expired or unknown token") {
        val resets = InMemoryResets()
        val outbox = Outbox()
        val users = users()
        requested(resets, outbox, users)
        val token = outbox.sent.single().second

        reset(resets, users, sessions(), at = now.plusSeconds(30 * 60)).execute(ResetPasswordCommand(token, "new-password")).failure() shouldBe ResetLinkExpired
        reset(resets, users, sessions()).execute(ResetPasswordCommand("unknown", "new-password")).failure() shouldBe ResetLinkExpired
    }

    test("refuses a password under 8 characters before reading the token") {
        val error = reset(InMemoryResets(), users(), sessions()).execute(ResetPasswordCommand("unknown", "short")).failure()

        error.shouldBeInstanceOf<InvalidInput>().notification.errors.single().field shouldBe "password"
    }
})
