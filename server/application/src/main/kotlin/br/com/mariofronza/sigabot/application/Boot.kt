package br.com.mariofronza.sigabot.application

import arrow.continuations.SuspendApp
import arrow.continuations.ktor.server
import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.autoCloseable
import arrow.fx.coroutines.resourceScope
import br.com.mariofronza.sigabot.extraction.udescSiga
import br.com.mariofronza.sigabot.http.ApiDependencies
import br.com.mariofronza.sigabot.http.api
import br.com.mariofronza.sigabot.http.security.JWTUtil
import br.com.mariofronza.sigabot.http.security.JwtAccessTokenIssuer
import br.com.mariofronza.sigabot.infrastructure.crypto.AesSecretCipher
import br.com.mariofronza.sigabot.infrastructure.crypto.BCryptPasswordHasher
import br.com.mariofronza.sigabot.infrastructure.metrics.BacklogMetrics
import br.com.mariofronza.sigabot.infrastructure.metrics.MicrometerSyncObserver
import br.com.mariofronza.sigabot.integration.data.remove.onesignal.OneSignalService
import br.com.mariofronza.sigabot.integration.notification.OnePushNotificationService
import br.com.mariofronza.sigabot.persistence.JooqTransactionRunner
import br.com.mariofronza.sigabot.persistence.dataSource
import br.com.mariofronza.sigabot.persistence.dslContext
import br.com.mariofronza.sigabot.persistence.enrollment.JooqEnrollmentRepository
import br.com.mariofronza.sigabot.persistence.institution.JooqInstitutionRepository
import br.com.mariofronza.sigabot.persistence.migrate
import br.com.mariofronza.sigabot.persistence.notification.JooqNotificationRepository
import br.com.mariofronza.sigabot.persistence.notification.JooqOutbox
import br.com.mariofronza.sigabot.persistence.session.JooqRefreshTokenRepository
import br.com.mariofronza.sigabot.persistence.sync.JooqSyncQueue
import br.com.mariofronza.sigabot.persistence.user.JooqUserRepository
import br.com.mariofronza.sigabot.usecases.academic.ListEnrolledPeriods
import br.com.mariofronza.sigabot.usecases.academic.ListPeriodEnrollments
import br.com.mariofronza.sigabot.usecases.academic.RequestSync
import br.com.mariofronza.sigabot.usecases.academic.RunDueSyncs
import br.com.mariofronza.sigabot.usecases.academic.ShowSyncStatus
import br.com.mariofronza.sigabot.usecases.academic.SyncStudentGrades
import br.com.mariofronza.sigabot.usecases.academic.port.SyncScope
import br.com.mariofronza.sigabot.usecases.identity.GrantAdmins
import br.com.mariofronza.sigabot.usecases.identity.OpenSession
import br.com.mariofronza.sigabot.usecases.identity.RefreshSession
import br.com.mariofronza.sigabot.usecases.identity.RegisterStudent
import br.com.mariofronza.sigabot.usecases.identity.RevokeSession
import br.com.mariofronza.sigabot.usecases.identity.SearchUsers
import br.com.mariofronza.sigabot.usecases.identity.SignIn
import br.com.mariofronza.sigabot.usecases.identity.UpdateSigaCredential
import br.com.mariofronza.sigabot.usecases.notification.BroadcastNotification
import br.com.mariofronza.sigabot.usecases.notification.DeliverOutbox
import br.com.mariofronza.sigabot.usecases.notification.ListNotifications
import br.com.mariofronza.sigabot.usecases.notification.NotifyStudent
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

/**
 * Wires the server by hand. Resources close in reverse order on shutdown: the HTTP server stops first,
 * then the workers and any running sync are cancelled, then the connection pool closes. A cancelled sync
 * keeps its lease, so it runs again once the lease ends.
 */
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

    val openSession = OpenSession(refreshTokens, JwtAccessTokenIssuer(jwt), clock)
    val syncStudentGrades = SyncStudentGrades(users, enrollments, listOf(udescSiga()), cipher, outbox, notifications, transaction)
    val runDueSyncs = RunDueSyncs(queue, users, syncStudentGrades, MicrometerSyncObserver(metrics), clock)
    val deliverOutbox = DeliverOutbox(outbox, pushSender, clock)

    GrantAdmins(users, settings.adminEmails)()

    server(Netty, port = settings.port, preWait = 0.seconds) {
        api(
            ApiDependencies(
                users = users,
                jwt = jwt,
                signIn = SignIn(users, hasher, openSession),
                refreshSession = RefreshSession(refreshTokens, users, openSession, transaction, clock),
                revokeSession = RevokeSession(refreshTokens, clock),
                registerStudent = RegisterStudent(
                    users, JooqInstitutionRepository(dsl), hasher, cipher, queue, transaction, clock, settings.adminEmails,
                ),
                searchUsers = SearchUsers(users),
                updateSigaCredential = UpdateSigaCredential(users, cipher, queue, transaction, clock),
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

    // Bound after the server installs its metrics, which adds meter filters that must come first.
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
