package br.com.mariofronza.sigabot.application.session.create

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.SessionError

abstract class CreateSessionUseCase : UseCase<CreateSessionCommand, Either<SessionError, CreateSessionOutput>>()
