package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.SigaBotClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeState(val serverUrl: String, val signedOut: Boolean = false)

class HomeViewModel(private val client: SigaBotClient, serverUrl: String) : ViewModel() {
    private val state = MutableStateFlow(HomeState(serverUrl))
    val uiState: StateFlow<HomeState> = state.asStateFlow()

    fun signOut(): Job = viewModelScope.launch {
        attempt { client.signOut() }
        state.update { it.copy(signedOut = true) }
    }
}
