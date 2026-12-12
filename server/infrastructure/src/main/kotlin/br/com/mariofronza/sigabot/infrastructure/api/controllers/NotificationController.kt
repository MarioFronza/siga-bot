package br.com.mariofronza.sigabot.infrastructure.api.controllers

import br.com.mariofronza.sigabot.api.Api
import br.com.mariofronza.sigabot.api.NotificationRequest
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationCommand
import br.com.mariofronza.sigabot.application.notification.create.broadcast.BroadcastNotificationUseCase
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentCommand
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsCommand
import br.com.mariofronza.sigabot.application.notification.retrieve.list.ListNotificationsUseCase
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.api.searchOf
import br.com.mariofronza.sigabot.infrastructure.api.toApi
import br.com.mariofronza.sigabot.infrastructure.configuration.user
import br.com.mariofronza.sigabot.infrastructure.notification.presenters.toApi
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import java.util.UUID

class NotificationController(
    private val listNotifications: ListNotificationsUseCase,
    private val broadcastNotification: BroadcastNotificationUseCase,
    private val notifyStudent: NotifyStudentUseCase,
) {

    suspend fun list(call: ApplicationCall, request: Api.Me.Notifications) {
        val user = call.user()
        val page = listNotifications.execute(ListNotificationsCommand(user.id, searchOf(request.page, request.size)))
        call.respond(page.toApi { it.toApi() })
    }

    suspend fun broadcast(call: ApplicationCall) {
        call.user(Role.ADMIN)
        val (message) = call.receive<NotificationRequest>()
        call.answering {
            broadcastNotification.execute(BroadcastNotificationCommand(message)).bind()
            call.respond(HttpStatusCode.Accepted)
        }
    }

    suspend fun notify(call: ApplicationCall, request: Api.Users.Notifications) {
        call.user(Role.ADMIN)
        val recipient = runCatching { UserID(UUID.fromString(request.id)) }.getOrElse { throw badRequest("Invalid user id ${request.id}") }
        val (message) = call.receive<NotificationRequest>()
        call.answering { call.respond(HttpStatusCode.Created, notifyStudent.execute(NotifyStudentCommand(recipient, message)).bind().toApi()) }
    }
}
