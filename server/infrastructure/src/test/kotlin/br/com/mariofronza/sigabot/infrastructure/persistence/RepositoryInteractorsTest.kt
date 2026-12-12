package br.com.mariofronza.sigabot.infrastructure.persistence

import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.catalog.SubjectOffering
import br.com.mariofronza.sigabot.domain.error.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.error.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.notification.NotificationKind
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.enrollment.JooqEnrollmentRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.institution.JooqInstitutionRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.ENROLLMENTS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.INSTITUTIONS
import br.com.mariofronza.sigabot.infrastructure.persistence.notification.JooqNotificationRepository
import br.com.mariofronza.sigabot.infrastructure.persistence.user.JooqUserRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import br.com.mariofronza.sigabot.application.shared.PageRequest

class RepositoryInteractorsTest : FunSpec() {

    private val users = JooqUserRepository(TestDatabase.dsl)
    private val institutions = JooqInstitutionRepository(TestDatabase.dsl)
    private val notifications = JooqNotificationRepository(TestDatabase.dsl)
    private val enrollments = JooqEnrollmentRepository(TestDatabase.dsl)
    private val dsl = TestDatabase.dsl

    private val udesc = InstitutionCode.UDESC
    private val ufpr = InstitutionCode("ufpr")

    private suspend fun seedUfpr() = jdbc {
        dsl.insertInto(INSTITUTIONS)
            .set(INSTITUTIONS.CODE, ufpr.value)
            .set(INSTITUTIONS.NAME, "Universidade Federal do Paraná")
            .set(INSTITUTIONS.GRADE_SCALE_MAX, 100.toBigDecimal())
            .execute()
    }

    private suspend fun newUser(
        digest: ByteArray = byteArrayOf(1, 2, 3),
        email: String = "student@test.com",
        institution: InstitutionCode = udesc,
    ) = users.save(User.registerStudent(Email.of(email), "hash", AcademicAccount(institution, "login", digest, "password")))

    private fun offering(
        period: AcademicPeriod = AcademicPeriod(2026, 1),
        institution: InstitutionCode = udesc,
        course: String = "Engenharia de Software",
        classSection: String = "ESO-1",
        subject: String = "Banco de Dados $period",
    ) = SubjectOffering(institution, period, course, classSection, subject, courseLoad = 72)

    private suspend fun enroll(user: User, offering: SubjectOffering, grade: Double = 8.5): Enrollment {
        val enrollment = Enrollment(user.id, offering, Grade(grade), absences = 2, attendance = Attendance(95.0), result = "Aprovado")
        enrollments.save(enrollment)
        return enrollment
    }

