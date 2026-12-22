package br.com.mariofronza.sigabot.app

interface DevicePreferences {
    operator fun get(key: String): String?
    operator fun set(key: String, value: String?)
}

const val LAST_EMAIL = "last-email"
