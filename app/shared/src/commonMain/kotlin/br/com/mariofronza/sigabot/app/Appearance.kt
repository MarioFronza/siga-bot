package br.com.mariofronza.sigabot.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val THEME = "theme"

enum class ThemeMode(val label: String) { System("Padrão do sistema"), Light("Claro"), Dark("Escuro") }

class Appearance(private val preferences: DevicePreferences) {
    var mode by mutableStateOf(ThemeMode.entries.find { it.name == preferences[THEME] } ?: ThemeMode.System)
        private set

    fun choose(mode: ThemeMode) {
        this.mode = mode
        preferences[THEME] = mode.name.takeUnless { mode == ThemeMode.System }
    }
}
