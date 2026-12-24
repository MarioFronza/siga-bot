package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.SyncRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileState(
    val fullName: String = "",
    val email: String = "",
    val message: String? = null,
    val signedOut: Boolean = false,
    val sessionExpired: Boolean = false,
    val notice: String? = null,
    val deleting: Boolean = false,
    val deleteFeedback: Feedback = Feedback(),
)

class ProfileViewModel(private val client: SigaBotClient, private val push: Push = NoPush) : ViewModel() {
    private val state = MutableStateFlow(ProfileState())
    val uiState: StateFlow<ProfileState> = state.asStateFlow()

    fun messageShown() = state.update { it.copy(message = null) }

    fun noticeShown() = state.update { it.copy(notice = null) }

    fun load(): Job = viewModelScope.launch {
        val feedback = attempt(onExpired = { state.update { it.copy(sessionExpired = true) } }) {
            val user = client.me()
            state.update { it.copy(fullName = user.fullName, email = user.email) }
        }
        state.update { it.copy(message = feedback?.message) }
    }

    fun syncAll(): Job = viewModelScope.launch {
        state.update { it.copy(message = null) }
        val feedback = attempt(onExpired = { state.update { it.copy(sessionExpired = true) } }) {
            client.requestSync(SyncRequest.everything())
            state.update { it.copy(notice = "Buscando todos os períodos no SIGA") }
        }
        state.update { it.copy(message = feedback?.message) }
    }

    fun deleteAccount(password: String): Job = viewModelScope.launch {
        state.update { it.copy(deleting = true, deleteFeedback = Feedback()) }
        val feedback = attempt(onExpired = { state.update { it.copy(sessionExpired = true) } }) {
            client.deleteMe(password)
            push.logout()
            state.update { it.copy(signedOut = true) }
        }
        state.update { it.copy(deleting = false, deleteFeedback = feedback ?: Feedback()) }
    }

    fun signOut(): Job = viewModelScope.launch {
        attempt { client.signOut() }
        push.logout()
        state.update { it.copy(signedOut = true) }
    }
}
