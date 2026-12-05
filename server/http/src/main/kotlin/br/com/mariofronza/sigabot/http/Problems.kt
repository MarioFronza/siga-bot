package br.com.mariofronza.sigabot.http

import br.com.mariofronza.sigabot.api.Problem
import br.com.mariofronza.sigabot.entity.session.InvalidCredentialsException
import br.com.mariofronza.sigabot.entity.session.InvalidRefreshTokenException
import br.com.mariofronza.sigabot.entity.user.AcademicAccountAlreadyRegisteredException
import br.com.mariofronza.sigabot.entity.user.EmailAlreadyRegisteredException
import br.com.mariofronza.sigabot.entity.user.UserNotFoundException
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

private suspend fun ApplicationCall.respondProblem(e: ProblemException) = respondProblem(e.status, e.detail, e.type, e.field, e.errors)

private fun conflict(e: RuntimeException, problem: String, field: String) =
    ProblemException(HttpStatusCode.Conflict, e.message, "urn:siga-bot:problem:$problem", field)

private val logger = LoggerFactory.getLogger("br.com.mariofronza.sigabot.http.Problems")

fun StatusPagesConfig.problems() {
    exception<ProblemException> { call, e -> call.respondProblem(e) }
    exception<EmailAlreadyRegisteredException> { call, e -> call.respondProblem(conflict(e, "email-already-registered", "email")) }
    exception<AcademicAccountAlreadyRegisteredException> { call, e ->
        call.respondProblem(conflict(e, "siga-credential-already-registered", "cpf"))
    }
    exception<UserNotFoundException> { call, e -> call.respondProblem(HttpStatusCode.NotFound, e.message) }
    exception<InvalidRefreshTokenException> { call, e -> call.respondProblem(HttpStatusCode.Unauthorized, e.message) }
    exception<InvalidCredentialsException> { call, _ -> call.respondProblem(HttpStatusCode.Unauthorized) }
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

/** Collects every failing field of a request body, so one answer lists them all. */
class Validation {
    private val errors = mutableListOf<Problem.InvalidField>()

    fun check(valid: Boolean, field: String, message: String) {
        if (!valid) errors += Problem.InvalidField(field, message)
    }

    fun notBlank(value: String, field: String) = check(value.isNotBlank(), field, "must not be blank")

    fun throwIfInvalid() {
        if (errors.isNotEmpty()) throw ProblemException(HttpStatusCode.BadRequest, "Invalid request content.", errors = errors.toList())
    }
}

inline fun validate(rules: Validation.() -> Unit) = Validation().apply(rules).throwIfInvalid()
