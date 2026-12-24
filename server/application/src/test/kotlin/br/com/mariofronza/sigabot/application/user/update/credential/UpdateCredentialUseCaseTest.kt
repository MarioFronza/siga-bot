package br.com.mariofronza.sigabot.application.user.update.credential

import br.com.mariofronza.sigabot.application.failure
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.success
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coVerifyOrder
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class UpdateCredentialUseCaseTest : FunSpec({

    val users: UserGateway = mockk(relaxed = true)
    val cipher: CredentialCipher = mockk()
    val queue: SyncJobGateway = mockk(relaxed = true)
    val now = Instant.parse("2026-11-20T12:00:00Z")
    var insideTransaction = false
    val transaction = object : TransactionRunner {
        override suspend fun <T> inTransaction(block: suspend () -> T): T {
            insideTransaction = true
            return block().also { insideTransaction = false }
        }
    }
    val update = DefaultUpdateCredentialUseCase(users, cipher, queue, transaction, Clock.fixed(now, ZoneOffset.UTC))
    val student = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(InstitutionCode.UDESC, "old-login", byteArrayOf(1), "old-password"))

    beforeTest {
        clearMocks(users, queue, answers = false)
        coEvery { cipher.encrypt(any()) } answers { "encrypted-${firstArg<String>()}" }
        coEvery { cipher.digest("11111111111") } returns byteArrayOf(1)
        coEvery { cipher.digest("22222222222") } returns byteArrayOf(2)
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, any()) } returns true
        coEvery { users.findById(student.id) } returns student
    }

    test("replaces the SIGA password and syncs right away") {
        val saved = slot<User>()
        var queuedInsideTransaction = false
        coEvery { users.save(capture(saved)) } answers { saved.captured }
        coEvery { queue.enqueue(student.id, now) } answers { queuedInsideTransaction = insideTransaction }

        update.execute(UpdateCredentialCommand(student.id, cpf = "111.111.111-11", password = "new-password")).success()

        val account = saved.captured.academicAccounts.single()
        account.passwordCiphertext shouldBe "encrypted-new-password"
        account.loginCiphertext shouldBe "encrypted-111.111.111-11"
        queuedInsideTransaction shouldBe true
    }

    test("syncs every term with the new credential") {
        coEvery { users.save(any()) } answers { firstArg() }

        update.execute(UpdateCredentialCommand(student.id, cpf = "111.111.111-11", password = "new-password")).success()

        coVerifyOrder {
            queue.enqueue(student.id, now)
            queue.request(student.id, SyncScope.Everything, now)
        }
    }

    test("refuses a CPF another student already registered") {
        update.execute(UpdateCredentialCommand(student.id, cpf = "22222222222", password = "new-password")).failure() shouldBe AcademicAccountAlreadyRegistered

        coVerify(exactly = 0) { users.save(any()) }
    }

    test("refuses a student that is gone") {
        val gone = UserID.generate()
        coEvery { users.findById(gone) } returns null

        update.execute(UpdateCredentialCommand(gone, cpf = "11111111111", password = "new-password")).failure() shouldBe UserNotFound(gone)
    }

    test("moves the account to a CPF nobody registered") {
        coEvery { users.existsByLoginDigest(InstitutionCode.UDESC, byteArrayOf(2)) } returns false
        val saved = slot<User>()
        coEvery { users.save(capture(saved)) } answers { saved.captured }

        update.execute(UpdateCredentialCommand(student.id, cpf = "22222222222", password = "new-password")).success()

        saved.captured.academicAccounts.single().loginDigest shouldBe byteArrayOf(2)
    }
})
