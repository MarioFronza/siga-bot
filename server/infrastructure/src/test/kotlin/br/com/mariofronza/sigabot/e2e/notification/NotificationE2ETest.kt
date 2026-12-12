package br.com.mariofronza.sigabot.e2e.notification

import br.com.mariofronza.sigabot.api.NotificationRequest
import br.com.mariofronza.sigabot.e2e.E2ESpec
import io.kotest.core.annotation.Tags
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

@Tags("E2ETest")
class NotificationE2ETest : E2ESpec({

    test("an admin broadcasts and notifies one student, who reads both") {
        e2e {
            val admin = sigaBot()
            admin.signedUp(adminEmail)
            val ana = sigaBot()
            val student = ana.signedUp(unique("ana"))

            admin.broadcast(NotificationRequest("As notas saíram"))
            admin.notify(student.id, NotificationRequest("Oi")).recipient.id shouldBe student.id

            ana.notifications().content.map { it.message } shouldContainExactlyInAnyOrder listOf("As notas saíram", "Oi")
            push.broadcasts shouldBe listOf("As notas saíram")
        }
    }
})
