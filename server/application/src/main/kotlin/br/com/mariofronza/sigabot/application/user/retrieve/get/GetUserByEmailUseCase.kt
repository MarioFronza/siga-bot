package br.com.mariofronza.sigabot.application.user.retrieve.get

import br.com.mariofronza.sigabot.application.UseCase

abstract class GetUserByEmailUseCase : UseCase<String, UserOutput?>()
