package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.ApiJson
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode

class RecordingPush : Push {
    val events = mutableListOf<String>()
    override fun login(externalId: String) {
        events += "login:$externalId"
    }
    override fun logout() {
        events += "logout"
    }
    override suspend fun requestPermission() {
        events += "permission"
    }
}

class PushTest : FunSpec({
    onTestMainDispatcher()

    test("links the device to the user and asks for permission after sign in") {
        val push = RecordingPush()
        val viewModel = SignInViewModel(client(MemoryTokenStore()) { json(ApiJson.encodeToString(session)) }, MemoryPreferences(), push)
            .apply { onEmail("ana@test.com"); onPassword("app-password") }

        viewModel.submit().join()

        push.events shouldBe listOf("login:u1", "permission")
    }

    test("leaves the device alone when sign in fails") {
        val push = RecordingPush()
        val viewModel = SignInViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) }, MemoryPreferences(), push)

        viewModel.submit().join()

        push.events.shouldBeEmpty()
    }

    test("links the device to the new user after sign up") {
        val push = RecordingPush()
        val viewModel = SignUpViewModel(
            client(MemoryTokenStore()) { request ->
                when (request.url.encodedPath) {
                    "/api/v1/users" -> json(USER, HttpStatusCode.Created)
                    else -> json(ApiJson.encodeToString(session))
                }
            },
            MemoryPreferences(),
            push,
        )

        viewModel.submit().join()

        push.events shouldBe listOf("login:u1", "permission")
    }

    test("unlinks the device on sign out") {
        val push = RecordingPush()
        val viewModel = GradesViewModel(client(MemoryTokenStore(session)) { json("", HttpStatusCode.NoContent) }, push = push)

        viewModel.signOut().join()

        push.events shouldBe listOf("logout")
    }
})
