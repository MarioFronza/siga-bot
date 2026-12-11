package br.com.mariofronza.sigabot.application.identity

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.identity.port.SecretCipher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.AcademicAccountValidator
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
        InvalidInput.validate(AcademicAccountValidator(command.cpf, command.password))
        val cpf = Cpf.of(command.cpf)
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

}
