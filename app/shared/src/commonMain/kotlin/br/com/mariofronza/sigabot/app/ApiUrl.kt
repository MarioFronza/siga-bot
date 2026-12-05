package br.com.mariofronza.sigabot.app

internal expect fun platformApiUrl(): String

fun apiUrl(): String = configuredApiUrl ?: platformApiUrl()
