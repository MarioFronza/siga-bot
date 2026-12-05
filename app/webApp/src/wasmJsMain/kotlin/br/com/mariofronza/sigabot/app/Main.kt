package br.com.mariofronza.sigabot.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val graph = AppGraph(LocalStorageTokenStore())
    ComposeViewport { App(graph) }
}
