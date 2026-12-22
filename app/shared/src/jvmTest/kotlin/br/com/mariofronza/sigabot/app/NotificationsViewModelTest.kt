package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.NotificationKind
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.http.HttpStatusCode
import kotlinx.datetime.TimeZone
import java.io.IOException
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

    test("labels each kind and formats the date for Brazil") {
        labelOf(NotificationKind.GRADE_POSTED) shouldBe "Nota"
        labelOf(NotificationKind.ANNOUNCEMENT) shouldBe "Aviso"
        formatDate(Instant.parse("2026-11-20T12:05:00Z"), TimeZone.of("America/Sao_Paulo")) shouldBe "20/11/2026 09:05"
    }
})
