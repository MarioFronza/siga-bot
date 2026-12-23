package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.key
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import br.com.mariofronza.sigabot.app.design.ButtonStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.api.Enrollment
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.app.design.AgisBanner
import br.com.mariofronza.sigabot.app.design.AgisButton
import br.com.mariofronza.sigabot.app.design.AgisIconButton
import br.com.mariofronza.sigabot.app.design.AgisIcons
import br.com.mariofronza.sigabot.app.design.AgisRadius
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.Avatar
import br.com.mariofronza.sigabot.app.design.BadgeTone
import br.com.mariofronza.sigabot.app.design.EmptyState
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.LocalToast
import br.com.mariofronza.sigabot.app.design.StatusBadge
import br.com.mariofronza.sigabot.app.design.ToastHost
import br.com.mariofronza.sigabot.app.design.handCursor
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.WindowWidth
import br.com.mariofronza.sigabot.app.design.Tone
import br.com.mariofronza.sigabot.app.design.TouchTarget
import kotlinx.coroutines.awaitCancellation
import kotlin.time.Instant

private const val MIN_ATTENDANCE = 75.0

@Composable
fun GradesScreen(
    viewModel: GradesViewModel,
    onSignedOut: () -> Unit,
    onSigaCredential: () -> Unit,
    onOpenSubject: (SubjectDetail) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    val expanded = LocalWindowWidth.current == WindowWidth.Expanded
    LaunchedEffect(Unit) { viewModel.open() }
    LaunchedEffect(expanded, state.focused) {
        val focused = state.focused ?: return@LaunchedEffect
        if (!expanded) {
            viewModel.focus(null)
            onOpenSubject(focused)
        }
    }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = expanded && state.focused != null) { viewModel.focus(null) }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.message, retry = { if (state.failure != null) viewModel.refresh() else viewModel.load() })
    SyncToasts(state)
    Scaffold(
        snackbarHost = { ToastHost() },
        topBar = { HomeHeader(state.firstName, state.refreshing, enabled = !state.credentialRejected, onSync = { viewModel.refresh() }) },
        bottomBar = bottomBar,
    ) { padding ->
        if (state.firstAccess) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(AgisIcons.Sync, "Vamos buscar suas notas", "Nada do SIGA ainda. A primeira busca pode levar até um minuto.") {
                    AgisButton(
                        "Buscar notas no SIGA",
                        { viewModel.refresh() },
                        Modifier.padding(top = AgisSpace.sm),
                        loading = state.refreshing,
                        enabled = !state.credentialRejected,
                    )
                }
            }
            return@Scaffold
        }
        Row(Modifier.fillMaxSize().padding(padding)) {
        LazyVerticalGrid(
            GridCells.Adaptive(360.dp),
            Modifier.weight(if (expanded) 2f else 1f).fillMaxHeight(),
            contentPadding = PaddingValues(AgisSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
            horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        ) {
            if (state.credentialRejected) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AgisBanner(
                        "O SIGA recusou sua senha",
                        "A sincronização está pausada até você atualizar. Suas notas salvas continuam aqui.",
                        "Atualizar senha",
                        onSigaCredential,
                    )
                }
            }
            state.selected?.let { term -> item(span = { GridItemSpan(maxLineSpan) }) { Summary(term, state, onPickTerm = { picking = true }) } }
            items(state.enrollments, key = { it.subject + it.classSection }) { enrollment ->
                val route = state.selected?.let { term -> SubjectDetail(term.year, term.term, enrollment.subject, enrollment.classSection) }
                EnrollmentCard(
                    enrollment,
                    Modifier.alpha(if (state.refreshing) 0.5f else 1f),
                    onClick = route?.let { { if (expanded) viewModel.focus(it) else onOpenSubject(it) } },
                    selected = expanded && route != null && route == state.focused,
                )
            }
        }
        if (expanded) SubjectPane(state.focused, state.focusedEnrollment, onClose = { viewModel.focus(null) }, Modifier.weight(3f))
        }
    }
    if (picking) {
        TermSheet(
            state.terms,
            state.selected,
            onSelect = { viewModel.select(it); picking = false },
            onSyncAll = { viewModel.refresh(everyTerm = true); picking = false },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun SyncToasts(state: GradesState) {
    val toasts = LocalToast.current
    LaunchedEffect(state.refreshing) {
        if (!state.refreshing) return@LaunchedEffect
        val target = state.syncingTerm?.label ?: "todos os períodos"
        val toast = toasts.show("Buscando $target no SIGA", Tone.Info, progress = true)
        try {
            awaitCancellation()
        } finally {
            toasts.dismiss(toast)
        }
    }
    LaunchedEffect(state.syncsFinished) {
        if (state.syncsFinished > 0) toasts.show("Notas atualizadas", Tone.Success)
    }
}

@Composable
private fun HomeHeader(firstName: String, syncing: Boolean, enabled: Boolean, onSync: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = AgisSpace.lg, end = AgisSpace.lg, top = AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(firstName)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { heading() }) {
            if (firstName.isEmpty()) {
                Text("Oi!", style = AgisTheme.type.title)
            } else {
                Text("Oi,", style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
                Text(firstName, style = AgisTheme.type.title)
            }
        }
        AgisIconButton(AgisIcons.Sync, "Sincronizar notas", onSync, loading = syncing, enabled = enabled)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Summary(term: Term, state: GradesState, onPickTerm: () -> Unit) {
    val colors = AgisTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.bgSurfaceAlt, RoundedCornerShape(AgisRadius.lg)).padding(AgisSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.sm),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Média do período", style = AgisTheme.type.caption, color = colors.textSecondary)
            TermChip(term, onPickTerm)
        }
        Text(state.average?.let(::formatGrade) ?: "—", style = AgisTheme.type.display)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm), verticalArrangement = Arrangement.spacedBy(AgisSpace.sm)) {
            state.standings[Standing.Passed]?.let { StatusBadge(count(it, "aprovada", "aprovadas"), BadgeTone.Success) }
            state.standings[Standing.Failed]?.let { StatusBadge(count(it, "reprovada", "reprovadas"), BadgeTone.Danger) }
            state.standings[Standing.InProgress]?.let { StatusBadge("$it cursando", BadgeTone.Warning) }
        }
        Text(updated(state.lastSyncedAt), style = AgisTheme.type.caption, color = colors.textSecondary)
    }
}

