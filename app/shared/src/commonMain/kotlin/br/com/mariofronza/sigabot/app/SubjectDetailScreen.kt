package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import br.com.mariofronza.sigabot.app.design.BackButton
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.PageFrame
import br.com.mariofronza.sigabot.app.design.PageWidth
import br.com.mariofronza.sigabot.app.design.WindowWidth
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
    if (LocalWindowWidth.current >= WindowWidth.Expanded) {
        PageFrame(PageWidth.Reading) {
            Scaffold(snackbarHost = { ToastHost() }) { padding ->
                val modifier = Modifier.fillMaxSize().padding(padding).padding(vertical = AgisSpace.xl)
                if (enrollment != null) SubjectPanel(enrollment, modifier, onBack)
                else MissingSubject(state, route, modifier, retry = { viewModel.select(route.period) })
            }
        }
        return
    }
    Scaffold(topBar = { AgisTopBar(route.subject, onBack) }, snackbarHost = { ToastHost() }) { padding ->
        if (enrollment != null) SubjectDetailContent(enrollment, Modifier.fillMaxSize().padding(padding))
        else MissingSubject(state, route, Modifier.fillMaxSize().padding(padding), retry = { viewModel.select(route.period) })
    }
}

@Composable
private fun MissingSubject(state: GradesState, route: SubjectDetail, modifier: Modifier, retry: () -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (state.loading || state.selected != route.period) {
            AgisSpinner("Carregando notas", tint = AgisTheme.colors.textSecondary)
        } else {
            EmptyState(AgisIcons.Alert, "Não foi possível abrir a matéria", state.message ?: "Ela não aparece nas suas notas deste período.") {
                AgisButton("Tentar de novo", retry, Modifier.padding(top = AgisSpace.sm), style = ButtonStyle.Secondary)
            }
        }
    }
}

@Composable
internal fun SubjectPanel(enrollment: Enrollment, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null) {
    val colors = AgisTheme.colors
    Box(modifier) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(AgisRadius.md)).background(colors.bgSurface)) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (onBack == null) AgisSpace.lg else AgisSpace.sm, end = AgisSpace.lg, top = AgisSpace.md, bottom = AgisSpace.md),
                horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                onBack?.let { BackButton(it) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(enrollment.subject, style = AgisTheme.type.heading, modifier = Modifier.semantics { heading() })
                    Text("Turma ${enrollment.classSection} · ${enrollment.courseLoad}h", style = AgisTheme.type.caption, color = colors.textSecondary)
                }
                StatusBadge(enrollment.result, standingOf(enrollment.result).tone)
            }
            ListDivider()
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(AgisSpace.lg),
                verticalArrangement = Arrangement.spacedBy(AgisSpace.lg),
            ) {
                PanelStats(enrollment)
                SectionLabel("Avaliações", Modifier.semantics { heading() })
                if (enrollment.assessments.isEmpty()) {
                    EmptyState(AgisIcons.Grades, "O professor ainda não lançou notas", "Elas aparecem aqui assim que saírem no SIGA.", Modifier.fillMaxWidth())
                } else {
                    AssessmentTable(enrollment.assessments)
                }
            }
        }
    }
}

@Composable
private fun PanelStats(enrollment: Enrollment) {
    val attendance = enrollment.attendancePercentage
    Row(
        Modifier.fillMaxWidth().background(AgisTheme.colors.bgSurfaceAlt, RoundedCornerShape(AgisRadius.sm)).padding(AgisSpace.md),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PanelStat("Média parcial", enrollment.partialAverage?.let(::formatGrade))
        PanelStat("Final", enrollment.finalGrade?.let(::formatGrade))
        PanelStat("Frequência", attendance?.let(::formatAttendance), if (lowAttendance(attendance)) AgisTheme.colors.danger else Color.Unspecified)
        PanelStat("Faltas", "${enrollment.absences}")
        PanelStat("Carga horária", "${enrollment.courseLoad}h")
    }
}

@Composable
private fun PanelStat(label: String, value: String?, color: Color = Color.Unspecified) {
    Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary, maxLines = 1)
        Text(value ?: "—", style = AgisTheme.type.heading, color = if (value == null) AgisTheme.colors.textSecondary else color, maxLines = 1)
    }
}

private val DATE = 88.dp
private val GRADE = 80.dp
private val CLASS = 48.dp
private val BAR = 72.dp

@Composable
private fun AssessmentTable(assessments: List<Assessment>) {
    BoxWithConstraints {
        val dated = maxWidth >= 520.dp
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = AgisSpace.sm, vertical = AgisSpace.xs),
                horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
            ) {
                SectionLabel("Avaliação", Modifier.weight(1f))
                if (dated) SectionLabel("Data", Modifier.width(DATE))
                SectionLabel("Nota", Modifier.width(GRADE), TextAlign.End)
                SectionLabel("Turma", Modifier.width(CLASS), TextAlign.End)
                Box(Modifier.width(BAR))
            }
            assessments.forEach { assessment ->
                ListDivider()
                AssessmentLine(assessment, dated)
            }
        }
    }
}

@Composable
private fun AssessmentLine(assessment: Assessment, dated: Boolean) {
    val colors = AgisTheme.colors
    val grade = assessment.grade
    val date = assessment.date?.let(::formatDate)
    val color = versusColor(assessment.versusClass)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clearAndSetSemantics { contentDescription = describe(assessment) }
            .padding(horizontal = AgisSpace.sm, vertical = AgisSpace.sm),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(assessment.name, style = AgisTheme.type.label)
            listOfNotNull(assessment.code.takeIf { it.isNotBlank() }, date.takeUnless { dated }).takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString(" · "), style = AgisTheme.type.caption, color = colors.textSecondary)
            }
        }
        if (dated) Text(date ?: "—", style = AgisTheme.type.label, color = colors.textSecondary, modifier = Modifier.width(DATE))
        Box(Modifier.width(GRADE), contentAlignment = Alignment.CenterEnd) {
            if (grade == null) StatusBadge("Pendente", BadgeTone.Info)
            else Text(formatGrade(grade), style = AgisTheme.type.bodyStrong, color = color)
        }
        Text(assessment.classAverage?.let(::formatGrade) ?: "—", style = AgisTheme.type.label, color = colors.textSecondary, textAlign = TextAlign.End, modifier = Modifier.width(CLASS))
        VersusBar(grade, assessment.classAverage, color, Modifier.width(BAR))
    }
}

@Composable
private fun VersusBar(grade: Double?, classAverage: Double?, color: Color, modifier: Modifier) {
    val colors = AgisTheme.colors
    Box(modifier.height(16.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(colors.bgSurfaceAlt, CircleShape))
        grade?.let { Box(Modifier.fillMaxWidth(scale(it)).height(6.dp).background(color, CircleShape)) }
        classAverage?.let {
            Box(Modifier.fillMaxWidth(scale(it)), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.width(2.dp).height(16.dp).background(colors.textSecondary, RoundedCornerShape(1.dp)))
            }
        }
    }
}

private fun scale(grade: Double) = (grade / 10).toFloat().coerceIn(0.02f, 1f)

@Composable
private fun versusColor(versus: Versus?): Color = when (versus) {
    Versus.Above -> AgisTheme.colors.success
    Versus.Below -> AgisTheme.colors.warning
    Versus.Even, null -> AgisTheme.colors.textPrimary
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
                Text(formatGrade(grade), style = AgisTheme.type.heading, color = versusColor(assessment.versusClass))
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
