package br.com.mariofronza.sigabot.infrastructure.configuration.usecases

import br.com.mariofronza.sigabot.application.notification.create.broadcast.DefaultBroadcastNotificationUseCase
import br.com.mariofronza.sigabot.application.notification.create.direct.DefaultNotifyStudentUseCase
import br.com.mariofronza.sigabot.application.notification.deliver.DefaultDeliverOutboxUseCase
import br.com.mariofronza.sigabot.application.notification.retrieve.list.DefaultListNotificationsUseCase
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.PushGateway
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.UserGateway
import java.time.Clock

class NotificationUseCaseConfig(
    users: UserGateway,
    notifications: NotificationGateway,
    outbox: PushOutboxGateway,
    push: PushGateway,
    transaction: TransactionRunner,
    clock: Clock,
) {
    val listNotifications = DefaultListNotificationsUseCase(notifications)
    val broadcastNotification = DefaultBroadcastNotificationUseCase(notifications, push)
    val notifyStudent = DefaultNotifyStudentUseCase(users, notifications, outbox, transaction)
    val deliverOutbox = DefaultDeliverOutboxUseCase(outbox, push, clock)
}
