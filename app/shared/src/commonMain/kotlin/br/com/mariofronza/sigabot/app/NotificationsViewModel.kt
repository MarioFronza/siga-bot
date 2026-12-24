package br.com.mariofronza.sigabot.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.mariofronza.sigabot.api.Notification
import br.com.mariofronza.sigabot.api.SigaBotClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotificationsState(
    val items: List<Notification> = emptyList(),
    val loading: Boolean = false,
    val endReached: Boolean = false,
    val error: String? = null,
    val sessionExpired: Boolean = false,
)

class NotificationsViewModel(private val client: SigaBotClient) : ViewModel() {
    private val state = MutableStateFlow(NotificationsState())
    val uiState: StateFlow<NotificationsState> = state.asStateFlow()
    private var nextPage = 0
    private var running: Job? = null

    fun errorShown() = state.update { it.copy(error = null) }

    fun loadMore(): Job {
        running?.takeIf { it.isActive }?.let { return it }
        if (state.value.endReached) return Job().apply { complete() }
        state.update { it.copy(loading = true, error = null) }
        return viewModelScope.launch {
            val feedback = attempt(onExpired = { state.update { it.copy(sessionExpired = true) } }) {
                val page = client.notifications(page = nextPage)
                nextPage = page.page.number + 1
                state.update {
                    it.copy(items = it.items + page.content, endReached = nextPage >= page.page.totalPages)
                }
            }
            state.update { it.copy(loading = false, error = feedback?.message) }
        }.also { running = it }
    }
}
