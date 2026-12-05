package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HomeState(val serverUrl: String)

class HomeViewModel(serverUrl: String) : ViewModel() {
    private val state = MutableStateFlow(HomeState(serverUrl))
    val uiState: StateFlow<HomeState> = state.asStateFlow()
}
