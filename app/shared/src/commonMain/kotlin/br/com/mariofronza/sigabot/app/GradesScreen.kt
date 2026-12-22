package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.api.Enrollment
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.ToastHost
import br.com.mariofronza.sigabot.api.Term
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradesScreen(
    viewModel: GradesViewModel,
    onSignedOut: () -> Unit,
    onNotifications: () -> Unit,
    onSigaCredential: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.message)
    Scaffold(
        snackbarHost = { ToastHost() },
        topBar = {
            TopAppBar(
                title = { Text("Notas") },
                actions = {
                    NotificationsButton(onNotifications)
                    TextButton(onClick = onSigaCredential) { Text("Credencial Siga") }
                    TextButton(onClick = { viewModel.signOut() }) { Text("Sair") }
                },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                if (state.credentialRejected) item { CredentialBanner(onSigaCredential) }
                item { SyncLine(state.lastSyncedAt) }
                if (state.terms.isNotEmpty()) item { TermPicker(state.terms, state.selected, viewModel::select) }
                if (state.enrollments.isEmpty() && !state.loading) {
                    item { Text("Nenhuma nota ainda. Puxe para sincronizar com o Siga.") }
                }
                items(state.enrollments) { EnrollmentCard(it) }
            }
        }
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
private fun SyncLine(lastSyncedAt: Instant?) {
    Text(
        lastSyncedAt?.let { "Sincronizado em ${it.local()}" } ?: "Ainda não sincronizado",
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun TermPicker(terms: List<Term>, selected: Term?, onSelect: (Term) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(terms) { term ->
            FilterChip(
                selected = term == selected,
                onClick = { onSelect(term) },
                label = { Text("${term.year}/${term.term}") },
            )
        }
    }
}

@Composable
private fun EnrollmentCard(enrollment: Enrollment) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(enrollment.subject, style = MaterialTheme.typography.titleMedium)
            Text("${enrollment.classSection} · ${enrollment.result}", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Nota ${enrollment.finalGrade?.toString() ?: "—"}")
                Text("Faltas ${enrollment.absences}")
                Text("Frequência ${enrollment.attendancePercentage?.let { "$it%" } ?: "—"}")
            }
        }
    }
}

private fun Instant.local(): String {
    val time = toLocalDateTime(TimeZone.currentSystemDefault())
    fun two(value: Int) = value.toString().padStart(2, '0')
    return "${two(time.day)}/${two(time.month.ordinal + 1)}/${time.year} ${two(time.hour)}:${two(time.minute)}"
}
