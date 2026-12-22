package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import br.com.mariofronza.sigabot.api.Session
import br.com.mariofronza.sigabot.api.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.js.Js

internal actual fun httpEngine(): HttpClientEngine = Js.create()

@JsFun("(key) => window.localStorage.getItem(key)")
private external fun getItem(key: String): String?

@JsFun("(key, value) => window.localStorage.setItem(key, value)")
private external fun setItem(key: String, value: String)

@JsFun("(key) => window.localStorage.removeItem(key)")
private external fun removeItem(key: String)

class LocalStoragePreferences : DevicePreferences {
    override fun get(key: String): String? = getItem("siga-bot.$key")

    override fun set(key: String, value: String?) = if (value == null) removeItem("siga-bot.$key") else setItem("siga-bot.$key", value)
}

class LocalStorageTokenStore : TokenStore {
    override suspend fun load(): Session? =
        getItem(KEY)?.let { runCatching { ApiJson.decodeFromString<Session>(it) }.getOrNull() }

    override suspend fun save(session: Session) = setItem(KEY, ApiJson.encodeToString(session))

    override suspend fun clear() = removeItem(KEY)

    private companion object {
        const val KEY = "siga-bot-session"
    }
}
