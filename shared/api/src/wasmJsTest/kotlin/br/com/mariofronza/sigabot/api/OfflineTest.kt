package br.com.mariofronza.sigabot.api

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.ktor.client.engine.js.Js
import kotlinx.io.IOException

class OfflineTest : FunSpec({

    test("a refused connection fails as an IOException") {
        val api = SigaBotClient("http://127.0.0.1:9", NoTokens, Js.create())

        shouldThrow<IOException> { api.signIn(Credentials("ana@test.com", "secret")) }
    }
})

private object NoTokens : TokenStore {
    override suspend fun load(): Session? = null
    override suspend fun save(session: Session) = Unit
    override suspend fun clear() = Unit
}
