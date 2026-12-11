package br.com.mariofronza.sigabot.application.session.create

import br.com.mariofronza.sigabot.application.session.Session
import br.com.mariofronza.sigabot.domain.user.UserID

data class CreateSessionOutput(val accessToken: String, val refreshToken: String, val userId: UserID) {

    companion object {
        fun from(session: Session) = CreateSessionOutput(session.accessToken, session.refreshToken, session.userId)
    }
}
