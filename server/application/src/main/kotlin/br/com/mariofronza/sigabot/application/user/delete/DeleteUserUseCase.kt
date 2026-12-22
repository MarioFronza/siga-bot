package br.com.mariofronza.sigabot.application.user.delete

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class DeleteUserUseCase : UseCase<DeleteUserCommand, Either<DomainError, Unit>>()
