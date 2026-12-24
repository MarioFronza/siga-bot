package br.com.mariofronza.sigabot.app

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode
import kotlinx.datetime.TimeZone
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Instant

private fun notification(id: Long, kind: String = "GRADE_POSTED") =
    """{"id":$id,"message":"m$id","kind":"$kind","createdAt":"2026-11-20T12:00:00Z"}"""

private fun page(number: Int, totalPages: Int, vararg ids: Long) =
    """{"content":[${ids.joinToString(",") { notification(it) }}],"page":{"size":2,"number":$number,"totalElements":${totalPages * 2},"totalPages":$totalPages}}"""

class NotificationsViewModelTest : FunSpec({
    onTestMainDispatcher()

    test("says the session expired when it is gone") {
        val viewModel = NotificationsViewModel(client(MemoryTokenStore()) { json("""{"status":401}""", HttpStatusCode.Unauthorized) })
        viewModel.loadMore().join()

        viewModel.uiState.value.sessionExpired shouldBe true
    }

    test("loads the first page newest first") {
        val viewModel = NotificationsViewModel(client(MemoryTokenStore(session)) { json(page(0, 2, 9, 8)) })
        viewModel.loadMore().join()

        viewModel.uiState.value.items.map { it.id } shouldContainExactly listOf(9L, 8L)
        viewModel.uiState.value.endReached shouldBe false
    }

    test("pages until the last page and then stops asking") {
        val pages = mutableListOf<String?>()
        val viewModel = NotificationsViewModel(
            client(MemoryTokenStore(session)) { request ->
                val number = request.url.parameters["page"]?.toInt() ?: 0
                pages += request.url.parameters["page"]
                json(page(number, 2, 10L - number * 2, 9L - number * 2))
            },
        )

        viewModel.loadMore().join()
        viewModel.loadMore().join()
        viewModel.loadMore().join()

        viewModel.uiState.value.items.map { it.id } shouldContainExactly listOf(10L, 9L, 8L, 7L)
        viewModel.uiState.value.endReached shouldBe true
        pages shouldContainExactly listOf("0", "1")
    }

    test("shows an error and retries the same page") {
        var fail = true
        val pages = mutableListOf<String?>()
        val viewModel = NotificationsViewModel(
            client(MemoryTokenStore(session)) { request ->
                pages += request.url.parameters["page"]
                if (fail) throw IOException("unreachable")
                json(page(0, 1, 1))
            },
        )

        viewModel.loadMore().join()
        viewModel.uiState.value.error shouldBe CONNECTION_FAILED
        viewModel.errorShown()
        viewModel.uiState.value.error.shouldBeNull()
        fail = false
        viewModel.loadMore().join()

        viewModel.uiState.value.error.shouldBeNull()
        viewModel.uiState.value.items.map { it.id } shouldContainExactly listOf(1L)
        pages shouldContainExactly listOf("0", "0")
    }

    test("an empty inbox ends right away") {
        val viewModel = NotificationsViewModel(
            client(MemoryTokenStore(session)) { json("""{"content":[],"page":{"size":20,"number":0,"totalElements":0,"totalPages":0}}""") },
        )
        viewModel.loadMore().join()

        viewModel.uiState.value.items shouldBe emptyList()
        viewModel.uiState.value.endReached shouldBe true
    }

    test("tells the time relative to now under a day and the date after") {
        val now = Instant.parse("2026-11-20T12:00:00Z")
        val brazil = TimeZone.of("America/Sao_Paulo")
        fun ago(text: String) = relativeTime(now - Duration.parse(text), now, brazil)

        ago("20s") shouldBe "agora"
        ago("5m") shouldBe "há 5 min"
        ago("2h") shouldBe "há 2 h"
        ago("23h59m") shouldBe "há 23 h"
        ago("24h") shouldBe "19 nov"
        ago("300d") shouldBe "24 jan"
        ago("400d") shouldBe "16 out 2025"
    }

    test("names the day of a notification for grouping") {
        val now = Instant.parse("2026-11-20T12:00:00Z")
        val brazil = TimeZone.of("America/Sao_Paulo")
        fun day(at: String) = dayLabel(Instant.parse(at), now, brazil)

        day("2026-11-20T03:30:00Z") shouldBe "Hoje"
        day("2026-11-20T02:30:00Z") shouldBe "Ontem"
        day("2026-11-02T12:00:00Z") shouldBe "2 nov"
        day("2025-10-16T12:00:00Z") shouldBe "16 out 2025"
    }

    test("tells the clock time of a notification") {
        val brazil = TimeZone.of("America/Sao_Paulo")

        clockTime(Instant.parse("2026-11-20T17:05:00Z"), brazil) shouldBe "14:05"
    }
})
