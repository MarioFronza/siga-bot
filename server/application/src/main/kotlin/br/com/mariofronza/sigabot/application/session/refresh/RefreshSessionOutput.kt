package br.com.mariofronza.sigabot.application.session.refresh

import br.com.mariofronza.sigabot.application.session.Session
import br.com.mariofronza.sigabot.domain.user.UserID

data class RefreshSessionOutput(val accessToken: String, val refreshToken: String, val userId: UserID) {

    companion object {
        fun from(session: Session) = RefreshSessionOutput(session.accessToken, session.refreshToken, session.userId)
    }
}
