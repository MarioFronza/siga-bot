package br.com.mariofronza.sigabot.application.user.update.credential

import arrow.core.raise.either
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.AcademicAccountValidator
import br.com.mariofronza.sigabot.domain.user.Cpf
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class DefaultUpdateCredentialUseCase(
    private val users: UserGateway,
    private val credentialCipher: CredentialCipher,
    private val syncJobs: SyncJobGateway,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : UpdateCredentialUseCase() {

    override suspend fun execute(input: UpdateCredentialCommand) = either {
        InvalidInput.validate(AcademicAccountValidator(input.cpf, input.password))
        val student = users.findById(input.userId) ?: raise(UserNotFound(input.userId))
        val institution = InstitutionCode.UDESC
        val loginDigest = credentialCipher.digest(Cpf.of(input.cpf).value)
        val ownDigest = student.accountAt(institution).loginDigest
        if (!loginDigest.contentEquals(ownDigest) && users.existsByLoginDigest(institution, loginDigest)) {
            raise(AcademicAccountAlreadyRegistered)
        }

        val account = AcademicAccount(
            institution = institution,
            loginCiphertext = credentialCipher.encrypt(input.cpf),
            loginDigest = loginDigest,
            passwordCiphertext = credentialCipher.encrypt(input.password),
        )
        val updated = student.replaceAccount(account)
        transaction.inTransaction {
            users.save(updated)
            syncJobs.enqueue(student.id, clock.instant())
            syncJobs.request(student.id, SyncScope.Everything, clock.instant())
        }
        UpdateCredentialOutput.from(updated)
    }
}
