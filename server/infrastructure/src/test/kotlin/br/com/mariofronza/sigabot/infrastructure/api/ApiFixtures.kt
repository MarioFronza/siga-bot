package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.mockk.mockk

object ApiFixtures {
    fun dependencies(perMinute: Int = 10) = ApiDependencies(
        jwt = JWTUtil("test-secret-test-secret-test-secret-0123"),
        getUserByEmail = mockk(relaxed = true),
        createSession = mockk(relaxed = true),
        refreshSession = mockk(relaxed = true),
        revokeSession = mockk(relaxed = true),
        createUser = mockk(relaxed = true),
        listUsers = mockk(relaxed = true),
        updateCredential = mockk(relaxed = true),
        deleteUser = mockk(relaxed = true),
        requestPasswordReset = mockk(relaxed = true),
        resetPassword = mockk(relaxed = true),
        requestSync = mockk(relaxed = true),
        getSyncStatus = mockk(relaxed = true),
        listEnrolledPeriods = mockk(relaxed = true),
        listEnrollments = mockk(relaxed = true),
        listNotifications = mockk(relaxed = true),
        broadcastNotification = mockk(relaxed = true),
        notifyStudent = mockk(relaxed = true),
        metrics = PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
        isReady = { true },
        rateLimitPerMinute = perMinute,
    )
}
