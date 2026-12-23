package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.AssessmentOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.EnrollmentListOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.ListEnrollmentsCommand
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.EnrolledPeriodOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.ListEnrolledPeriodsCommand
import br.com.mariofronza.sigabot.domain.user.Role
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.mockk.coEvery
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import java.time.LocalDate

class EnrollmentAPITest : ApiSpec({

    test("lists the terms the student is enrolled in") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrolledPeriods.execute(ListEnrolledPeriodsCommand(user.id)) } returns listOf(EnrolledPeriodOutput(2026, 2), EnrolledPeriodOutput(2026, 1))

        api {
            val body = client.get("/api/v1/me/terms") { bearer(user) }.json()

            body.at(0, "year").text() shouldBe "2026"
            body.at(0, "term").text() shouldBe "2"
            body.at(1, "term").text() shouldBe "1"
        }
    }

    test("forbids an admin without the student role from reading grades") {
        val user = signedIn(Role.ADMIN)

        api {
            client.get("/api/v1/me/terms") { bearer(user) }.status shouldBe HttpStatusCode.Forbidden
        }
    }

    test("lists the enrollments of a term") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrollments.execute(ListEnrollmentsCommand(user.id, 2026, 1)) } returns listOf(EnrollmentListOutput.from(enrollment(user)))

        api {
            val first = client.get("/api/v1/me/terms/2026/1/enrollments") { bearer(user) }.json().at(0)

            first.at("subject").text() shouldBe "Banco de Dados"
            first.at("classSection").text() shouldBe "ESO-1"
            first.at("courseLoad").text() shouldBe "72"
            first.at("finalGrade").text() shouldBe "8.5"
            first.at("absences").text() shouldBe "2"
            first.at("attendancePercentage").text() shouldBe "95.0"
            first.at("result").text() shouldBe "Aprovado"
        }
    }

    test("writes the grades SIGA has no value for as null") {
        val user = signedIn(Role.STUDENT)
        coEvery { listEnrollments.execute(ListEnrollmentsCommand(user.id, 2026, 1)) } returns listOf(EnrollmentListOutput.from(enrollment(user).copy(grade = null, attendance = null)))

        api {
            val first = client.get("/api/v1/me/terms/2026/1/enrollments") { bearer(user) }.json().at(0).jsonObject

            first["finalGrade"] shouldBe JsonNull
            first["attendancePercentage"] shouldBe JsonNull
        }
    }

    test("lists the partial grades of each enrollment") {
        val user = signedIn(Role.STUDENT)
        val assessments = listOf(
            AssessmentOutput("T1", "Trabalho 1", LocalDate.of(2026, 3, 10), 7.0, 7.5),
            AssessmentOutput("P1", "Prova 1", null, null, null),
        )
        coEvery { listEnrollments.execute(ListEnrollmentsCommand(user.id, 2026, 1)) } returns
            listOf(EnrollmentListOutput.from(enrollment(user)).copy(partialAverage = 7.0, assessments = assessments))

        api {
            val first = client.get("/api/v1/me/terms/2026/1/enrollments") { bearer(user) }.json().at(0)

            first.at("partialAverage").text() shouldBe "7.0"
            first.at("assessments", 0, "code").text() shouldBe "T1"
            first.at("assessments", 0, "name").text() shouldBe "Trabalho 1"
            first.at("assessments", 0, "date").text() shouldBe "2026-03-10"
            first.at("assessments", 0, "grade").text() shouldBe "7.0"
            first.at("assessments", 0, "classAverage").text() shouldBe "7.5"
            first.at("assessments", 1).jsonObject["date"] shouldBe JsonNull
            first.at("assessments", 1).jsonObject["grade"] shouldBe JsonNull
        }
    }
})
