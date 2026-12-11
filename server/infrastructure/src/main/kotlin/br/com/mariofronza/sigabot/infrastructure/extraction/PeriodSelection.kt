package br.com.mariofronza.sigabot.infrastructure.extraction

import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.application.academic.port.SyncScope

internal fun selectPeriods(periods: Map<String, String>, scope: SyncScope): List<String> = when (scope) {
    SyncScope.Everything -> periods.values.toList()
    is SyncScope.Period -> listOf(periods[scope.period.toString()] ?: throw SigaFailure.PeriodNotFound(scope.period.toString()))
    SyncScope.Latest -> listOf(latest(periods))
}

private fun latest(periods: Map<String, String>): String =
    periods.mapNotNull { (label, id) -> runCatching { AcademicPeriod.parse(label) }.getOrNull()?.let { it to id } }
        .maxByOrNull { (period, _) -> period }
        ?.second
        ?: throw SigaFailure.LayoutChanged("SIGA listed no period in the year/term format")
