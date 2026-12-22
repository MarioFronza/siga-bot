package br.com.mariofronza.sigabot.app

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

private val MONTHS = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

fun relativeTime(instant: Instant, now: Instant = Clock.System.now(), zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val elapsed = now - instant
    return when {
        elapsed < 1.minutes -> "agora"
        elapsed < 1.hours -> "há ${elapsed.inWholeMinutes} min"
        elapsed < 1.days -> "há ${elapsed.inWholeHours} h"
        else -> {
            val date = instant.toLocalDateTime(zone).date
            val day = "${date.day} ${MONTHS[date.month.ordinal]}"
            if (date.year == now.toLocalDateTime(zone).year) day else "$day ${date.year}"
        }
    }
}
