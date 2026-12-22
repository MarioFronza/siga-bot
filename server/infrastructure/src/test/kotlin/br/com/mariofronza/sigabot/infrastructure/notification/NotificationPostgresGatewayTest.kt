package br.com.mariofronza.sigabot.infrastructure.notification

import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

@Tags("IntegrationTest")
class NotificationPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val notifications = NotificationPostgresGateway(TestDatabase.dsl)
    private val udesc = InstitutionCode.UDESC

    private suspend fun newUser(
        digest: ByteArray = byteArrayOf(1, 2, 3),
        email: String = "student@test.com",
        institution: InstitutionCode = udesc,
    ) = users.save(User.registerStudent(Email.of(email), "hash", AcademicAccount(institution, "login", digest, "password")))

    init {
        extension(RollbackEachTest)

        test("stores the notification message") {
            val user = newUser()
            notifications.create(user.id, "Nova nota em Banco de Dados", NotificationKind.GRADE_POSTED)

            val stored = notifications.findByRecipient(user.id, SearchQuery(0, 20)).items.single()
            stored.message shouldBe "Nova nota em Banco de Dados"
            stored.kind shouldBe NotificationKind.GRADE_POSTED
        }

        test("keeps the term of a grade notification and none for an announcement") {
            val user = newUser()
            notifications.create(user.id, "Nova nota em Banco de Dados", NotificationKind.GRADE_POSTED, AcademicPeriod(2026, 1))
            notifications.create(user.id, "As notas saíram", NotificationKind.ANNOUNCEMENT)

            notifications.findByRecipient(user.id, SearchQuery(0, 20)).items.map { it.period } shouldBe listOf(null, AcademicPeriod(2026, 1))
        }

        test("pages a user's notifications newest first") {
            val user = newUser()
            listOf("primeira", "segunda", "terceira").forEach { notifications.create(user.id, it, NotificationKind.ANNOUNCEMENT) }

            val page = notifications.findByRecipient(user.id, SearchQuery(0, 2))

            page.items.map { it.message } shouldBe listOf("terceira", "segunda")
            page.total shouldBe 3
        }

        test("keeps an announcement for every active user only") {
            val ana = newUser()
            val gone = users.save(newUser(digest = byteArrayOf(7), email = "gone@test.com").copy(isActive = false))

            notifications.saveForEveryActiveUser("As notas saíram", NotificationKind.ANNOUNCEMENT)

            notifications.findByRecipient(ana.id, SearchQuery(0, 20)).items.single().kind shouldBe NotificationKind.ANNOUNCEMENT
            notifications.findByRecipient(gone.id, SearchQuery(0, 20)).total shouldBe 0
        }
    }
}
