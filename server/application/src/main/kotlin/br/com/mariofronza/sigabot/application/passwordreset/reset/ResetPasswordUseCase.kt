package br.com.mariofronza.sigabot.application.passwordreset.reset

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class ResetPasswordUseCase : UseCase<ResetPasswordCommand, Either<DomainError, Unit>>()
