package br.com.mariofronza.sigabot.app

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    val graph = remember { AppGraph(FileTokenStore(), FilePreferences()) }
    Window(onCloseRequest = ::exitApplication, title = "siga-bot") { App(graph) }
}
