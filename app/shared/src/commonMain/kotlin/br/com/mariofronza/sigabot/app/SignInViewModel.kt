package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.api.SigaBotClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignInState(
    val email: String = "",
    val password: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val signedIn: Boolean = false,
)

class SignInViewModel(private val client: SigaBotClient, private val push: Push = NoPush) : ViewModel() {
    private val state = MutableStateFlow(SignInState())
    val uiState: StateFlow<SignInState> = state.asStateFlow()

    fun onEmail(email: String) = state.update { it.copy(email = email) }

    fun onPassword(password: String) = state.update { it.copy(password = password) }

    fun submit(): Job = viewModelScope.launch {
        val form = state.value
        state.update { it.copy(submitting = true, feedback = Feedback()) }
        val feedback = attempt { push.login(client.signIn(Credentials(form.email.trim(), form.password)).userId) }
        if (feedback == null) push.requestPermission()
        state.update { it.copy(submitting = false, feedback = feedback ?: Feedback(), signedIn = feedback == null) }
    }
}
