package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.events.DomainEvent
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

class EnrollmentTest : FunSpec({

    val student = UserID.generate()
    val offering = SubjectOffering(
        institution = InstitutionCode.UDESC,
        period = AcademicPeriod(2026, 1),
        course = "Engenharia de Software",
        classSection = "ESO-1",
        subject = "Banco de Dados",
        courseLoad = 72,
    )

    fun outcome(grade: Double?, absences: Int = 0) =
        SemesterOutcome(grade = grade?.let(::Grade), absences = absences, attendance = Attendance(100.0), result = "Aprovado")

    test("starts an enrollment without announcing the grade it was found with") {
        val enrollment = Enrollment.record(student, offering, existing = null, outcome = outcome(8.0))

        enrollment.grade shouldBe Grade(8.0)
        enrollment.domainEvents.shouldBeEmpty()
    }

    test("announces the first grade of a subject in progress") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(null))

        val enrollment = Enrollment.record(student, offering, existing, outcome(9.5))

        enrollment.domainEvents shouldContainExactly listOf(GradePosted(student, offering, Grade(9.5)))
    }

    test("does not announce a grade that was taken down") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(9.5))

        val enrollment = Enrollment.record(student, offering, existing, outcome(null))

        enrollment.grade shouldBe null
        enrollment.domainEvents.shouldBeEmpty()
    }

    test("announces a grade that changed") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(0.0))

        val enrollment = Enrollment.record(student, offering, existing, outcome(9.5))

        enrollment.grade shouldBe Grade(9.5)
        enrollment.domainEvents shouldContainExactly listOf(GradePosted(student, offering, Grade(9.5)))
    }

    test("updates absences without announcing an unchanged grade") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(9.5))

        val enrollment = Enrollment.record(student, offering, existing, outcome(9.5, absences = 4))

        enrollment.absences shouldBe 4
        enrollment.domainEvents.shouldBeEmpty()
        enrollment.differsFrom(existing).shouldBeTrue()
    }

    test("is the same enrollment for the same student and offering") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(7.0))

        val enrollment = Enrollment.record(student, offering, existing, outcome(7.0))

        enrollment shouldBe existing
        enrollment.id shouldBe EnrollmentID(student, offering.key)
        enrollment.differsFrom(existing).shouldBeFalse()
        enrollment.differsFrom(null).shouldBeTrue()
    }

    test("publishes its events once") {
        val existing = Enrollment.record(student, offering, existing = null, outcome = outcome(null))
        val enrollment = Enrollment.record(student, offering, existing, outcome(9.5))
        val published = mutableListOf<DomainEvent>()

        enrollment.publishDomainEvents { published += it }
        enrollment.publishDomainEvents { published += it }

        published shouldContainExactly listOf(GradePosted(student, offering, Grade(9.5)))
        enrollment.domainEvents.shouldBeEmpty()
    }

    test("rejects a negative grade") {
        shouldThrow<IllegalArgumentException> { Grade(-0.5) }
    }

    test("keeps attendance between zero and one hundred percent") {
        Attendance(100.0).percentage shouldBe 100.0
        shouldThrow<IllegalArgumentException> { Attendance(100.5) }
    }
})
