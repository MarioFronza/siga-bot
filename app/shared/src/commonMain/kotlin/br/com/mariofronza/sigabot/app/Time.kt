package br.com.mariofronza.sigabot.app

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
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
        else -> shortDate(instant.toLocalDateTime(zone).date, now.toLocalDateTime(zone).date)
    }
}

fun dayLabel(instant: Instant, now: Instant = Clock.System.now(), zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val date = instant.toLocalDateTime(zone).date
    val today = now.toLocalDateTime(zone).date
    return when (date) {
        today -> "Hoje"
        today.minus(1, DateTimeUnit.DAY) -> "Ontem"
        else -> shortDate(date, today)
    }
}

private fun shortDate(date: LocalDate, today: LocalDate): String {
    val day = "${date.day} ${MONTHS[date.month.ordinal]}"
    return if (date.year == today.year) day else "$day ${date.year}"
}

fun clockTime(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val time = instant.toLocalDateTime(zone).time
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}