@Composable
private fun SubjectPane(focused: SubjectDetail?, enrollment: Enrollment?, onClose: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxHeight(), contentAlignment = if (enrollment == null) Alignment.Center else Alignment.TopCenter) {
        if (enrollment == null) {
            EmptyState(AgisIcons.Grades, "Escolha uma matéria para ver as avaliações", "Ela abre aqui, ao lado da lista.")
        } else {
            Column(Modifier.widthIn(max = 640.dp).fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = AgisSpace.lg, end = AgisSpace.sm, top = AgisSpace.sm),
                    horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(enrollment.subject, style = AgisTheme.type.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).semantics { heading() })
                    AgisIconButton(AgisIcons.Close, "Fechar ${enrollment.subject}", onClose)
                }
                key(focused) { SubjectDetailContent(enrollment, Modifier.weight(1f)) }
            }
        }
    }
}

private fun count(amount: Int, one: String, many: String) = "$amount ${if (amount == 1) one else many}"

private fun updated(lastSyncedAt: Instant?): String {
    val time = lastSyncedAt?.let(::relativeTime) ?: return "Ainda não sincronizado"
    return if (time.first().isDigit()) "Atualizado em $time" else "Atualizado $time"
}

val Term.label: String get() = "$year/$term"

private val Standing.tone: BadgeTone
    get() = when (this) {
        Standing.Passed -> BadgeTone.Success
        Standing.Failed -> BadgeTone.Danger
        Standing.InProgress -> BadgeTone.Warning
        Standing.Other -> BadgeTone.Info
    }

