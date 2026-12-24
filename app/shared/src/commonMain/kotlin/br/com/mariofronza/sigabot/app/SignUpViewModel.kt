package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.SigaCredential
import br.com.mariofronza.sigabot.api.SignUpRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignUpState(
    val email: String = "",
    val password: String = "",
    val cpf: String = "",
    val sigaPassword: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val signedIn: Boolean = false,
)

class SignUpViewModel(
    private val client: SigaBotClient,
    private val preferences: DevicePreferences,
    private val push: Push = NoPush,
) : ViewModel() {
    private val state = MutableStateFlow(SignUpState())
    val uiState: StateFlow<SignUpState> = state.asStateFlow()

    fun onEmail(email: String) = state.update { it.copy(email = email) }

    fun onPassword(password: String) = state.update { it.copy(password = password) }

    fun onCpf(cpf: String) = state.update { it.copy(cpf = cpf) }

    fun onSigaPassword(sigaPassword: String) = state.update { it.copy(sigaPassword = sigaPassword) }

    fun messageShown() = state.update { it.copy(feedback = it.feedback.copy(message = null)) }

    fun submit(): Job = viewModelScope.launch {
        val form = state.value
        val email = form.email.trim()
        state.update { it.copy(submitting = true, feedback = Feedback()) }
        val feedback = attempt {
            client.signUp(SignUpRequest(email, form.password, SigaCredential(form.cpf.trim(), form.sigaPassword)))
            push.login(client.signIn(Credentials(email, form.password)).userId)
        }
        if (feedback == null) {
            preferences[LAST_EMAIL] = email
            push.requestPermission()
        }
        state.update { it.copy(submitting = false, feedback = feedback ?: Feedback(), signedIn = feedback == null) }
    }
}
