package br.com.mariofronza.sigabot.application.notification.create.broadcast

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class BroadcastNotificationUseCase : UseCase<BroadcastNotificationCommand, Either<DomainError, Unit>>()
