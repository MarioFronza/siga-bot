package br.com.mariofronza.sigabot.application.identity

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.application.academic.port.SyncQueue
import br.com.mariofronza.sigabot.application.identity.port.InstitutionRepository
import br.com.mariofronza.sigabot.application.identity.port.PasswordHasher
import br.com.mariofronza.sigabot.application.identity.port.SecretCipher
import br.com.mariofronza.sigabot.application.identity.port.UserRepository
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.AcademicAccountValidator
import br.com.mariofronza.sigabot.domain.user.Cpf
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserValidator
import java.time.Clock

class RegisterStudent(
    private val users: UserRepository,
    private val institutions: InstitutionRepository,
    private val passwordHasher: PasswordHasher,
    private val secretCipher: SecretCipher,
    private val syncQueue: SyncQueue,
    private val transaction: TransactionRunner,
    private val clock: Clock,
    private val adminEmails: Set<Email> = emptySet(),
) {

    data class Command(val email: String, val password: String, val cpf: String, val sigaPassword: String)

    context(_: Raise<InvalidInput>, conflict: Raise<UserError>)
    suspend operator fun invoke(command: Command): User {
        InvalidInput.validate(
            UserValidator(command.email, command.password),
            AcademicAccountValidator(command.cpf, command.sigaPassword, passwordField = "sigaPassword"),
        )
        val email = Email.of(command.email)
        val cpf = Cpf.of(command.cpf)
        val loginDigest = secretCipher.digest(cpf.value)
        val institution = InstitutionCode.UDESC

        if (users.findByEmail(email) != null) conflict.raise(EmailAlreadyRegistered)
        checkNotNull(institutions.findByCode(institution)) { "Institution $institution is not seeded" }
        if (users.existsByLoginDigest(institution, loginDigest)) conflict.raise(AcademicAccountAlreadyRegistered)

        val account = AcademicAccount(
            institution = institution,
            loginCiphertext = secretCipher.encrypt(command.cpf),
            loginDigest = loginDigest,
            passwordCiphertext = secretCipher.encrypt(command.sigaPassword),
        )
        val student = User.registerStudent(email, passwordHasher.hash(command.password), account)
            .let { if (email in adminEmails) it.grant(Role.ADMIN) else it }
        return transaction.inTransaction {
            context(conflict) { users.register(student) }.also { syncQueue.enqueue(it.id, clock.instant()) }
        }
    }

}
