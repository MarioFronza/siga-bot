package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.enrollment.Assessment
import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.PartialGrades
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import java.time.LocalDate

class ListEnrollmentsUseCaseTest : FunSpec({

    val student = UserID.generate()
    val period = AcademicPeriod(2026, 1)
    val enrollments: EnrollmentGateway = mockk()
    val listEnrollments = DefaultListEnrollmentsUseCase(enrollments)
    val offering = SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", "Banco de Dados", 72)

    test("lists the enrollments of a student in a period") {
        coEvery { enrollments.findAll(student, period) } returns
            listOf(Enrollment(student, offering, Grade(9.5), 2, Attendance(95.0), "Aprovado"))

        listEnrollments.execute(ListEnrollmentsCommand(student, 2026, 1)) shouldBe
            listOf(EnrollmentListOutput("Banco de Dados", "ESO-1", 72, 9.5, 2, 95.0, "Aprovado"))
    }

    test("lists the partial grades of each enrollment") {
        val partialGrades = PartialGrades(
            listOf(
                Assessment("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), Grade(7.0), Grade(7.5)),
                Assessment("P1", "Prova 1", null, null, null),
            ),
            average = Grade(7.0),
        )
        coEvery { enrollments.findAll(student, period) } returns
            listOf(Enrollment(student, offering, null, 0, null, "Cursando", partialGrades))

        val output = listEnrollments.execute(ListEnrollmentsCommand(student, 2026, 1)).single()

        output.partialAverage shouldBe 7.0
        output.assessments shouldBe listOf(
            AssessmentOutput("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), 7.0, 7.5),
            AssessmentOutput("P1", "Prova 1", null, null, null),
        )
    }

    test("rejects a period SIGA would never show") {
        shouldThrow<IllegalArgumentException> { listEnrollments.execute(ListEnrollmentsCommand(student, 2026, 0)) }
    }
})
