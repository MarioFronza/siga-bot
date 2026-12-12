package br.com.mariofronza.sigabot.infrastructure.session.presenters

import br.com.mariofronza.sigabot.api.Session as SessionResponse
import br.com.mariofronza.sigabot.application.session.create.CreateSessionOutput
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionOutput

fun CreateSessionOutput.toApi() = SessionResponse(accessToken, refreshToken, userId.toString())

fun RefreshSessionOutput.toApi() = SessionResponse(accessToken, refreshToken, userId.toString())