    init {
        extension(RollbackEachTest)

        test("keeps the id the domain gave the user") {
            val saved = newUser()

            users.findById(saved.id).shouldNotBeNull().id shouldBe saved.id
        }

        test("raises a conflict when another user registered the email") {
            newUser(email = "ana@test.com")
            val twin = User.registerStudent(Email.of("ana@test.com"), "hash", AcademicAccount(udesc, "login", byteArrayOf(9), "password"))

            recover({ users.register(twin) }) { it } shouldBe EmailAlreadyRegistered
        }

        test("raises a conflict when another user registered the SIGA login") {
            newUser(digest = byteArrayOf(4), email = "ana@test.com")
            val twin = User.registerStudent(Email.of("bia@test.com"), "hash", AcademicAccount(udesc, "login", byteArrayOf(4), "password"))

            recover({ users.register(twin) }) { it } shouldBe AcademicAccountAlreadyRegistered
        }

        test("finds the seeded institution by its code") {
            institutions.findByCode(udesc).shouldNotBeNull().gradeScaleMax shouldBe 10.0
        }

        test("loads a user with roles and academic accounts") {
            val saved = newUser(digest = byteArrayOf(4, 5, 6))

            val loaded = users.findByEmail(Email.of("student@test.com")).shouldNotBeNull()

            loaded.id shouldBe saved.id
            loaded.roles shouldBe setOf(Role.STUDENT)
            loaded.academicAccounts.single().loginDigest shouldBe byteArrayOf(4, 5, 6)
            loaded.academicAccounts.single().loginCiphertext shouldBe "login"
            loaded.academicAccounts.single().institution shouldBe udesc
        }

        test("updates an existing user") {
            val saved = newUser()
            users.save(saved.rename("Ana Souza").copy(isActive = false))

            val loaded = users.findById(saved.id).shouldNotBeNull()
            loaded.fullName shouldBe "Ana Souza"
            loaded.isActive shouldBe false
        }

        test("updates the academic account of an existing user") {
            val saved = newUser(digest = byteArrayOf(1))
            users.save(saved.replaceAccount(AcademicAccount(udesc, "new-login", byteArrayOf(2), "new-password")))

            val account = users.findById(saved.id).shouldNotBeNull().academicAccounts.single()
            account.loginCiphertext shouldBe "new-login"
            account.loginDigest shouldBe byteArrayOf(2)
            account.passwordCiphertext shouldBe "new-password"
        }

        test("lists only active users") {
            val active = newUser()
            users.save(newUser(digest = byteArrayOf(7), email = "gone@test.com").copy(isActive = false))

            users.findAllActive().map { it.id } shouldBe listOf(active.id)
        }

        test("searches users by part of the email or name, ignoring case, a page at a time") {
            users.save(newUser(digest = byteArrayOf(1), email = "ana@test.com").rename("Ana Souza"))
            users.save(newUser(digest = byteArrayOf(2), email = "bia@test.com").rename("Beatriz Anaya"))
            users.save(newUser(digest = byteArrayOf(3), email = "caio@test.com").rename("Caio Lima"))

            val page = users.search("ANA", PageRequest(0, 1))

            page.items.map { it.fullName } shouldBe listOf("Ana Souza")
            page.totalItems shouldBe 2
            users.search("caio@", PageRequest(0, 10)).items.map { it.fullName } shouldBe listOf("Caio Lima")
            users.search("100%", PageRequest(0, 10)).totalItems shouldBe 0
        }

        test("finds an academic account by its login digest within the institution") {
            newUser(digest = byteArrayOf(9, 9, 9))

            users.existsByLoginDigest(udesc, byteArrayOf(9, 9, 9)) shouldBe true
        }

        test("accepts the same login in another institution") {
            seedUfpr()
            newUser(digest = byteArrayOf(9, 9, 9))
            newUser(digest = byteArrayOf(9, 9, 9), email = "other@test.com", institution = ufpr)

            users.existsByLoginDigest(ufpr, byteArrayOf(9, 9, 9)) shouldBe true
        }

        test("keeps subjects with the same name apart per institution") {
            seedUfpr()
            val user = newUser()
            enroll(user, offering(subject = "Cálculo I"))
            enroll(user, offering(subject = "Cálculo I", institution = ufpr), grade = 70.0)

            enrollments.find(user.id, offering(subject = "Cálculo I", institution = ufpr)).shouldNotBeNull().grade shouldBe Grade(70.0)
            enrollments.find(user.id, offering(subject = "Cálculo I")).shouldNotBeNull().grade shouldBe Grade(8.5)
        }

        test("keeps class sections with the same code apart per term and course") {
            val user = newUser()
            enroll(user, offering(period = AcademicPeriod(2026, 1), subject = "Banco de Dados"), grade = 6.0)
            enroll(user, offering(period = AcademicPeriod(2026, 2), subject = "Banco de Dados"), grade = 7.0)
            enroll(user, offering(course = "Ciência da Computação", subject = "Banco de Dados"), grade = 9.0)

            enrollments.find(user.id, offering(period = AcademicPeriod(2026, 2), subject = "Banco de Dados")).shouldNotBeNull().grade shouldBe Grade(7.0)
            enrollments.find(user.id, offering(course = "Ciência da Computação", subject = "Banco de Dados")).shouldNotBeNull().grade shouldBe Grade(9.0)
        }

        test("stores the notification message") {
            val user = newUser()
            notifications.save(Notification(recipient = user.id, message = "Nova nota em Banco de Dados", kind = NotificationKind.GRADE_POSTED))

            val stored = notifications.findByRecipient(user.id, PageRequest(0, 20)).items.single()
            stored.message shouldBe "Nova nota em Banco de Dados"
            stored.kind shouldBe NotificationKind.GRADE_POSTED
        }

        test("pages a user's notifications newest first") {
            val user = newUser()
            listOf("primeira", "segunda", "terceira").forEach { notifications.save(Notification(recipient = user.id, message = it, kind = NotificationKind.ANNOUNCEMENT)) }

            val page = notifications.findByRecipient(user.id, PageRequest(0, 2))

            page.items.map { it.message } shouldBe listOf("terceira", "segunda")
            page.totalItems shouldBe 3
        }

        test("keeps an announcement for every active user only") {
            val ana = newUser()
            val gone = users.save(newUser(digest = byteArrayOf(7), email = "gone@test.com").copy(isActive = false))

            notifications.saveForEveryActiveUser("As notas saíram", NotificationKind.ANNOUNCEMENT)

            notifications.findByRecipient(ana.id, PageRequest(0, 20)).items.single().kind shouldBe NotificationKind.ANNOUNCEMENT
            notifications.findByRecipient(gone.id, PageRequest(0, 20)).totalItems shouldBe 0
        }

        test("lists the academic periods a user is enrolled in, newest first") {
            val user = newUser()
            enroll(user, offering(period = AcademicPeriod(2026, 1)))
            enroll(user, offering(period = AcademicPeriod(2026, 2)))

            enrollments.findPeriods(user.id) shouldBe listOf(AcademicPeriod(2026, 2), AcademicPeriod(2026, 1))
        }

        test("updates the grade of an existing enrollment instead of adding a row") {
            val user = newUser()
            val enrollment = enroll(user, offering())
            enrollments.save(enrollment.copy(grade = Grade(9.75)))

            enrollments.find(user.id, offering()).shouldNotBeNull().grade shouldBe Grade(9.75)
            jdbc { dsl.fetchCount(ENROLLMENTS) } shouldBe 1
        }

        test("keeps the grade and attendance of a subject in progress empty") {
            val user = newUser()
            enrollments.save(Enrollment(user.id, offering(), grade = null, absences = 0, attendance = null, result = "Cursando"))

            val loaded = enrollments.find(user.id, offering()).shouldNotBeNull()
            loaded.grade.shouldBeNull()
            loaded.attendance.shouldBeNull()
        }

        test("lists the enrollments of a term with their offering") {
            val user = newUser()
            enroll(user, offering(period = AcademicPeriod(2026, 1)))
            enroll(user, offering(period = AcademicPeriod(2026, 2)))

            val enrollment = enrollments.findAll(user.id, AcademicPeriod(2026, 1)).single()
            enrollment.offering shouldBe offering(period = AcademicPeriod(2026, 1))
            enrollment.grade shouldBe Grade(8.5)
            enrollment.attendance shouldBe Attendance(95.0)
        }
    }
}
