package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.application.sync.SyncObserver
import br.com.mariofronza.sigabot.application.sync.request.DefaultRequestSyncUseCase
import br.com.mariofronza.sigabot.application.sync.retrieve.get.DefaultGetSyncStatusUseCase
import br.com.mariofronza.sigabot.application.sync.run.DefaultRunDueSyncsUseCase
import br.com.mariofronza.sigabot.application.sync.student.DefaultSyncStudentUseCase
import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.sync.SyncJobGateway
import br.com.mariofronza.sigabot.domain.user.CredentialCipher
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class SyncUseCaseConfig(
    syncJobs: SyncJobGateway,
    users: UserGateway,
    enrollments: EnrollmentGateway,
    academicSystems: List<AcademicSystemGateway>,
    credentialCipher: CredentialCipher,
    outbox: PushOutboxGateway,
    notifications: NotificationGateway,
    observer: SyncObserver,
    transaction: TransactionRunner,
    clock: Clock,
) {
    private val syncStudent =
        DefaultSyncStudentUseCase(users, enrollments, academicSystems, credentialCipher, outbox, notifications, transaction)
    val runDueSyncs = DefaultRunDueSyncsUseCase(syncJobs, users, syncStudent, observer, clock)
    val requestSync = DefaultRequestSyncUseCase(syncJobs, clock)
    val getSyncStatus = DefaultGetSyncStatusUseCase(syncJobs, clock)
}
