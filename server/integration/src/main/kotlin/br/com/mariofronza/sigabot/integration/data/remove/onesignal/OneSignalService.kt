package br.com.mariofronza.sigabot.integration.data.remove.onesignal

import br.com.mariofronza.sigabot.integration.data.remove.onesignal.dto.*
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Calls block until #116 makes the PushSender port suspend. */
class OneSignalService(
    private val restApiKey: String,
    private val baseUrl: String = BASE_URL,
    callTimeout: Duration = 10.seconds,
    engine: HttpClientEngine = Java.create(),
) {

    private val client = HttpClient(engine) {
        expectSuccess = false
        install(HttpTimeout) { requestTimeoutMillis = callTimeout.inWholeMilliseconds }
        install(ContentNegotiation) { json(Json { encodeDefaults = true }) }
    }

    fun sendMessageToAllUsers(message: String) {
        val oneSignalNotification = OneSignalNotification(
            app_id = APP_ID,
            included_segments = listOf("Subscribed Users"),
            data = OneSignalData(),
            contents = OneSignalContent(message)
        )
        send(oneSignalNotification)
    }

    fun sendMessageToUser(userId: String, message: String) {
        val oneSignalNotification = OneSignalNotification(
            app_id = APP_ID,
            include_external_user_ids = listOf(userId),
            included_segments = emptyList(),
            data = OneSignalData(),
            contents = OneSignalContent(message)
        )
        send(oneSignalNotification)
    }

    private fun send(notification: OneSignalNotification) = runBlocking {
        val response = client.post(baseUrl) {
            header(HttpHeaders.Authorization, "Basic $restApiKey")
            contentType(ContentType.Application.Json)
            setBody(notification)
        }
        if (!response.status.isSuccess()) {
            throw OneSignalRejectedException(response.status.value, response.bodyAsText())
        }
    }

    companion object {
        const val APP_ID = "98fe2c2e-e4e5-4953-aafb-46faac044c66"
        const val BASE_URL = "https://onesignal.com/api/v1/notifications/"
    }
}
