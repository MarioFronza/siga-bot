package br.com.mariofronza.sigabot.application.enrollment.retrieve.list

import br.com.mariofronza.sigabot.domain.enrollment.Attendance
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.enrollment.Grade
import br.com.mariofronza.sigabot.domain.enrollment.SubjectOffering
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class ListEnrollmentsUseCaseTest : FunSpec({

    val student = UserID.generate()
    val period = AcademicPeriod(2026, 1)
    val enrollments: EnrollmentGateway = mockk()
    val listEnrollments = DefaultListEnrollmentsUseCase(enrollments)

    test("lists the enrollments of a student in a period") {
        val offering = SubjectOffering(InstitutionCode.UDESC, period, "Engenharia de Software", "ESO-1", "Banco de Dados", 72)
        coEvery { enrollments.findAll(student, period) } returns
            listOf(Enrollment(student, offering, Grade(9.5), 2, Attendance(95.0), "Aprovado"))

        listEnrollments.execute(ListEnrollmentsCommand(student, 2026, 1)) shouldBe
            listOf(EnrollmentListOutput("Banco de Dados", "ESO-1", 72, 9.5, 2, 95.0, "Aprovado"))
    }

    test("rejects a period SIGA would never show") {
        shouldThrow<IllegalArgumentException> { listEnrollments.execute(ListEnrollmentsCommand(student, 2026, 0)) }
    }
})
