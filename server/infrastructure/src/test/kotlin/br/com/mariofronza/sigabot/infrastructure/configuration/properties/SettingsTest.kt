package br.com.mariofronza.sigabot.infrastructure.configuration.properties

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.Email
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class SettingsTest : FunSpec({

    val complete = mapOf(
        "DATASOURCE_URL" to "jdbc:postgresql://db:5432/sigabot",
        "DATASOURCE_USERNAME" to "sigabot",
        "DATASOURCE_PASSWORD" to "secret",
        "JWT_SECRET" to "a".repeat(32),
        "SECRETKEY" to "b".repeat(32),
        "ONESIGNAL_APIKEY" to "key",
    )

    test("defaults the port, the rate limit and the SIGA period") {
        val settings = Settings.from(complete)

        settings.port shouldBe 8080
        settings.rateLimitPerMinute shouldBe 10
        settings.sigaPeriod shouldBe null
        settings.adminEmails shouldBe emptySet()
    }

    test("reads the optional variables") {
        val settings = Settings.from(
            complete + mapOf("SERVER_PORT" to "9090", "SIGA_YEAR" to "2026", "SIGA_TERM" to "1", "ADMIN_EMAILS" to " Ana@Test.com, bob@test.com ,"),
        )

        settings.port shouldBe 9090
        settings.sigaPeriod shouldBe AcademicPeriod(2026, 1)
        settings.adminEmails shouldBe setOf(Email.of("ana@test.com"), Email.of("bob@test.com"))
    }
})
