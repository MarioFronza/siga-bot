package br.com.mariofronza.sigabot.domain.enrollment

import br.com.mariofronza.sigabot.domain.AggregateRoot
import br.com.mariofronza.sigabot.domain.user.UserID

data class Enrollment(
    val studentId: UserID,
    val offering: SubjectOffering,
    val grade: Grade?,
    val absences: Int,
    val attendance: Attendance?,
    val result: String,
    val partialGrades: PartialGrades? = null,
) : AggregateRoot<EnrollmentID>() {

    init {
        require(absences >= 0) { "Absences $absences cannot be negative" }
    }

    override val id: EnrollmentID get() = EnrollmentID(studentId, offering.key)

    val outcome: SemesterOutcome get() = SemesterOutcome(grade, absences, attendance, result)

    fun differsFrom(previous: Enrollment?) =
        previous == null || offering != previous.offering || outcome != previous.outcome || partialGrades != previous.partialGrades

    companion object {
        fun record(
            studentId: UserID,
            offering: SubjectOffering,
            existing: Enrollment?,
            outcome: SemesterOutcome,
            partialGrades: PartialGrades? = null,
        ): Enrollment {
            val enrollment = Enrollment(
                studentId, offering, outcome.grade, outcome.absences, outcome.attendance, outcome.result,
                partialGrades ?: existing?.partialGrades,
            )
            val grade = outcome.grade
            if (existing != null && grade != null && existing.grade != grade) {
                enrollment.registerEvent(GradePosted(studentId, offering, grade))
            }
            val previousGrades = existing?.partialGrades ?: return enrollment
            partialGrades?.newlyGraded(previousGrades)?.forEach { (assessment, grade) ->
                enrollment.registerEvent(AssessmentGraded(studentId, offering, assessment.name, grade))
            }
            return enrollment
        }
    }
}
