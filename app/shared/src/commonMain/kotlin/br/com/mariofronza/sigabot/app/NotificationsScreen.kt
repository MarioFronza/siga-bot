package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.api.NotificationKind
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.app.design.AgisIcons
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisSpinner
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.AgisTopBar
import br.com.mariofronza.sigabot.app.design.EmptyState
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.NotificationItem
import br.com.mariofronza.sigabot.app.design.ToastHost
import kotlinx.coroutines.flow.distinctUntilChanged

private const val PREFETCH_DISTANCE = 3

@Composable
fun NotificationsScreen(
    viewModel: NotificationsViewModel,
    onSignedOut: () -> Unit,
    onOpenTerm: (Term) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.error, retry = { viewModel.loadMore() })
    val list = rememberLazyListState()
    LaunchedEffect(list) {
        snapshotFlow {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - PREFETCH_DISTANCE
        }.distinctUntilChanged().collect { nearEnd -> if (nearEnd) viewModel.loadMore() }
    }
    Scaffold(
        snackbarHost = { ToastHost() },
        topBar = { AgisTopBar("Notificações") },
        bottomBar = bottomBar,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (state.items.isEmpty() && state.endReached) {
                EmptyState(AgisIcons.Inbox, "Nada por aqui ainda", "Notas novas e avisos dos administradores aparecem aqui.")
            } else {
                LazyColumn(
                    Modifier.align(Alignment.TopStart).widthIn(max = 720.dp).fillMaxSize(),
                    state = list,
                    contentPadding = PaddingValues(AgisSpace.lg),
                    verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
                ) {
                    items(state.items, key = { it.id }) { notification ->
                        val term = notification.term.takeIf { notification.kind == NotificationKind.GRADE_POSTED }
                        NotificationItem(
                            notification.message,
                            announcement = notification.kind == NotificationKind.ANNOUNCEMENT,
                            time = relativeTime(notification.createdAt),
                            term = term?.label,
                            onClick = term?.let { { onOpenTerm(it) } },
                        )
                    }
                    if (state.loading) item { LoadingMore() }
                }
            }
        }
    }
}

@Composable
private fun LoadingMore() {
    Row(
        Modifier.fillMaxWidth().padding(AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AgisSpinner(null, size = 16.dp, tint = AgisTheme.colors.textSecondary)
        Text("Carregando mais…", style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
    }
}
