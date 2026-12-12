package br.com.mariofronza.sigabot.infrastructure.configuration

import arrow.continuations.ktor.server
import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.autoCloseable
import br.com.mariofronza.sigabot.application.notification.deliver.DeliverOutboxUseCase
import br.com.mariofronza.sigabot.application.sync.run.RunDueSyncsCommand
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.api.ApiDependencies
import br.com.mariofronza.sigabot.infrastructure.api.api
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Settings
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.EnrollmentUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.NotificationUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.SessionUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.SyncUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.usecases.UserUseCaseConfig
import br.com.mariofronza.sigabot.infrastructure.enrollment.EnrollmentPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.enrollment.udescSiga
import br.com.mariofronza.sigabot.infrastructure.institution.InstitutionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.NotificationPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.OneSignalPushGateway
import br.com.mariofronza.sigabot.infrastructure.notification.PushOutboxPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.notification.onesignal.OneSignalService
import br.com.mariofronza.sigabot.infrastructure.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.infrastructure.persistence.dataSource
import br.com.mariofronza.sigabot.infrastructure.persistence.dslContext
import br.com.mariofronza.sigabot.infrastructure.persistence.migrate
import br.com.mariofronza.sigabot.infrastructure.services.crypto.AesCredentialCipher
import br.com.mariofronza.sigabot.infrastructure.services.crypto.BCryptPasswordHasher
import br.com.mariofronza.sigabot.infrastructure.services.metrics.BacklogMetrics
import br.com.mariofronza.sigabot.infrastructure.services.metrics.MicrometerSyncObserver
import br.com.mariofronza.sigabot.infrastructure.session.JwtAccessTokenGateway
import br.com.mariofronza.sigabot.infrastructure.session.SessionPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.sync.SyncJobPostgresGateway
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.ktor.server.netty.Netty
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import java.time.Clock
import kotlin.time.Duration.Companion.seconds

private const val READINESS_TIMEOUT_SECONDS = 2

suspend fun ResourceScope.start(settings: Settings) {
    val clock = Clock.systemUTC()
    val dataSource = autoCloseable { dataSource(settings.datasourceUrl, settings.datasourceUsername, settings.datasourcePassword) }
    migrate(dataSource)
    val dsl = dslContext(dataSource)

    val transaction = JooqTransactionRunner(dsl)
    val users = UserPostgresGateway(dsl)
    val enrollments = EnrollmentPostgresGateway(dsl)
    val notifications = NotificationPostgresGateway(dsl)
    val outbox = PushOutboxPostgresGateway(dsl)
    val syncJobs = SyncJobPostgresGateway(dsl)

    val cipher = AesCredentialCipher(settings.secretKey)
    val hasher = BCryptPasswordHasher()
    val jwt = JWTUtil(settings.jwtSecret)
    val push = OneSignalPushGateway(OneSignalService(settings.oneSignalApiKey, settings.oneSignalBaseUrl))
    val metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)

    val userUseCases = UserUseCaseConfig(
        users, InstitutionPostgresGateway(dsl), hasher, cipher, syncJobs, transaction, clock, settings.adminEmails,
    )
    val sessionUseCases = SessionUseCaseConfig(SessionPostgresGateway(dsl), users, hasher, JwtAccessTokenGateway(jwt), transaction, clock)
    val enrollmentUseCases = EnrollmentUseCaseConfig(enrollments)
    val syncUseCases = SyncUseCaseConfig(
        syncJobs, users, enrollments, listOf(udescSiga()), cipher, outbox, notifications, MicrometerSyncObserver(metrics), transaction, clock,
    )
    val notificationUseCases = NotificationUseCaseConfig(users, notifications, outbox, push, transaction, clock)

    userUseCases.grantAdmins.execute()

    server(Netty, port = settings.port, preWait = 0.seconds) {
        api(
            ApiDependencies(
                jwt = jwt,
                getUserByEmail = userUseCases.getUserByEmail,
                createSession = sessionUseCases.createSession,
                refreshSession = sessionUseCases.refreshSession,
                revokeSession = sessionUseCases.revokeSession,
                createUser = userUseCases.createUser,
                listUsers = userUseCases.listUsers,
                updateCredential = userUseCases.updateCredential,
                requestSync = syncUseCases.requestSync,
                getSyncStatus = syncUseCases.getSyncStatus,
                listEnrolledPeriods = enrollmentUseCases.listEnrolledPeriods,
                listEnrollments = enrollmentUseCases.listEnrollments,
                listNotifications = notificationUseCases.listNotifications,
                broadcastNotification = notificationUseCases.broadcastNotification,
                notifyStudent = notificationUseCases.notifyStudent,
                metrics = metrics,
                isReady = { dataSource.connection.use { it.isValid(READINESS_TIMEOUT_SECONDS) } },
                rateLimitPerMinute = settings.rateLimitPerMinute,
            ),
        )
    }

    val backlog = BacklogMetrics(syncJobs, outbox, clock).also { it.bindTo(metrics) }
    val scope = settings.sigaPeriod?.let(SyncScope::Period) ?: SyncScope.Latest
    runWorkers(syncUseCases, notificationUseCases.deliverOutbox, backlog, scope)
}

private suspend fun runWorkers(syncs: SyncUseCaseConfig, deliverOutbox: DeliverOutboxUseCase, backlog: BacklogMetrics, scope: SyncScope): Nothing =
    coroutineScope {
        val workers = this
        every(5.seconds, "Sync poll", Dispatchers.Default) { syncs.runDueSyncs.execute(RunDueSyncsCommand(scope, workers)) }
        every(10.seconds, "Outbox delivery", Dispatchers.Default) { deliverOutbox.execute() }
        every(15.seconds, "Backlog metrics", Dispatchers.Default) { backlog.refresh() }
        awaitCancellation()
    }
