package br.com.mariofronza.sigabot.infrastructure.configuration

import br.com.mariofronza.sigabot.domain.enrollment.AcademicSystemGateway
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.passwordreset.PasswordResetMailer
import br.com.mariofronza.sigabot.infrastructure.api.ApiDependencies
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Settings
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.EnrollmentUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.NotificationUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.PasswordResetUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.SessionUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.SyncUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.UserUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.enrollment.EnrollmentPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.institution.InstitutionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.NotificationPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.PushOutboxPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.passwordreset.PasswordResetPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.infrastructure.services.crypto.AesCredentialCipher
import br.com.mariofronza.sigabot.infrastructure.services.crypto.BCryptPasswordHasher
import br.com.mariofronza.sigabot.infrastructure.services.metrics.BacklogMetrics
import br.com.mariofronza.sigabot.infrastructure.services.metrics.MicrometerSyncObserver
import br.com.mariofronza.sigabot.infrastructure.session.JwtAccessTokenGateway
import br.com.mariofronza.sigabot.infrastructure.session.SessionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.sync.SyncJobPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import org.jooq.DSLContext
import java.time.Clock

class AppConfig(
    dsl: DSLContext,
    private val settings: Settings,
    academicSystems: List<AcademicSystemGateway>,
    push: PushGateway,
    mailer: PasswordResetMailer,
    private val metrics: PrometheusMeterRegistry,
    clock: Clock,
) {
    private val transaction = JooqTransactionRunner(dsl)
    private val users = UserPostgresGateway(dsl)
    private val enrollments = EnrollmentPostgresGateway(dsl)
    private val notifications = NotificationPostgresGateway(dsl)
    private val outbox = PushOutboxPostgresGateway(dsl)
    private val syncJobs = SyncJobPostgresGateway(dsl)
    private val cipher = AesCredentialCipher(settings.secretKey)
    private val hasher = BCryptPasswordHasher()
    private val jwt = JWTUtil(settings.jwtSecret)
    private val sessions = SessionPostgresGateway(dsl)

    val userUseCases = UserUseCaseConfig(
        users, InstitutionPostgresGateway(dsl), hasher, cipher, syncJobs, transaction, clock, settings.adminEmails,
    )
    val sessionUseCases = SessionUseCaseConfig(sessions, users, hasher, JwtAccessTokenGateway(jwt), transaction, clock)
    val passwordResetUseCases = PasswordResetUseCaseConfig(PasswordResetPostgresGateway(dsl), users, sessions, hasher, mailer, transaction, clock)
    val enrollmentUseCases = EnrollmentUseCaseConfig(enrollments)
    val syncUseCases = SyncUseCaseConfig(
        syncJobs, users, enrollments, academicSystems, cipher, outbox, notifications, MicrometerSyncObserver(metrics), transaction, clock,
    )
    val notificationUseCases = NotificationUseCaseConfig(users, notifications, outbox, push, transaction, clock)
    val backlog = BacklogMetrics(syncJobs, outbox, clock)

    fun apiDependencies(isReady: () -> Boolean) = ApiDependencies(
        jwt = jwt,
        getUserByEmail = userUseCases.getUserByEmail,
        createSession = sessionUseCases.createSession,
        refreshSession = sessionUseCases.refreshSession,
        revokeSession = sessionUseCases.revokeSession,
        createUser = userUseCases.createUser,
        listUsers = userUseCases.listUsers,
        updateCredential = userUseCases.updateCredential,
        deleteUser = userUseCases.deleteUser,
        requestPasswordReset = passwordResetUseCases.requestPasswordReset,
        resetPassword = passwordResetUseCases.resetPassword,
        requestSync = syncUseCases.requestSync,
        getSyncStatus = syncUseCases.getSyncStatus,
        listEnrolledPeriods = enrollmentUseCases.listEnrolledPeriods,
        listEnrollments = enrollmentUseCases.listEnrollments,
        listNotifications = notificationUseCases.listNotifications,
        broadcastNotification = notificationUseCases.broadcastNotification,
        notifyStudent = notificationUseCases.notifyStudent,
        metrics = metrics,
        isReady = isReady,
        rateLimitPerMinute = settings.rateLimitPerMinute,
    )
}
