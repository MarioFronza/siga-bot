package br.com.mariofronza.sigabot.application.session

import br.com.mariofronza.sigabot.domain.user.UserID

data class Session(val accessToken: String, val refreshToken: String, val userId: UserID)
