package br.com.mariofronza.sigabot.infrastructure.configuration

import arrow.continuations.ktor.server
import arrow.fx.coroutines.ResourceScope
import arrow.fx.coroutines.autoCloseable
import br.com.mariofronza.sigabot.application.sync.run.RunDueSyncsCommand
import br.com.mariofronza.sigabot.domain.sync.SyncScope
import br.com.mariofronza.sigabot.infrastructure.api.api
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Settings
import br.com.mariofronza.sigabot.infrastructure.enrollment.udescSiga
import br.com.mariofronza.sigabot.infrastructure.notification.OneSignalPushGateway
import br.com.mariofronza.sigabot.infrastructure.notification.onesignal.OneSignalService
import br.com.mariofronza.sigabot.infrastructure.passwordreset.SmtpPasswordResetMailer
import br.com.mariofronza.sigabot.infrastructure.passwordreset.UnconfiguredPasswordResetMailer
import br.com.mariofronza.sigabot.infrastructure.persistence.dataSource
import br.com.mariofronza.sigabot.infrastructure.persistence.dslContext
import br.com.mariofronza.sigabot.infrastructure.persistence.migrate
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
    val dataSource = autoCloseable { dataSource(settings.datasourceUrl, settings.datasourceUsername, settings.datasourcePassword) }
    migrate(dataSource)
    val metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT)
    val push = OneSignalPushGateway(OneSignalService(settings.oneSignalApiKey, settings.oneSignalBaseUrl))
    val mailer = settings.smtp?.let { SmtpPasswordResetMailer(it, checkNotNull(settings.publicUrl)) } ?: UnconfiguredPasswordResetMailer
    val app = AppConfig(dslContext(dataSource), settings, listOf(udescSiga()), push, mailer, metrics, Clock.systemUTC())

    app.userUseCases.grantAdmins.execute()

    server(Netty, port = settings.port, preWait = 0.seconds) {
        api(app.apiDependencies { dataSource.connection.use { it.isValid(READINESS_TIMEOUT_SECONDS) } })
    }

    app.backlog.bindTo(metrics)
    runWorkers(app, settings.sigaPeriod?.let(SyncScope::Period) ?: SyncScope.Latest)
}

private suspend fun runWorkers(app: AppConfig, scope: SyncScope): Nothing = coroutineScope {
    val workers = this
    every(5.seconds, "Sync poll", Dispatchers.Default) { app.syncUseCases.runDueSyncs.execute(RunDueSyncsCommand(scope, workers)) }
    every(10.seconds, "Outbox delivery", Dispatchers.Default) { app.notificationUseCases.deliverOutbox.execute() }
    every(15.seconds, "Backlog metrics", Dispatchers.Default) { app.backlog.refresh() }
    awaitCancellation()
}
