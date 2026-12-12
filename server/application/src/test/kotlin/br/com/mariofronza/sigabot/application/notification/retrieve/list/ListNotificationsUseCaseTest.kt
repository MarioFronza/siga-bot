package br.com.mariofronza.sigabot.application.notification.retrieve.list

import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationID
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import java.time.Instant

class ListNotificationsUseCaseTest : FunSpec({

    test("lists a page of the student's notifications") {
        val student = UserID.generate()
        val createdAt = Instant.parse("2026-11-20T12:00:00Z")
        val notifications: NotificationGateway = mockk()
        coEvery { notifications.findByRecipient(student, SearchQuery(1, 5)) } returns
            Pagination(1, 5, 6, listOf(Notification(NotificationID(7), student, "Nova nota", NotificationKind.GRADE_POSTED, createdAt)))

        DefaultListNotificationsUseCase(notifications).execute(ListNotificationsCommand(student, SearchQuery(1, 5))) shouldBe
            Pagination(1, 5, 6, listOf(NotificationListOutput(NotificationID(7), "Nova nota", NotificationKind.GRADE_POSTED, createdAt)))
    }
})
