package br.com.mariofronza.sigabot.app

@JsFun("() => window.location.origin")
private external fun origin(): String

internal actual fun platformApiUrl(): String = origin()
