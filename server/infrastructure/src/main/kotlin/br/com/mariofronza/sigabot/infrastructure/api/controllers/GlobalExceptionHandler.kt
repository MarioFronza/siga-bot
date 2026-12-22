package br.com.mariofronza.sigabot.infrastructure.api.controllers

import arrow.core.raise.Raise
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.api.Problem
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError
import br.com.mariofronza.sigabot.domain.exceptions.DomainError
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.InvalidCredentials
import br.com.mariofronza.sigabot.domain.exceptions.ResetLinkExpired
import br.com.mariofronza.sigabot.domain.exceptions.WrongPassword
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.InvalidRefreshToken
import br.com.mariofronza.sigabot.domain.exceptions.NoAcademicAccount
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.infrastructure.configuration.ServerJson
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPagesConfig
import io.ktor.server.request.path
import io.ktor.server.response.respondText
import org.slf4j.LoggerFactory

val ProblemJson = ContentType("application", "problem+json")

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

private val logger = LoggerFactory.getLogger("br.com.mariofronza.sigabot.infrastructure.api.controllers.GlobalExceptionHandler")

fun StatusPagesConfig.globalExceptionHandler() {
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

suspend inline fun ApplicationCall.answering(block: Raise<DomainError>.() -> Unit) =
    recover(block) { error -> respondProblem(problemOf(error)) }

fun problemOf(error: DomainError): ProblemException = when (error) {
    is InvalidInput -> ProblemException(
        HttpStatusCode.BadRequest,
        "Invalid request content.",
        errors = error.notification.errors.map { Problem.InvalidField(it.field, it.message) },
    )
    EmailAlreadyRegistered -> conflict("User already exists", "email-already-registered", "email")
    AcademicAccountAlreadyRegistered -> conflict("Siga credential already exists", "siga-credential-already-registered", "cpf")
    is UserNotFound -> ProblemException(HttpStatusCode.NotFound, "User ${error.id} not found")
    is InvalidRefreshToken -> ProblemException(HttpStatusCode.Unauthorized, "Invalid refresh token: ${error.reason}")
    InvalidCredentials -> ProblemException(HttpStatusCode.Unauthorized)
    ResetLinkExpired -> ProblemException(HttpStatusCode.Gone, "This password reset link expired or was already used.")
    WrongPassword -> ProblemException(
        HttpStatusCode.Forbidden,
        "Wrong password.",
        errors = listOf(Problem.InvalidField("password", "Wrong password")),
    )
    is NoAcademicAccount, is AcademicSystemError, is NotificationError -> {
        logger.error("Request failed with {}", error)
        ProblemException(HttpStatusCode.InternalServerError)
    }
}
