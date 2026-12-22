package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.SigaBotClient
import br.com.mariofronza.sigabot.api.TokenStore
import io.ktor.client.engine.HttpClientEngine

internal expect fun httpEngine(): HttpClientEngine

class AppGraph(
    val tokens: TokenStore,
    val preferences: DevicePreferences,
    val serverUrl: String = apiUrl(),
    engine: HttpClientEngine = httpEngine(),
    val push: Push = NoPush,
) {
    val client = SigaBotClient(serverUrl, tokens, engine)
    val appearance = Appearance(preferences)
}
