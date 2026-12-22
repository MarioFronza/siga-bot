package br.com.mariofronza.sigabot.api

import io.ktor.resources.Resource
import kotlinx.serialization.Serializable

@Serializable
@Resource("/api/v1")
class Api {
    @Serializable
    @Resource("users")
    class Users(val parent: Api = Api(), val query: String? = null, val page: Int? = null, val size: Int? = null) {
        @Serializable
        @Resource("{id}/notifications")
        class Notifications(val parent: Users = Users(), val id: String)
    }

    @Serializable
    @Resource("sessions")
    class Sessions(val parent: Api = Api()) {
        @Serializable
        @Resource("refresh")
        class Refresh(val parent: Sessions = Sessions())

        @Serializable
        @Resource("revoke")
        class Revoke(val parent: Sessions = Sessions())
    }

    @Serializable
    @Resource("password-resets")
    class PasswordResets(val parent: Api = Api()) {
        @Serializable
        @Resource("{token}")
        class Token(val parent: PasswordResets = PasswordResets(), val token: String)
    }

    @Serializable
    @Resource("me")
    class Me(val parent: Api = Api()) {
        @Serializable
        @Resource("terms")
        class Terms(val parent: Me = Me()) {
            @Serializable
            @Resource("{year}/{term}/enrollments")
            class Enrollments(val parent: Terms = Terms(), val year: Int, val term: Int)
        }

        @Serializable
        @Resource("syncs")
        class Syncs(val parent: Me = Me())

        @Serializable
        @Resource("sync")
        class Sync(val parent: Me = Me())

        @Serializable
        @Resource("siga-credential")
        class SigaCredential(val parent: Me = Me())

        @Serializable
        @Resource("notifications")
        class Notifications(val parent: Me = Me(), val page: Int? = null, val size: Int? = null)
    }

    @Serializable
    @Resource("notifications")
    class Notifications(val parent: Api = Api())
}
