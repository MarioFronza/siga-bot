package br.com.mariofronza.sigabot.infrastructure.integration

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.exceptions.NotificationError
import br.com.mariofronza.sigabot.domain.exceptions.PushFailed
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.integration.data.remove.onesignal.OneSignalService
import br.com.mariofronza.sigabot.infrastructure.integration.notification.OnePushNotificationService
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondOk
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class OnePushNotificationServiceTest : FunSpec({

    val baseUrl = "https://onesignal.test/api/v1/notifications/"

    suspend fun push(engine: MockEngine): NotificationError? {
        val sender = OnePushNotificationService(OneSignalService("key", baseUrl, callTimeout = 300.milliseconds, engine = engine))
        return recover({
            sender.sendTo(UserID.generate(), "oi")
            null
        }) { it }
    }

    test("delivers without raising when OneSignal accepts the push") {
        push(MockEngine { respondOk("{}") }) shouldBe null
    }

    test("raises a failed push when OneSignal rejects it") {
        val error = push(MockEngine { respond("""{"errors":["rate limited"]}""", HttpStatusCode.TooManyRequests) })

        error.shouldBeInstanceOf<PushFailed>().reason shouldContain "429"
    }

    test("raises a failed push when OneSignal does not answer in time") {
        val error = push(MockEngine {
            delay(2.seconds)
            respondOk("{}")
        })

        error.shouldBeInstanceOf<PushFailed>()
    }
})
