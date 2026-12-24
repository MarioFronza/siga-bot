package br.com.mariofronza.sigabot.application.user.create

import arrow.core.raise.either
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.institution.InstitutionGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.AcademicAccountValidator
import br.com.mariofronza.sigabot.domain.user.Cpf
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserValidator
import java.time.Clock

class DefaultCreateUserUseCase(
    private val users: UserGateway,
    private val institutions: InstitutionGateway,
    private val passwordHasher: PasswordHasher,
    private val credentialCipher: CredentialCipher,
    private val syncJobs: SyncJobGateway,
    private val transaction: TransactionRunner,
    private val clock: Clock,
    private val adminEmails: Set<Email> = emptySet(),
) : CreateUserUseCase() {

    override suspend fun execute(input: CreateUserCommand) = either {
        InvalidInput.validate(
            UserValidator(input.email, input.password),
            AcademicAccountValidator(input.cpf, input.sigaPassword, passwordField = "sigaPassword"),
        )
        val email = Email.of(input.email)
        val loginDigest = credentialCipher.digest(Cpf.of(input.cpf).value)
        val institution = InstitutionCode.UDESC

        if (users.findByEmail(email) != null) raise(EmailAlreadyRegistered)
        checkNotNull(institutions.findByCode(institution)) { "Institution $institution is not seeded" }
        if (users.existsByLoginDigest(institution, loginDigest)) raise(AcademicAccountAlreadyRegistered)

        val account = AcademicAccount(
            institution = institution,
            loginCiphertext = credentialCipher.encrypt(input.cpf),
            loginDigest = loginDigest,
            passwordCiphertext = credentialCipher.encrypt(input.sigaPassword),
        )
        val student = User.registerStudent(email, passwordHasher.hash(input.password), account)
            .let { if (email in adminEmails) it.grant(Role.ADMIN) else it }
        val created = transaction.inTransaction {
            users.register(student).also {
                syncJobs.enqueue(it.id, clock.instant())
                syncJobs.request(it.id, SyncScope.Everything, clock.instant())
            }
        }
        CreateUserOutput.from(created)
    }
}
