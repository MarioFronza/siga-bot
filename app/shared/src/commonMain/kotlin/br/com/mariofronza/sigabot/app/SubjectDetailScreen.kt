package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.api.Assessment
import br.com.mariofronza.sigabot.api.Enrollment
import br.com.mariofronza.sigabot.app.design.AgisButton
import br.com.mariofronza.sigabot.app.design.AgisIcons
import br.com.mariofronza.sigabot.app.design.AgisRadius
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisSpinner
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.AgisTopBar
import br.com.mariofronza.sigabot.app.design.BadgeTone
import br.com.mariofronza.sigabot.app.design.ButtonStyle
import br.com.mariofronza.sigabot.app.design.EmptyState
import br.com.mariofronza.sigabot.app.design.ListDivider
import br.com.mariofronza.sigabot.app.design.ListGroup
import br.com.mariofronza.sigabot.app.design.SectionLabel
import br.com.mariofronza.sigabot.app.design.StatusBadge
import br.com.mariofronza.sigabot.app.design.ToastHost

@Composable
fun SubjectDetailScreen(viewModel: GradesViewModel, route: SubjectDetail, onBack: () -> Unit, onSignedOut: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    OnSessionExpired(state.sessionExpired, onSignedOut)
    LaunchedEffect(route) { if (state.selected != route.period) viewModel.select(route.period) }
    val enrollment = state.enrollment(route.period, route.subject, route.classSection)
    Scaffold(topBar = { AgisTopBar(route.subject, onBack) }, snackbarHost = { ToastHost() }) { padding ->
        if (enrollment != null) {
            SubjectDetailContent(enrollment, Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (state.loading || state.selected != route.period) {
                AgisSpinner("Carregando notas", tint = AgisTheme.colors.textSecondary)
            } else {
                EmptyState(AgisIcons.Alert, "Não foi possível abrir a matéria", state.message ?: "Ela não aparece nas suas notas deste período.") {
                    AgisButton("Tentar de novo", { viewModel.select(route.period) }, Modifier.padding(top = AgisSpace.sm), style = ButtonStyle.Secondary)
                }
            }
        }
    }
}

@Composable
internal fun SubjectDetailContent(enrollment: Enrollment, modifier: Modifier = Modifier) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(AgisSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        EnrollmentCard(enrollment)
        PartialAverage(enrollment.partialAverage)
        SectionLabel("Avaliações", Modifier.padding(top = AgisSpace.sm).semantics { heading() })
        if (enrollment.assessments.isEmpty()) {
            EmptyState(AgisIcons.Grades, "O professor ainda não lançou notas", "Elas aparecem aqui assim que saírem no SIGA.", Modifier.fillMaxWidth())
            return@Column
        }
        ListGroup {
            enrollment.assessments.forEachIndexed { index, assessment ->
                if (index > 0) ListDivider()
                AssessmentRow(assessment)
            }
        }
    }
}

@Composable
private fun PartialAverage(average: Double?) {
    Row(
        Modifier.fillMaxWidth().background(AgisTheme.colors.bgSurfaceAlt, RoundedCornerShape(AgisRadius.md))
            .semantics(mergeDescendants = true) { }.padding(AgisSpace.lg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Média parcial", Modifier.weight(1f), style = AgisTheme.type.label, color = AgisTheme.colors.textSecondary)
        Text(average?.let(::formatGrade) ?: "—", style = AgisTheme.type.title)
    }
}

@Composable
private fun AssessmentRow(assessment: Assessment) {
    val colors = AgisTheme.colors
    val grade = assessment.grade
    val date = assessment.date?.let(::formatDate)
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = describe(assessment) }
            .padding(horizontal = AgisSpace.lg, vertical = AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(assessment.name, style = AgisTheme.type.bodyStrong)
            listOfNotNull(assessment.code.takeIf { it.isNotBlank() }, date).takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString(" · "), style = AgisTheme.type.caption, color = colors.textSecondary)
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (grade == null) {
                StatusBadge("Pendente", BadgeTone.Info)
            } else {
                val color = when (assessment.versusClass) {
                    Versus.Above -> colors.success
                    Versus.Below -> colors.warning
                    Versus.Even, null -> colors.textPrimary
                }
                Text(formatGrade(grade), style = AgisTheme.type.heading, color = color)
            }
            assessment.classAverage?.let { Text("Turma ${formatGrade(it)}", style = AgisTheme.type.caption, color = colors.textSecondary) }
        }
    }
}

internal fun describe(assessment: Assessment): String {
    val name = assessment.code.takeIf { it.isNotBlank() }?.let { "${assessment.name} ($it)" } ?: assessment.name
    val heading = listOfNotNull(name, assessment.date?.let(::formatDate)).joinToString(", ")
    val grade = assessment.grade?.let { "Sua nota ${formatGrade(it)}" } ?: "Nota pendente"
    val versus = when (assessment.versusClass) {
        Versus.Above -> ", acima da turma"
        Versus.Below -> ", abaixo da turma"
        Versus.Even -> ", igual à turma"
        null -> ""
    }
    val average = assessment.classAverage?.let { ". Média da turma ${formatGrade(it)}$versus" }.orEmpty()
    return "$heading. $grade$average"
}
