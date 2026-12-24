package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.com.mariofronza.sigabot.api.Enrollment
import br.com.mariofronza.sigabot.app.design.AgisIconButton
import br.com.mariofronza.sigabot.app.design.AgisIcons
import br.com.mariofronza.sigabot.app.design.AgisPageHeader
import br.com.mariofronza.sigabot.app.design.AgisRadius
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisSpinner
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.EmptyState
import br.com.mariofronza.sigabot.app.design.ListDivider
import br.com.mariofronza.sigabot.app.design.PageFrame
import br.com.mariofronza.sigabot.app.design.PageWidth
import br.com.mariofronza.sigabot.app.design.SectionLabel
import br.com.mariofronza.sigabot.app.design.StatTile
import br.com.mariofronza.sigabot.app.design.StatusBadge
import br.com.mariofronza.sigabot.app.design.ToastHost
import br.com.mariofronza.sigabot.app.design.handCursor

private val PARTIAL = 56.dp
private val FINAL = 56.dp
private val ATTENDANCE = 80.dp
private val STANDING = 120.dp

@Composable
internal fun WideGrades(
    state: GradesState,
    large: Boolean,
    onSync: () -> Unit,
    onPickTerm: () -> Unit,
    onOpen: (SubjectDetail) -> Unit,
    onSigaCredential: () -> Unit,
) {
    PageFrame(PageWidth.Data) {
        Scaffold(snackbarHost = { ToastHost() }, topBar = { GradesHeader(state, onSync, onPickTerm) }) { padding ->
            if (state.firstAccess) {
                FirstAccess(state, Modifier.fillMaxSize().padding(padding), onFetch = onSync)
                return@Scaffold
            }
            Column(
                Modifier.fillMaxSize().padding(padding).padding(bottom = AgisSpace.xl),
                verticalArrangement = Arrangement.spacedBy(AgisSpace.lg),
            ) {
                if (state.credentialRejected) CredentialBanner(onSigaCredential)
                KpiRow(state)
                if (state.enrollments.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        if (state.loading) AgisSpinner("Carregando notas", tint = AgisTheme.colors.textSecondary)
                        else EmptyState(AgisIcons.Grades, "Nenhuma matéria neste período", "Escolha outro período ou sincronize com o SIGA.")
                    }
                    return@Column
                }
                if (!large) {
                    SubjectTable(state, null, onOpen, Modifier.fillMaxWidth().weight(1f, fill = false))
                    return@Column
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(AgisSpace.xl)) {
                    SubjectTable(state, state.shown, onOpen, Modifier.weight(3f), followFocus = true)
                    state.shown?.let { SubjectPanel(it, Modifier.weight(2f)) }
                }
            }
        }
    }
}

@Composable
private fun GradesHeader(state: GradesState, onSync: () -> Unit, onPickTerm: () -> Unit) {
    AgisPageHeader("Notas") {
        Text(updated(state.lastSyncedAt), style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
        state.selected?.let { TermChip(it, onPickTerm) }
        AgisIconButton(AgisIcons.Sync, "Sincronizar notas", onSync, loading = state.refreshing, enabled = !state.credentialRejected)
    }
}

@Composable
private fun KpiRow(state: GradesState) {
    val attendance = state.attendance
    val passed = state.standings[Standing.Passed] ?: 0
    val failed = state.standings[Standing.Failed] ?: 0
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(AgisSpace.md)) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        StatTile(
            "Média do período",
            state.average?.let(::formatGrade) ?: "—",
            tile,
            caption = if (passed + failed == 0) "Sem médias finais ainda" else listOf(count(passed, "aprovada", "aprovadas"), count(failed, "reprovada", "reprovadas")).joinToString(" · "),
        )
        StatTile("Média parcial", state.partialAverage?.let(::formatGrade) ?: "—", tile, caption = "Nas avaliações lançadas")
        StatTile(
            "Frequência média",
            attendance?.let(::formatAttendance) ?: "—",
            tile,
            caption = "Mínimo de 75%",
            valueColor = if (lowAttendance(attendance)) AgisTheme.colors.danger else Color.Unspecified,
        )
        StatTile("Matérias cursando", "${state.standings[Standing.InProgress] ?: 0}", tile, caption = "de ${state.enrollments.size} no período")
    }
}

@Composable
private fun SubjectTable(state: GradesState, selected: Enrollment?, onOpen: (SubjectDetail) -> Unit, modifier: Modifier, followFocus: Boolean = false) {
    val focusManager = LocalFocusManager.current
    Column(modifier.clip(RoundedCornerShape(AgisRadius.md)).background(AgisTheme.colors.bgSurface)) {
        Row(
            Modifier.fillMaxWidth().height(40.dp).padding(horizontal = AgisSpace.lg),
            horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Matéria", Modifier.weight(1f))
            SectionLabel("Parcial", Modifier.width(PARTIAL), TextAlign.End)
            SectionLabel("Final", Modifier.width(FINAL), TextAlign.End)
            SectionLabel("Frequência", Modifier.width(ATTENDANCE), TextAlign.End)
            SectionLabel("Situação", Modifier.width(STANDING))
        }
        ListDivider()
        LazyColumn(
            Modifier.selectableGroup().onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down)
                    Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up)
                    else -> false
                }
            },
        ) {
            itemsIndexed(state.enrollments, key = { _, enrollment -> enrollment.subject + enrollment.classSection }) { index, enrollment ->
                if (index > 0) ListDivider()
                SubjectRow(enrollment, enrollment == selected, state.route(enrollment)?.let { { onOpen(it) } }, followFocus)
            }
        }
    }
}

@Composable
private fun SubjectRow(enrollment: Enrollment, selected: Boolean, onClick: (() -> Unit)?, followFocus: Boolean) {
    val colors = AgisTheme.colors
    val standing = standingOf(enrollment.result)
    val attendance = enrollment.attendancePercentage
    val finalColor = when (standing) {
        Standing.Passed -> colors.success
        Standing.Failed -> colors.danger
        Standing.InProgress, Standing.Other -> colors.textPrimary
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).background(if (selected) colors.accentContainer else Color.Transparent)
            .then(
                if (onClick == null) Modifier
                else Modifier.onFocusChanged { if (it.isFocused && followFocus) onClick() }.handCursor().selectable(selected, onClick = onClick),
            )
            .padding(horizontal = AgisSpace.lg, vertical = AgisSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(enrollment.subject, style = AgisTheme.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Turma ${enrollment.classSection} · ${enrollment.courseLoad}h", style = AgisTheme.type.caption, color = colors.textSecondary, maxLines = 1)
        }
        Cell(enrollment.partialAverage?.let(::formatGrade), PARTIAL)
        Cell(enrollment.finalGrade?.let(::formatGrade), FINAL, finalColor)
        Cell(attendance?.let(::formatAttendance), ATTENDANCE, if (lowAttendance(attendance)) colors.danger else colors.textPrimary)
        Box(Modifier.width(STANDING)) { StatusBadge(enrollment.result, standing.tone) }
    }
}

@Composable
private fun Cell(value: String?, width: Dp, color: Color = AgisTheme.colors.textPrimary) {
    Text(
        value ?: "—",
        style = AgisTheme.type.bodyStrong,
        color = if (value == null) AgisTheme.colors.textSecondary else color,
        textAlign = TextAlign.End,
        modifier = Modifier.width(width),
    )
}
