package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.user.create.DefaultCreateUserUseCase
import br.com.mariofronza.sigabot.application.user.delete.DefaultDeleteUserUseCase
import br.com.mariofronza.sigabot.application.user.grant.admin.DefaultGrantAdminsUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.DefaultGetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.list.DefaultListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.DefaultUpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.institution.InstitutionGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.PasswordHasher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class UserUseCaseConfig(
    users: UserGateway,
    institutions: InstitutionGateway,
    passwordHasher: PasswordHasher,
    credentialCipher: CredentialCipher,
    syncJobs: SyncJobGateway,
    transaction: TransactionRunner,
    clock: Clock,
    adminEmails: Set<Email>,
) {
    val createUser = DefaultCreateUserUseCase(users, institutions, passwordHasher, credentialCipher, syncJobs, transaction, clock, adminEmails)
    val getUserByEmail = DefaultGetUserByEmailUseCase(users)
    val listUsers = DefaultListUsersUseCase(users)
    val updateCredential = DefaultUpdateCredentialUseCase(users, credentialCipher, syncJobs, transaction, clock)
    val grantAdmins = DefaultGrantAdminsUseCase(users, adminEmails)
    val deleteUser = DefaultDeleteUserUseCase(users, passwordHasher)
}
