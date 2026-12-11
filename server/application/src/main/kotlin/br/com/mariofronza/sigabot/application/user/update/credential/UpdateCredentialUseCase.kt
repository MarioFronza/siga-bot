package br.com.mariofronza.sigabot.application.user.update.credential

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

abstract class UpdateCredentialUseCase : UseCase<UpdateCredentialCommand, Either<DomainError, UpdateCredentialOutput>>()
