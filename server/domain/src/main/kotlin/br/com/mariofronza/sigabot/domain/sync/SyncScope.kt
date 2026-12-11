package br.com.mariofronza.sigabot.domain.sync

import br.com.mariofronza.sigabot.domain.period.AcademicPeriod

sealed interface SyncScope {
    data class Period(val period: AcademicPeriod) : SyncScope
    data object Everything : SyncScope
    data object Latest : SyncScope
}
