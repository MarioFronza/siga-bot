package br.com.mariofronza.sigabot.infrastructure

import arrow.continuations.SuspendApp
import arrow.continuations.ktor.server
import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.autoCloseable
import arrow.fx.coroutines.resourceScope
import br.com.mariofronza.sigabot.application.academic.ListEnrolledPeriods
import br.com.mariofronza.sigabot.application.academic.ListPeriodEnrollments
import br.com.mariofronza.sigabot.application.academic.RequestSync
import br.com.mariofronza.sigabot.application.academic.RunDueSyncs
import br.com.mariofronza.sigabot.application.academic.ShowSyncStatus
import br.com.mariofronza.sigabot.application.academic.SyncStudentGrades
import br.com.mariofronza.sigabot.application.notification.BroadcastNotification
import br.com.mariofronza.sigabot.application.notification.DeliverOutbox
import br.com.mariofronza.sigabot.application.notification.ListNotifications
import br.com.mariofronza.sigabot.application.notification.NotifyStudent
import br.com.mariofronza.sigabot.application.session.SessionIssuer
import br.com.mariofronza.sigabot.application.session.create.DefaultCreateSessionUseCase
import br.com.mariofronza.sigabot.application.session.refresh.DefaultRefreshSessionUseCase
import br.com.mariofronza.sigabot.application.session.revoke.DefaultRevokeSessionUseCase
import br.com.mariofronza.sigabot.application.user.create.DefaultCreateUserUseCase
import br.com.mariofronza.sigabot.application.user.grant.admin.DefaultGrantAdminsUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.DefaultGetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.list.DefaultListUsersUseCase
import br.com.mariofronza.sigabot.application.user.update.credential.DefaultUpdateCredentialUseCase
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.api.ApiDependencies
import br.com.mariofronza.sigabot.infrastructure.api.api
import br.com.mariofronza.sigabot.infrastructure.api.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.api.security.JwtAccessTokenIssuer
import br.com.mariofronza.sigabot.infrastructure.crypto.AesSecretCipher
import br.com.mariofronza.sigabot.infrastructure.crypto.BCryptPasswordHasher
import br.com.mariofronza.sigabot.infrastructure.extraction.udescSiga
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalService
import br.com.mariofronza.sigabot.infrastructure.integration.notification.OnePushNotificationService
import br.com.mariofronza.sigabot.infrastructure.metrics.BacklogMetrics
import br.com.mariofronza.sigabot.infrastructure.metrics.MicrometerSyncObserver
import br.com.mariofronza.sigabot.infrastructure.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.infrastructure.persistence.dataSource
import br.com.mariofronza.sigabot.infrastructure.persistence.dslContext
import br.com.mariofronza.sigabot.infrastructure.persistence.enrollment.JooqEnrollmentRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.institution.JooqInstitutionRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.migrate
import br.com.mariofronza.sigabot.infrastructure.persistence.notification.JooqNotificationRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.notification.JooqOutbox
import br.com.mariofronza.sigabot.infrastructure.persistence.session.JooqRefreshTokenRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.sync.JooqSyncQueue
import br.com.mariofronza.sigabot.infrastructure.persistence.user.JooqUserRepository
import io.ktor.server.netty.Netty
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import java.time.Clock
import kotlin.time.Duration.Companion.seconds

fun main() = SuspendApp {
    val settings = Settings.from(System.getenv())
    resourceScope { start(settings) }
}

private suspend fun ResourceScope.start(settings: Settings) {
    val clock = Clock.systemUTC()
    val dataSource = autoCloseable { dataSource(settings.datasourceUrl, settings.datasourceUsername, settings.datasourcePassword) }
    migrate(dataSource)
    val dsl = dslContext(dataSource)

    val transaction = JooqTransactionRunner(dsl)
    val users = JooqUserRepository(dsl)
    val enrollments = JooqEnrollmentRepository(dsl)
    val notifications = JooqNotificationRepository(dsl)
    val outbox = JooqOutbox(dsl)
    val refreshTokens = JooqRefreshTokenRepository(dsl)
    val queue = JooqSyncQueue(dsl)

    val cipher = AesSecretCipher(settings.secretKey)
    val hasher = BCryptPasswordHasher()
    val jwt = JWTUtil(settings.jwtSecret)
    val pushSender = OnePushNotificationService(OneSignalService(settings.oneSignalApiKey, settings.oneSignalBaseUrl))
    val metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)

    val sessionIssuer = SessionIssuer(refreshTokens, JwtAccessTokenIssuer(jwt), clock)
    val syncStudentGrades = SyncStudentGrades(users, enrollments, listOf(udescSiga()), cipher, outbox, notifications, transaction)
    val runDueSyncs = RunDueSyncs(queue, users, syncStudentGrades, MicrometerSyncObserver(metrics), clock)
    val deliverOutbox = DeliverOutbox(outbox, pushSender, clock)

    DefaultGrantAdminsUseCase(users, settings.adminEmails).execute()

    server(Netty, port = settings.port, preWait = 0.seconds) {
        api(
            ApiDependencies(
                jwt = jwt,
                getUserByEmail = DefaultGetUserByEmailUseCase(users),
                createSession = DefaultCreateSessionUseCase(users, hasher, sessionIssuer),
                refreshSession = DefaultRefreshSessionUseCase(refreshTokens, users, sessionIssuer, transaction, clock),
                revokeSession = DefaultRevokeSessionUseCase(refreshTokens, clock),
                createUser = DefaultCreateUserUseCase(
                    users, JooqInstitutionRepository(dsl), hasher, cipher, queue, transaction, clock, settings.adminEmails,
                ),
                listUsers = DefaultListUsersUseCase(users),
                updateCredential = DefaultUpdateCredentialUseCase(users, cipher, queue, transaction, clock),
                requestSync = RequestSync(queue, clock),
                showSyncStatus = ShowSyncStatus(queue, clock),
                listEnrolledPeriods = ListEnrolledPeriods(enrollments),
                listPeriodEnrollments = ListPeriodEnrollments(enrollments),
                listNotifications = ListNotifications(notifications),
                broadcastNotification = BroadcastNotification(notifications, pushSender),
                notifyStudent = NotifyStudent(users, notifications, outbox, transaction),
                metrics = metrics,
                isReady = { dataSource.connection.use { it.isValid(READINESS_TIMEOUT_SECONDS) } },
                rateLimitPerMinute = settings.rateLimitPerMinute,
            ),
        )
    }

    val backlog = BacklogMetrics(queue, outbox, clock).also { it.bindTo(metrics) }

    val scope = settings.sigaPeriod?.let(SyncScope::Period) ?: SyncScope.Latest
    coroutineScope {
        val workers = this
        every(5.seconds, "Sync poll", Dispatchers.Default) { runDueSyncs(scope, workers) }
        every(10.seconds, "Outbox delivery", Dispatchers.Default) { deliverOutbox() }
        every(15.seconds, "Backlog metrics", Dispatchers.Default) { backlog.refresh() }
        awaitCancellation()
    }
}

private const val READINESS_TIMEOUT_SECONDS = 2
