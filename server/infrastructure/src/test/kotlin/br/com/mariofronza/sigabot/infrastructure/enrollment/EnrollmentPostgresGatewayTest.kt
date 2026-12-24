package br.com.mariofronza.sigabot.infrastructure.enrollment

import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.infrastructure.persistence.RollbackEachTest
import br.com.mariofronza.sigabot.infrastructure.persistence.TestDatabase
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.ENROLLMENTS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.INSTITUTIONS
import br.com.mariofronza.sigabot.infrastructure.user.UserPostgresGateway
import io.kotest.core.annotation.Tags
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import java.time.LocalDate

@Tags("IntegrationTest")
class EnrollmentPostgresGatewayTest : FunSpec() {

    private val users = UserPostgresGateway(TestDatabase.dsl)
    private val enrollments = EnrollmentPostgresGateway(TestDatabase.dsl)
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

        test("keeps the partial grades of an enrollment") {
            val user = newUser()
            val partialGrades = PartialGrades(
                listOf(
                    Assessment("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), Grade(7.0), Grade(7.5)),
                    Assessment("P1", "Prova 1", null, null, null),
                ),
                average = Grade(7.0),
            )
            enrollments.save(enroll(user, offering()).copy(partialGrades = partialGrades))

            enrollments.findAll(user.id, AcademicPeriod(2026, 1)).single().partialGrades shouldBe partialGrades
            enrollments.find(user.id, offering()).shouldNotBeNull().partialGrades shouldBe partialGrades
        }

        test("tells partial grades never read apart from none posted") {
            val user = newUser()
            val enrollment = enroll(user, offering())

            enrollments.find(user.id, offering()).shouldNotBeNull().partialGrades.shouldBeNull()
            enrollments.save(enrollment.copy(partialGrades = PartialGrades(emptyList(), average = null)))
            enrollments.find(user.id, offering()).shouldNotBeNull().partialGrades shouldBe PartialGrades(emptyList(), average = null)
        }
    }
}
