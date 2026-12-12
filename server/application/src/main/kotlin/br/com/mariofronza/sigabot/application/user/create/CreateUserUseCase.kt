package br.com.mariofronza.sigabot.application.user.create

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class CreateUserUseCase : UseCase<CreateUserCommand, Either<DomainError, CreateUserOutput>>()
