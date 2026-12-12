package br.com.mariofronza.sigabot.application.notification.create.direct

import arrow.core.raise.either
import br.com.mariofronza.sigabot.application.shared.TransactionRunner
import br.com.mariofronza.sigabot.domain.exceptions.InvalidInput
import br.com.mariofronza.sigabot.domain.exceptions.UserNotFound
import br.com.mariofronza.sigabot.domain.notification.NotificationGateway
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.notification.NotificationValidator
import br.com.mariofronza.sigabot.domain.notification.PushOutboxGateway
import br.com.mariofronza.sigabot.domain.user.UserGateway

class DefaultNotifyStudentUseCase(
    private val users: UserGateway,
    private val notifications: NotificationGateway,
    private val outbox: PushOutboxGateway,
    private val transaction: TransactionRunner,
) : NotifyStudentUseCase() {

    override suspend fun execute(input: NotifyStudentCommand) = either {
        InvalidInput.validate(NotificationValidator(input.message))
        val student = users.findById(input.recipientId) ?: raise(UserNotFound(input.recipientId))
        val notification = transaction.inTransaction {
            outbox.add(student.id, input.message)
            notifications.create(student.id, input.message, NotificationKind.ANNOUNCEMENT)
        }
        NotifyStudentOutput.from(notification, student)
    }
}
