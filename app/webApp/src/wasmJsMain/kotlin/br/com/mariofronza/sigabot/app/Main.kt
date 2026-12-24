package br.com.mariofronza.sigabot.app

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.navigation.ExperimentalBrowserHistoryApi
import androidx.navigation.bindToBrowserNavigation
import kotlinx.browser.window
import org.w3c.dom.url.URLSearchParams

@OptIn(ExperimentalComposeUiApi::class, ExperimentalBrowserHistoryApi::class)
fun main() {
    val graph = AppGraph(LocalStorageTokenStore(), LocalStoragePreferences())
    val resetToken = resetToken()
    ComposeViewport("app") {
        App(graph, resetToken) { navController ->
            if (graph.tokens.load() == null) window.history.replaceState(null, "", window.location.pathname)
            navController.bindToBrowserNavigation()
        }
    }
}

/** The token of a `/reset-password?token=...` link, taken out of the address bar so a reload or a shared screenshot does not carry it. */
private fun resetToken(): String? {
    if (window.location.pathname != "/reset-password") return null
    val token = URLSearchParams(window.location.search.toJsString()).get("token")
    window.history.replaceState(null, "", "/")
    return token
}
