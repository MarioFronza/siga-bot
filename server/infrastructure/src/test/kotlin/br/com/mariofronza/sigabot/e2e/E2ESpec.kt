package br.com.mariofronza.sigabot.e2e

import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import br.com.mariofronza.sigabot.api.TokenStore
import br.com.mariofronza.sigabot.api.User
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.infrastructure.FakeMailer
import br.com.mariofronza.sigabot.infrastructure.FakePush
import br.com.mariofronza.sigabot.infrastructure.FakeSiga
import br.com.mariofronza.sigabot.infrastructure.api.api
import br.com.mariofronza.sigabot.infrastructure.configuration.AppConfig
import br.com.mariofronza.sigabot.infrastructure.configuration.properties.Settings
import br.com.mariofronza.sigabot.infrastructure.persistence.dataSource
import br.com.mariofronza.sigabot.infrastructure.persistence.dslContext
import br.com.mariofronza.sigabot.infrastructure.persistence.migrate
import io.kotest.core.spec.style.FunSpec
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Clock
import java.util.UUID
import kotlin.random.Random

object E2EDatabase {
    private val container by lazy { PostgreSQLContainer("postgres:18-alpine").apply { start() } }

    val dsl by lazy { dslContext(dataSource(container.jdbcUrl, container.username, container.password).also(::migrate)) }
}

class MemoryTokens(private var session: Session? = null) : TokenStore {
    override suspend fun load() = session

    override suspend fun save(session: Session) {
        this.session = session
    }

    override suspend fun clear() {
        session = null
    }
}

abstract class E2ESpec(body: E2ESpec.() -> Unit) : FunSpec() {

    val siga = FakeSiga()
    val push = FakePush()
    val mail = FakeMailer()
    val adminEmail = unique("admin")

    private val settings = Settings(
        datasourceUrl = "",
        datasourceUsername = "",
        datasourcePassword = "",
        jwtSecret = "e2e-secret-e2e-secret-e2e-secret-0123456",
        secretKey = "0123456789abcdef0123456789abcdef",
        oneSignalApiKey = "",
        oneSignalBaseUrl = "",
        adminEmails = setOf(Email.of(adminEmail)),
        sigaPeriod = null,
        port = 0,
        rateLimitPerMinute = 1000,
    )

    val app by lazy { AppConfig(E2EDatabase.dsl, settings, listOf(siga), push, mail, PrometheusMeterRegistry(PrometheusConfig.DEFAULT), Clock.systemUTC()) }

    fun e2e(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application { api(app.apiDependencies { true }) }
        block()
    }

    fun ApplicationTestBuilder.sigaBot(tokens: TokenStore = MemoryTokens()) = SigaBotClient("http://localhost", tokens, client.engine)

    suspend fun SigaBotClient.signedUp(email: String, password: String = "app-password"): User =
        signUp(SignUpRequest(email, password, SigaCredential(cpf(), "siga"))).also { signIn(Credentials(email, password)) }

    fun unique(name: String) = "$name-${UUID.randomUUID().toString().take(8)}@test.com"

    private fun cpf() = (1..11).joinToString("") { Random.nextInt(10).toString() }

    init {
        body()
    }
}
