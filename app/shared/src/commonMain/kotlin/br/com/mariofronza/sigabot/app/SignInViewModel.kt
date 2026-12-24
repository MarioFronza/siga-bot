package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.SigaBotClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

data class SignInState(
    val email: String = "",
    val password: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val signedIn: Boolean = false,
    val retryIn: Int? = null,
)

class SignInViewModel(
    private val client: SigaBotClient,
    private val preferences: DevicePreferences,
    private val push: Push = NoPush,
) : ViewModel() {
    private val state = MutableStateFlow(SignInState(email = preferences[LAST_EMAIL].orEmpty()))
    private var countdown: Job? = null
    val uiState: StateFlow<SignInState> = state.asStateFlow()

    fun onEmail(email: String) = state.update { it.copy(email = email) }

    fun onPassword(password: String) = state.update { it.copy(password = password) }

    fun messageShown() = state.update { it.copy(feedback = it.feedback.copy(message = null)) }

    fun submit(): Job = viewModelScope.launch {
        val form = state.value
        state.update { it.copy(submitting = true, feedback = Feedback()) }
        val feedback = attempt { push.login(client.signIn(Credentials(form.email.trim(), form.password)).userId) }
        if (feedback == null) {
            preferences[LAST_EMAIL] = form.email.trim()
            push.requestPermission()
        }
        state.update { it.copy(submitting = false, feedback = feedback ?: Feedback(), signedIn = feedback == null) }
        feedback?.retryAfter?.let(::block)
    }

    private fun block(duration: Duration) {
        countdown?.cancel()
        countdown = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            for (left in duration.inWholeSeconds.toInt() downTo 1) {
                state.update { it.copy(retryIn = left) }
                delay(1.seconds)
            }
            state.update { it.copy(retryIn = null) }
        }
    }
}
