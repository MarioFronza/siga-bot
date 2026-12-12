package br.com.mariofronza.sigabot.infrastructure.configuration

import br.com.mariofronza.sigabot.application.user.retrieve.get.GetUserByEmailUseCase
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.infrastructure.api.controllers.ProblemException
import br.com.mariofronza.sigabot.infrastructure.api.controllers.respondProblem
import br.com.mariofronza.sigabot.infrastructure.configuration.security.JWTUtil
import br.com.mariofronza.sigabot.infrastructure.configuration.security.clientAddress
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.install
import io.ktor.http.auth.HttpAuthHeader
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.AuthenticationContext
import io.ktor.server.auth.AuthenticationFailedCause
import io.ktor.server.auth.AuthenticationProvider
import io.ktor.server.auth.parseAuthorizationHeader
import io.ktor.server.auth.principal
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.request.path
import kotlin.time.Duration.Companion.minutes

const val ACCESS = "access"

val SigaLogin = RateLimitName("siga-login")

class UserPrincipal(val user: UserOutput)

fun Application.configureSecurity(jwt: JWTUtil, getUserByEmail: GetUserByEmailUseCase, rateLimitPerMinute: Int) {
    install(RateLimit) {
        register(SigaLogin) {
            rateLimiter(limit = rateLimitPerMinute, refillPeriod = 1.minutes)
            requestKey { call ->
                val address = clientAddress(call.request.local.remoteAddress, call.request.headers[HttpHeaders.XForwardedFor])
                "$address ${call.request.path()}"
            }
        }
    }
    install(Authentication) {
        register(AccessTokenProvider { token ->
            jwt.decodeAccessToken(token)?.let { getUserByEmail.execute(it.sub) }?.let(::UserPrincipal)
        })
    }
}

private class AccessTokenProvider(
    private val authenticate: suspend (String) -> UserPrincipal?,
) : AuthenticationProvider(object : Config(ACCESS) {}) {
    override suspend fun onAuthenticate(context: AuthenticationContext) {
        val header = runCatching { context.call.request.parseAuthorizationHeader() }.getOrNull()
        val token = (header as? HttpAuthHeader.Single)?.takeIf { it.authScheme.equals("Bearer", ignoreCase = true) }?.blob
        val principal = token?.let { authenticate(it) }
        if (principal != null) {
            context.principal(principal)
            return
        }
        val cause = if (token == null) AuthenticationFailedCause.NoCredentials else AuthenticationFailedCause.InvalidCredentials
        context.challenge(ACCESS, cause) { challenge, call ->
            call.respondProblem(HttpStatusCode.Unauthorized)
            challenge.complete()
        }
    }
}

fun ApplicationCall.user(role: Role? = null): UserOutput {
    val user = checkNotNull(principal<UserPrincipal>()) { "Route is not behind authentication" }.user
    if (role != null && role !in user.roles) throw ProblemException(HttpStatusCode.Forbidden)
    return user
}
