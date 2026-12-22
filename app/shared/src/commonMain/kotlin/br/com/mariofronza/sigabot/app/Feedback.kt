package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration

enum class Field { Email, Password, Cpf, SigaPassword }

data class Feedback(
    val errors: Map<Field, String> = emptyMap(),
    val message: String? = null,
    val retryAfter: Duration? = null,
)

internal const val WRONG_CREDENTIALS = "E-mail ou senha incorretos"
internal const val WRONG_PASSWORD = "Senha incorreta"
internal const val SERVER_UNAVAILABLE = "Servidor indisponível, tente novamente mais tarde"
internal const val CONNECTION_FAILED = "Falha de conexão com o servidor"

internal suspend fun attempt(onExpired: (() -> Unit)? = null, block: suspend () -> Unit): Feedback? =
    try {
        block()
        null
    } catch (failure: CancellationException) {
        throw failure
    } catch (failure: ApiException) {
        if (failure.status == 401 && onExpired != null) null.also { onExpired() } else feedbackOf(failure)
    } catch (_: Exception) {
        Feedback(message = CONNECTION_FAILED)
    }

internal fun feedbackOf(failure: ApiException): Feedback {
    val problem = failure.problem
    val fieldErrors = problem?.errors.orEmpty()
        .mapNotNull { error -> fieldOf(error.field)?.let { it to (error.message ?: "Valor inválido") } }
        .toMap()
    return when {
        failure.status == 401 -> Feedback(errors = mapOf(Field.Password to WRONG_CREDENTIALS))
        failure.status == 403 && Field.Password in fieldErrors -> Feedback(errors = mapOf(Field.Password to WRONG_PASSWORD))
        failure.status == 409 -> conflict(fieldOf(problem?.field))
        failure.status == 429 -> Feedback(message = tooManyAttempts(failure.retryAfter), retryAfter = failure.retryAfter)
        fieldErrors.isNotEmpty() -> Feedback(errors = fieldErrors)
        failure.status >= 500 -> Feedback(message = SERVER_UNAVAILABLE)
        else -> Feedback(message = problem?.detail ?: "Erro na requisição")
    }
}

private fun fieldOf(name: String?): Field? = when (name) {
    "email" -> Field.Email
    "password" -> Field.Password
    "cpf", "sigaCredential.cpf" -> Field.Cpf
    "sigaCredential.password" -> Field.SigaPassword
    else -> null
}

private fun conflict(field: Field?): Feedback = when (field) {
    Field.Email -> Feedback(errors = mapOf(Field.Email to "Este e-mail já está cadastrado"))
    Field.Cpf -> Feedback(errors = mapOf(Field.Cpf to "Este CPF já está cadastrado"))
    else -> Feedback(message = "Conta já cadastrada")
}

private fun tooManyAttempts(retryAfter: Duration?): String =
    retryAfter?.let { "Muitas tentativas. Tente em ${it.inWholeSeconds}s" }
        ?: "Muitas tentativas. Tente mais tarde"
