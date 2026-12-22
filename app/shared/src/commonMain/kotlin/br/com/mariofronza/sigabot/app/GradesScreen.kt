package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import br.com.mariofronza.sigabot.app.design.StatusBadge
import br.com.mariofronza.sigabot.app.design.ToastHost
import kotlin.time.Instant

private const val MIN_ATTENDANCE = 75.0

@Composable
fun GradesScreen(
    viewModel: GradesViewModel,
    onSignedOut: () -> Unit,
    onSigaCredential: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.message)
    Scaffold(
        snackbarHost = { ToastHost() },
        topBar = { HomeHeader(state.firstName, state.refreshing, onSync = { viewModel.refresh() }) },
        bottomBar = bottomBar,
    ) { padding ->
        if (state.firstAccess) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(AgisIcons.Sync, "Vamos buscar suas notas", "Nada do SIGA ainda. A primeira busca pode levar até um minuto.") {
                    AgisButton("Buscar notas no SIGA", { viewModel.refresh() }, Modifier.padding(top = AgisSpace.sm), loading = state.refreshing)
                }
            }
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(AgisSpace.lg),
            verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
        ) {
            if (state.credentialRejected) item { CredentialBanner(onSigaCredential) }
            state.selected?.let { term -> item { Summary(term, state) } }
            if (state.terms.size > 1) item { TermPicker(state.terms, state.selected, viewModel::select) }
            items(state.enrollments, key = { it.subject + it.classSection }) { EnrollmentCard(it) }
        }
    }
}

@Composable
private fun HomeHeader(firstName: String, syncing: Boolean, onSync: () -> Unit) {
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
        AgisIconButton(AgisIcons.Sync, "Sincronizar notas", onSync, loading = syncing)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Summary(term: Term, state: GradesState) {
    val colors = AgisTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.bgSurfaceAlt, RoundedCornerShape(AgisRadius.lg)).padding(AgisSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.sm),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Média do período", style = AgisTheme.type.caption, color = colors.textSecondary)
            Text(term.label, style = AgisTheme.type.label)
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
private fun EnrollmentCard(enrollment: Enrollment) {
    val colors = AgisTheme.colors
    val standing = standingOf(enrollment.result)
    val gradeColor = when (standing) {
        Standing.Passed -> colors.success
        Standing.Failed -> colors.danger
        Standing.InProgress -> colors.warning
        Standing.Other -> colors.textPrimary
    }
    Column(
        Modifier.fillMaxWidth().background(colors.bgSurface, RoundedCornerShape(AgisRadius.md))
            .semantics(mergeDescendants = true) { }.padding(AgisSpace.lg),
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
private fun CredentialBanner(onUpdate: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "O Siga recusou sua senha e paramos de sincronizar suas notas.",
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Button(onClick = onUpdate) { Text("Atualizar credencial") }
        }
    }
}

@Composable
private fun TermPicker(terms: List<Term>, selected: Term?, onSelect: (Term) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(terms) { term ->
            FilterChip(selected = term == selected, onClick = { onSelect(term) }, label = { Text(term.label) })
        }
    }
}
