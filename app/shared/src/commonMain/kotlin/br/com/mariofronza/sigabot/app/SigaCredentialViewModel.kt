package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.SigaCredential
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class SigaCredentialState(
    val cpf: String = "",
    val password: String = "",
    val feedback: Feedback = Feedback(),
    val submitting: Boolean = false,
    val saved: Boolean = false,
    val sessionExpired: Boolean = false,
)

class SigaCredentialViewModel(private val client: SigaBotClient) : ViewModel() {
    private val state = MutableStateFlow(SigaCredentialState())
    val uiState: StateFlow<SigaCredentialState> = state.asStateFlow()

    fun onCpf(cpf: String) = state.update { it.copy(cpf = cpf) }

    fun onPassword(password: String) = state.update { it.copy(password = password) }

    fun messageShown() = state.update { it.copy(feedback = it.feedback.copy(message = null)) }

    fun submit(): Job = viewModelScope.launch {
        val form = state.value
        state.update { it.copy(submitting = true, feedback = Feedback()) }
        val outcome = try {
            client.updateSigaCredential(SigaCredential(form.cpf.trim(), form.password))
            SigaCredentialState(saved = true)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: ApiException) {
            if (failure.status == 401) SigaCredentialState(sessionExpired = true)
            else SigaCredentialState(feedback = feedbackOf(failure).asSigaPassword())
        } catch (_: Exception) {
            SigaCredentialState(feedback = Feedback(message = CONNECTION_FAILED))
        }
        state.update {
            it.copy(submitting = false, feedback = outcome.feedback, saved = outcome.saved, sessionExpired = outcome.sessionExpired)
        }
    }
}

private fun Feedback.asSigaPassword(): Feedback =
    copy(errors = errors.mapKeys { (field, _) -> if (field == Field.Password) Field.SigaPassword else field })
