package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import br.com.mariofronza.sigabot.api.Notification
import br.com.mariofronza.sigabot.app.design.AgisPageHeader
import br.com.mariofronza.sigabot.app.design.AgisRadius
import br.com.mariofronza.sigabot.app.design.ListDivider
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.NotificationIcon
import br.com.mariofronza.sigabot.app.design.PageFrame
import br.com.mariofronza.sigabot.app.design.PageWidth
import br.com.mariofronza.sigabot.app.design.SectionLabel
import br.com.mariofronza.sigabot.app.design.WindowWidth
import br.com.mariofronza.sigabot.app.design.handCursor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
    if (LocalWindowWidth.current >= WindowWidth.Expanded) {
        WideNotifications(state, list, onOpenTerm)
        return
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
private fun WideNotifications(state: NotificationsState, list: LazyListState, onOpenTerm: (Term) -> Unit) {
    PageFrame(PageWidth.Data) {
        Scaffold(snackbarHost = { ToastHost() }, topBar = { AgisPageHeader("Notificações") }) { padding ->
            if (state.items.isEmpty() && state.endReached) {
                Box(
                    Modifier.padding(padding).fillMaxWidth().clip(RoundedCornerShape(AgisRadius.md)).background(AgisTheme.colors.bgSurface)
                        .padding(vertical = AgisSpace.xxl),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(AgisIcons.Inbox, "Nada por aqui ainda", "Notas novas e avisos dos administradores aparecem aqui.")
                }
                return@Scaffold
            }
            LazyColumn(Modifier.fillMaxSize().padding(padding), state = list, contentPadding = PaddingValues(bottom = AgisSpace.xl)) {
                state.items.groupBy { dayLabel(it.createdAt) }.entries.forEachIndexed { group, (day, notifications) ->
                    item(key = "day-$day") {
                        SectionLabel(day, Modifier.padding(top = if (group == 0) 0.dp else AgisSpace.xl, bottom = AgisSpace.sm).semantics { heading() })
                    }
                    itemsIndexed(notifications, key = { _, notification -> notification.id }) { index, notification ->
                        NotificationLine(notification, first = index == 0, last = index == notifications.lastIndex, onOpenTerm)
                    }
                }
                if (state.loading) item { LoadingMore() }
            }
        }
    }
}

@Composable
private fun NotificationLine(notification: Notification, first: Boolean, last: Boolean, onOpenTerm: (Term) -> Unit) {
    val colors = AgisTheme.colors
    val announcement = notification.kind == NotificationKind.ANNOUNCEMENT
    val term = notification.term.takeUnless { announcement }
    val top = if (first) AgisRadius.md else 0.dp
    val bottom = if (last) AgisRadius.md else 0.dp
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(top, top, bottom, bottom)).background(colors.bgSurface)) {
        if (!first) ListDivider()
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .then(if (term != null) Modifier.handCursor().clickable(role = Role.Button) { onOpenTerm(term) } else Modifier)
                .semantics(mergeDescendants = true) { }
                .padding(horizontal = AgisSpace.lg, vertical = AgisSpace.md),
            horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NotificationIcon(announcement, 32.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(notification.message, style = AgisTheme.type.body)
                Text(term?.let { "Período ${it.label}" } ?: "Aviso", style = AgisTheme.type.caption, color = colors.textSecondary)
            }
            Text(clockTime(notification.createdAt), style = AgisTheme.type.caption, color = colors.textSecondary)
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