@Composable
internal fun EnrollmentCard(enrollment: Enrollment, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, selected: Boolean = false) {
    val colors = AgisTheme.colors
    val standing = standingOf(enrollment.result)
    val gradeColor = when (standing) {
        Standing.Passed -> colors.success
        Standing.Failed -> colors.danger
        Standing.InProgress -> colors.warning
        Standing.Other -> colors.textPrimary
    }
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(AgisRadius.md)).background(colors.bgSurface)
            .then(if (selected) Modifier.border(2.dp, colors.accent, RoundedCornerShape(AgisRadius.md)) else Modifier)
            .then(if (onClick != null) Modifier.handCursor().clickable(onClickLabel = "ver avaliações", role = Role.Button, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { if (selected) this.selected = true }.padding(AgisSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(AgisSpace.md)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AgisSpace.sm)) {
                Text(enrollment.subject, style = AgisTheme.type.bodyStrong)
                Text("${enrollment.classSection} · ${enrollment.courseLoad}h", style = AgisTheme.type.caption, color = colors.textSecondary)
                StatusBadge(enrollment.result, standing.tone)
            }
            Text(
                enrollment.finalGrade?.let(::formatGrade) ?: "—",
                style = AgisTheme.type.display.copy(fontSize = 32.sp, lineHeight = 40.sp),
                color = gradeColor,
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Faltas", "${enrollment.absences}")
            val attendance = enrollment.attendancePercentage
            Stat("Frequência", attendance?.let { formatGrade(it).removeSuffix(",0") + "%" } ?: "—", bad = attendance != null && attendance < MIN_ATTENDANCE)
            Stat("Carga horária", "${enrollment.courseLoad}h")
        }
    }
}

@Composable
private fun Stat(label: String, value: String, bad: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
        Text(value, style = AgisTheme.type.label, color = if (bad) AgisTheme.colors.danger else Color.Unspecified)
    }
}

@Composable
private fun TermChip(term: Term, onClick: () -> Unit) {
    Box(
        Modifier
            .clearAndSetSemantics {
                contentDescription = "Período ${term.label}, alterar"
                role = Role.Button
                onClick { onClick(); true }
            }
            .heightIn(min = TouchTarget).handCursor().clickable(interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.background(AgisTheme.colors.bgElevated, CircleShape).height(32.dp).padding(start = AgisSpace.md, end = AgisSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(AgisSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(term.label, style = AgisTheme.type.label)
            Icon(AgisIcons.ChevronDown, null, Modifier.size(16.dp))
        }
    }
}

/** Bottom sheet on phones; a dialog on larger windows, where Material 3 swaps sheets for dialogs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TermSheet(terms: List<Term>, selected: Term?, onSelect: (Term) -> Unit, onSyncAll: () -> Unit, onDismiss: () -> Unit) {
    val colors = AgisTheme.colors
    if (LocalWindowWidth.current != WindowWidth.Compact) {
        Dialog(onDismissRequest = onDismiss) {
            Box(Modifier.widthIn(max = 400.dp).fillMaxWidth().background(colors.bgSurfaceAlt, RoundedCornerShape(AgisRadius.lg)).padding(vertical = AgisSpace.lg)) {
                TermList(terms, selected, onSelect, onSyncAll)
            }
        }
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.bgSurfaceAlt,
        contentColor = colors.textPrimary,
        scrimColor = colors.scrim,
        shape = RoundedCornerShape(topStart = AgisRadius.lg, topEnd = AgisRadius.lg),
        dragHandle = { Box(Modifier.padding(top = AgisSpace.md, bottom = AgisSpace.sm).size(48.dp, 5.dp).background(colors.border, CircleShape)) },
    ) {
        TermList(terms, selected, onSelect, onSyncAll, Modifier.padding(bottom = AgisSpace.xl))
    }
}

@Composable
private fun TermList(terms: List<Term>, selected: Term?, onSelect: (Term) -> Unit, onSyncAll: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AgisTheme.colors
    Column(
        modifier.padding(horizontal = AgisSpace.lg).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.sm),
    ) {
        Text("Período", style = AgisTheme.type.heading, modifier = Modifier.padding(bottom = AgisSpace.xs).semantics { heading() })
        terms.forEach { term ->
            val on = term == selected
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(AgisRadius.sm))
                    .background(if (on) colors.accentContainer else Color.Transparent)
                    .handCursor().selectable(selected = on, role = Role.RadioButton, onClick = { onSelect(term) })
                    .padding(horizontal = AgisSpace.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(term.label, style = AgisTheme.type.bodyStrong, color = if (on) colors.textPrimary else colors.textSecondary, modifier = Modifier.weight(1f))
                if (on) Icon(AgisIcons.Check, null, tint = colors.accent)
            }
        }
        AgisButton("Sincronizar todos os períodos", onSyncAll, Modifier.padding(top = AgisSpace.sm), style = ButtonStyle.Secondary, icon = AgisIcons.Sync)
    }
}
