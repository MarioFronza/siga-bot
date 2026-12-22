package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import br.com.mariofronza.sigabot.api.Notification
import br.com.mariofronza.sigabot.api.NotificationKind
import br.com.mariofronza.sigabot.app.design.ToastHost
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.serialization.Serializable

@Serializable
data object Notifications

private const val PREFETCH_DISTANCE = 3

fun NavGraphBuilder.notifications(graph: AppGraph, navController: NavHostController, onSignedOut: () -> Unit) {
    composable<Notifications> {
        NotificationsScreen(viewModel { NotificationsViewModel(graph.client) }, onBack = { navController.popBackStack() }, onSignedOut)
    }
}

@Composable
fun NotificationsButton(onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text("Notificações") }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel, onBack: () -> Unit, onSignedOut: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnSessionExpired(state.sessionExpired, onSignedOut)
    val list = rememberLazyListState()
    LaunchedEffect(list) {
        snapshotFlow {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - PREFETCH_DISTANCE
        }.distinctUntilChanged().collect { nearEnd -> if (nearEnd) viewModel.loadMore() }
    }
    Scaffold(
        snackbarHost = { ToastHost() },
        topBar = {
            TopAppBar(
                title = { Text("Notificações") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Voltar") } },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.items.isEmpty() && state.endReached ->
                    Text("Nenhuma notificação ainda", Modifier.align(Alignment.Center))
                state.items.isEmpty() && state.error != null -> Retry(state.error, viewModel, Modifier.align(Alignment.Center))
                else -> LazyColumn(
                    state = list,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { NotificationCard(it) }
                    if (state.loading) item { CircularProgressIndicator(Modifier.padding(16.dp)) }
                    state.error?.let { error -> item { Retry(error, viewModel) } }
                }
            }
        }
    }
}

@Composable
private fun Retry(error: String?, viewModel: NotificationsViewModel, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
        TextButton(onClick = { viewModel.loadMore() }) { Text("Tentar novamente") }
    }
}

@Composable
private fun NotificationCard(notification: Notification) {
    val colors = MaterialTheme.colorScheme
    val container = when (notification.kind) {
        NotificationKind.GRADE_POSTED -> colors.primaryContainer
        NotificationKind.ANNOUNCEMENT -> colors.tertiaryContainer
    }
    Card(colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(labelOf(notification.kind), style = MaterialTheme.typography.labelLarge)
            Text(notification.message, style = MaterialTheme.typography.bodyLarge)
            Text(formatDate(notification.createdAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}
