package br.com.mariofronza.sigabot.app

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.Dimension

fun main() = application {
    val graph = remember { AppGraph(FileTokenStore(), FilePreferences()) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "siga-bot",
        state = rememberWindowState(size = DpSize(1280.dp, 800.dp)),
    ) {
        LaunchedEffect(Unit) { window.minimumSize = Dimension(360, 600) }
        App(graph)
    }
}
