package br.com.mariofronza.sigabot.application.identity

import arrow.core.raise.Raise
import arrow.core.raise.context.accumulate
import arrow.core.raise.context.accumulating
import arrow.core.raise.context.withError
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.identity.port.SecretCipher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.error.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.error.InvalidInput
import br.com.mariofronza.sigabot.domain.error.UserError
import br.com.mariofronza.sigabot.domain.error.field
import br.com.mariofronza.sigabot.domain.error.notBlank
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Cpf
import br.com.mariofronza.sigabot.domain.user.User
import java.time.Clock

class UpdateSigaCredential(
    private val users: UserRepository,
    private val secretCipher: SecretCipher,
    private val syncQueue: SyncQueue,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) {

    data class Command(val cpf: String, val password: String)

    context(_: Raise<InvalidInput>, failure: Raise<UserError>)
    suspend operator fun invoke(student: User, command: Command) {
        val cpf = command.validated()
        val institution = InstitutionCode.UDESC
        val loginDigest = secretCipher.digest(cpf.value)
        val ownDigest = context(failure) { student.accountAt(institution) }.loginDigest
        if (!loginDigest.contentEquals(ownDigest) && users.existsByLoginDigest(institution, loginDigest)) {
            failure.raise(AcademicAccountAlreadyRegistered)
        }

        val account = AcademicAccount(
            institution = institution,
            loginCiphertext = secretCipher.encrypt(command.cpf),
            loginDigest = loginDigest,
            passwordCiphertext = secretCipher.encrypt(command.password),
        )
        transaction.inTransaction {
            users.save(student.replaceAccount(account))
            syncQueue.enqueue(student.id, clock.instant())
        }
    }

    context(_: Raise<InvalidInput>)
    private fun Command.validated(): Cpf = withError(::InvalidInput) {
        accumulate {
            val cpf by accumulating { field("cpf") { Cpf.parse(cpf) } }
            accumulating { field("password") { notBlank(password) } }
            cpf
        }
    }
}
