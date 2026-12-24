package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.SigaBotClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

private const val RESEND_SECONDS = 60
private const val MIN_PASSWORD = 8
private const val GONE = 410

data class ForgotPasswordState(
    val email: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val sentTo: String? = null,
    val resendIn: Int? = null,
)

class ForgotPasswordViewModel(private val client: SigaBotClient, email: String) : ViewModel() {
    private val state = MutableStateFlow(ForgotPasswordState(email = email))
    private var countdown: Job? = null
    val uiState: StateFlow<ForgotPasswordState> = state.asStateFlow()

    fun onEmail(email: String) = state.update { it.copy(email = email) }

    fun messageShown() = state.update { it.copy(feedback = it.feedback.copy(message = null)) }

    fun submit(): Job = viewModelScope.launch {
        val email = state.value.email.trim()
        if (email.isEmpty()) {
            state.update { it.copy(feedback = Feedback(errors = mapOf(Field.Email to "Informe seu e-mail"))) }
            return@launch
        }
        state.update { it.copy(submitting = true, feedback = Feedback()) }
        val feedback = attempt { client.requestPasswordReset(email) }
        state.update { it.copy(submitting = false, feedback = feedback ?: Feedback(), sentTo = if (feedback == null) email else it.sentTo) }
        if (feedback == null) startCountdown()
    }

    private fun startCountdown() {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            for (left in RESEND_SECONDS downTo 1) {
                state.update { it.copy(resendIn = left) }
                delay(1.seconds)
            }
            state.update { it.copy(resendIn = null) }
        }
    }
}

data class NewPasswordState(
    val password: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val saved: Boolean = false,
    val expired: Boolean = false,
)

class NewPasswordViewModel(private val client: SigaBotClient, private val token: String) : ViewModel() {
    private val state = MutableStateFlow(NewPasswordState())
    val uiState: StateFlow<NewPasswordState> = state.asStateFlow()

    fun onPassword(password: String) = state.update { it.copy(password = password) }

    fun messageShown() = state.update { it.copy(feedback = it.feedback.copy(message = null)) }

    fun submit(): Job = viewModelScope.launch {
        val password = state.value.password
        if (password.length < MIN_PASSWORD) {
            state.update { it.copy(feedback = Feedback(errors = mapOf(Field.Password to "Use pelo menos $MIN_PASSWORD caracteres"))) }
            return@launch
        }
        state.update { it.copy(submitting = true, feedback = Feedback(), expired = false) }
        var expired = false
        val feedback = attempt {
            try {
                client.resetPassword(token, password)
            } catch (failure: ApiException) {
                if (failure.status != GONE) throw failure
                expired = true
            }
        }
        state.update { it.copy(submitting = false, feedback = feedback ?: Feedback(), saved = feedback == null && !expired, expired = expired) }
    }
}
