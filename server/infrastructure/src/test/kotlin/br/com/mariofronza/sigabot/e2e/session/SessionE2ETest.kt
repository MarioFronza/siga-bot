package br.com.mariofronza.sigabot.e2e.session

import br.com.mariofronza.sigabot.api.ApiException
import br.com.mariofronza.sigabot.api.Credentials
import br.com.mariofronza.sigabot.e2e.E2ESpec
import br.com.mariofronza.sigabot.e2e.MemoryTokens
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.Tags
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

@Tags("E2ETest")
class SessionE2ETest : E2ESpec({

    test("refuses a wrong password") {
        e2e {
            val email = unique("ana")
            sigaBot().signedUp(email)

            shouldThrow<ApiException> { sigaBot().signIn(Credentials(email, "wrong")) }.status shouldBe 401
        }
    }

    test("refreshes the session when the access token is rejected") {
        e2e {
            val email = unique("ana")
            val tokens = MemoryTokens()
            sigaBot(tokens).signedUp(email)
            val session = tokens.load().shouldNotBeNull()
            val stale = MemoryTokens(session.copy(accessToken = "rejected"))

            sigaBot(stale).me().email shouldBe email
            stale.load().shouldNotBeNull().accessToken shouldNotBe "rejected"
        }
    }

    test("refuses a session that was signed out") {
        e2e {
            val tokens = MemoryTokens()
            val ana = sigaBot(tokens)
            ana.signedUp(unique("ana"))
            val session = tokens.load().shouldNotBeNull()

            ana.signOut()

            shouldThrow<ApiException> { sigaBot(MemoryTokens(session.copy(accessToken = "rejected"))).me() }.status shouldBe 401
        }
    }
})
