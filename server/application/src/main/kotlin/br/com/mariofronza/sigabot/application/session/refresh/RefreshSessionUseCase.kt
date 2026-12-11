package br.com.mariofronza.sigabot.application.session.refresh

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.SessionError

abstract class RefreshSessionUseCase : UseCase<RefreshSessionCommand, Either<SessionError, RefreshSessionOutput>>()
