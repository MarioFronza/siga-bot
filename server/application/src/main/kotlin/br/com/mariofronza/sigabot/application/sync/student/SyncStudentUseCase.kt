package br.com.mariofronza.sigabot.application.sync.student

import arrow.core.Either
import br.com.mariofronza.sigabot.application.UseCase
import br.com.mariofronza.sigabot.domain.exceptions.AcademicSystemError

abstract class SyncStudentUseCase : UseCase<SyncStudentCommand, Either<AcademicSystemError, SyncStudentOutput>>()
