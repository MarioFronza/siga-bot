package br.com.mariofronza.sigabot.application.enrollment.retrieve.periods

import br.com.mariofronza.sigabot.domain.enrollment.EnrollmentGateway
import br.com.mariofronza.sigabot.domain.period.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.UserID
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

class ListEnrolledPeriodsUseCaseTest : FunSpec({

    test("lists the periods a student has enrollments in") {
        val student = UserID.generate()
        val enrollments: EnrollmentGateway = mockk()
        coEvery { enrollments.findPeriods(student) } returns listOf(AcademicPeriod(2026, 1), AcademicPeriod(2025, 2))

        DefaultListEnrolledPeriodsUseCase(enrollments).execute(ListEnrolledPeriodsCommand(student)) shouldBe
            listOf(EnrolledPeriodOutput(2026, 1), EnrolledPeriodOutput(2025, 2))
    }
})
