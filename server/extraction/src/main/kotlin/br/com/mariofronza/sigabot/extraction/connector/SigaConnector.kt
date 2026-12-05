package br.com.mariofronza.sigabot.extraction.connector

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.java.Java
import io.ktor.client.plugins.HttpRedirect
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import io.ktor.http.parameters
import io.ktor.http.takeFrom
import kotlinx.coroutines.runBlocking
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Talks to SIGA the way the scraping steps need: no cookie jar, since the steps pick the
 * session cookies out of `Set-Cookie` themselves, and every path resolved like a browser would.
 *
 * Calls block until #116 makes the AcademicSystem port suspend.
 */
class SigaConnector(
    baseUrl: String = BASE_URL,
    requestTimeout: Duration = 30.seconds,
    engine: HttpClientEngine = Java.create(),
) {

    private val base = Url(baseUrl)

    private val client = HttpClient(engine) {
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 10.seconds.inWholeMilliseconds
            requestTimeoutMillis = requestTimeout.inWholeMilliseconds
        }
        install(HttpRedirect) { checkHttpMethod = false }
        install(ContentEncoding) { gzip() }
    }

    fun get(path: String, cookie: String? = null): SigaResponse = runBlocking {
        client.get(resolve(path)) { cookie?.let { header(HttpHeaders.Cookie, it) } }.toSigaResponse()
    }

    fun post(path: String, cookie: String?, form: Map<String, String>): SigaResponse = runBlocking {
        client.submitForm(resolve(path).toString(), parameters { form.forEach { (name, value) -> append(name, value) } }) {
            cookie?.let { header(HttpHeaders.Cookie, it) }
        }.toSigaResponse()
    }

    private fun resolve(path: String): Url = URLBuilder(base).takeFrom(path).build()

    private suspend fun HttpResponse.toSigaResponse() =
        SigaResponse(status.value, headers.getAll(HttpHeaders.SetCookie).orEmpty(), bodyAsText())

    companion object {
        const val BASE_URL = "https://siga.udesc.br/"
    }
}

data class SigaResponse(val status: Int, val setCookies: List<String>, val body: String) {
    val isSuccessful: Boolean get() = status in 200..299
}
