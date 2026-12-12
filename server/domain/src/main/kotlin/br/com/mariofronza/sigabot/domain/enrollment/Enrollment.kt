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
) : AggregateRoot<EnrollmentID>() {

    init {
        require(absences >= 0) { "Absences $absences cannot be negative" }
    }

    override val id: EnrollmentID get() = EnrollmentID(studentId, offering.key)

    val outcome: SemesterOutcome get() = SemesterOutcome(grade, absences, attendance, result)

    fun differsFrom(previous: Enrollment?) = previous == null || offering != previous.offering || outcome != previous.outcome

    companion object {
        fun record(studentId: UserID, offering: SubjectOffering, existing: Enrollment?, outcome: SemesterOutcome): Enrollment {
            val enrollment = Enrollment(studentId, offering, outcome.grade, outcome.absences, outcome.attendance, outcome.result)
            val grade = outcome.grade
            if (existing != null && grade != null && existing.grade != grade) {
                enrollment.registerEvent(GradePosted(studentId, offering, grade))
            }
            return enrollment
        }
    }
}
