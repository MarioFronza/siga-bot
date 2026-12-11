package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.infrastructure.api.security.JWTUtil
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.mockk.mockk

object ApiFixtures {
    fun dependencies(perMinute: Int = 10) = ApiDependencies(
        users = mockk(relaxed = true),
        jwt = JWTUtil("test-secret-test-secret-test-secret-0123"),
        signIn = mockk(relaxed = true),
        refreshSession = mockk(relaxed = true),
        revokeSession = mockk(relaxed = true),
        registerStudent = mockk(relaxed = true),
        searchUsers = mockk(relaxed = true),
        updateSigaCredential = mockk(relaxed = true),
        requestSync = mockk(relaxed = true),
        showSyncStatus = mockk(relaxed = true),
        listEnrolledPeriods = mockk(relaxed = true),
        listPeriodEnrollments = mockk(relaxed = true),
        listNotifications = mockk(relaxed = true),
        broadcastNotification = mockk(relaxed = true),
        notifyStudent = mockk(relaxed = true),
        metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
        isReady = { true },
        rateLimitPerMinute = perMinute,
    )
}
