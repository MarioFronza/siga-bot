package br.com.mariofronza.sigabot.http

import br.com.mariofronza.sigabot.api.Problem
import arrow.core.raise.Raise
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.entity.error.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.entity.error.AcademicSystemError
import br.com.mariofronza.sigabot.entity.error.DomainError
import br.com.mariofronza.sigabot.entity.error.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.entity.error.InvalidCredentials
import br.com.mariofronza.sigabot.entity.error.InvalidInput
import br.com.mariofronza.sigabot.entity.error.InvalidRefreshToken
import br.com.mariofronza.sigabot.entity.error.NoAcademicAccount
import br.com.mariofronza.sigabot.entity.error.NotificationError
import br.com.mariofronza.sigabot.entity.error.UserNotFound
import io.ktor.server.routing.RoutingContext
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.path
import io.ktor.server.response.respondText
import org.slf4j.LoggerFactory

val ProblemJson = ContentType("application", "problem+json")

/** A request the API refuses with [status], written as a problem body. */
class ProblemException(
    val status: HttpStatusCode,
    val detail: String? = null,
    val type: String? = null,
    val field: String? = null,
    val errors: List<Problem.InvalidField>? = null,
) : RuntimeException(detail)

fun badRequest(detail: String) = ProblemException(HttpStatusCode.BadRequest, detail)

suspend fun ApplicationCall.respondProblem(
    status: HttpStatusCode,
    detail: String? = null,
    type: String? = null,
    field: String? = null,
    errors: List<Problem.InvalidField>? = null,
) {
    val problem = Problem(type, status.value, status.description, detail, request.path(), field, errors)
    respondText(ServerJson.encodeToString(Problem.serializer(), problem), ProblemJson, status)
}

suspend fun ApplicationCall.respondProblem(e: ProblemException) = respondProblem(e.status, e.detail, e.type, e.field, e.errors)

private fun conflict(detail: String, problem: String, field: String) =
    ProblemException(HttpStatusCode.Conflict, detail, "urn:siga-bot:problem:$problem", field)

private val logger = LoggerFactory.getLogger("br.com.mariofronza.sigabot.http.Problems")

fun StatusPagesConfig.problems() {
    exception<ProblemException> { call, e -> call.respondProblem(e) }
    exception<BadRequestException> { call, _ -> call.respondProblem(HttpStatusCode.BadRequest, "Failed to read request") }
    exception<IllegalArgumentException> { call, e -> call.respondProblem(HttpStatusCode.BadRequest, e.message) }
    exception<Throwable> { call, e ->
        logger.error("Request {} failed", call.request.path(), e)
        call.respondProblem(HttpStatusCode.InternalServerError)
    }
    listOf(
        HttpStatusCode.NotFound,
        HttpStatusCode.MethodNotAllowed,
        HttpStatusCode.UnsupportedMediaType,
        HttpStatusCode.TooManyRequests,
    ).forEach { status -> status(status) { call, code -> call.respondProblem(code) } }
}

suspend inline fun RoutingContext.answering(block: Raise<DomainError>.() -> Unit) =
    recover(block) { error -> call.respondProblem(problemOf(error)) }

fun problemOf(error: DomainError): ProblemException = when (error) {
    is InvalidInput -> ProblemException(
        HttpStatusCode.BadRequest,
        "Invalid request content.",
        errors = error.errors.map { Problem.InvalidField(it.field, it.message) },
    )
    EmailAlreadyRegistered -> conflict("User already exists", "email-already-registered", "email")
    AcademicAccountAlreadyRegistered -> conflict("Siga credential already exists", "siga-credential-already-registered", "cpf")
    is UserNotFound -> ProblemException(HttpStatusCode.NotFound, "User ${error.id} not found")
    is InvalidRefreshToken -> ProblemException(HttpStatusCode.Unauthorized, "Invalid refresh token: ${error.reason}")
    InvalidCredentials -> ProblemException(HttpStatusCode.Unauthorized)
    is NoAcademicAccount, is AcademicSystemError, is NotificationError -> {
        logger.error("Request failed with {}", error)
        ProblemException(HttpStatusCode.InternalServerError)
    }
}
