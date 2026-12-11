package br.com.mariofronza.sigabot.application.notification.create.direct

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class NotifyStudentUseCase : UseCase<NotifyStudentCommand, Either<DomainError, NotifyStudentOutput>>()
