package br.com.mariofronza.sigabot.infrastructure.api

import br.com.mariofronza.sigabot.api.Enrollment as EnrollmentResponse
import br.com.mariofronza.sigabot.api.Notification as NotificationResponse
import br.com.mariofronza.sigabot.api.NotificationKind as NotificationKindResponse
import br.com.mariofronza.sigabot.api.Page as PageResponse
import br.com.mariofronza.sigabot.api.Role as RoleResponse
import br.com.mariofronza.sigabot.api.SentNotification
import br.com.mariofronza.sigabot.api.Session as SessionResponse
import br.com.mariofronza.sigabot.api.SyncFailureReason as SyncFailureReasonResponse
import br.com.mariofronza.sigabot.api.SyncStatus as SyncStatusResponse
import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.api.User as UserResponse
import br.com.mariofronza.sigabot.domain.enrollment.Enrollment
import br.com.mariofronza.sigabot.domain.notification.Notification
import br.com.mariofronza.sigabot.domain.term.AcademicPeriod
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.application.academic.port.SyncStatus
import br.com.mariofronza.sigabot.application.identity.Session
import br.com.mariofronza.sigabot.application.notification.NotifyStudent
import br.com.mariofronza.sigabot.application.shared.Page
import java.time.Instant
import kotlin.time.toKotlinInstant

fun User.toApi() = UserResponse(id.toString(), email.value, fullName, roles.map { RoleResponse.valueOf(it.name) }.toSet())

fun Session.toApi() = SessionResponse(accessToken, refreshToken, userId.toString())

fun AcademicPeriod.toApi() = Term(year, term)

fun Enrollment.toApi() = EnrollmentResponse(
    subject = offering.subject,
    classSection = offering.classSection,
    courseLoad = offering.courseLoad,
    finalGrade = grade?.value,
    absences = absences,
    attendancePercentage = attendance?.percentage,
    result = result,
)

fun SyncStatus.toApi() = SyncStatusResponse(
    lastSyncedAt = lastSyncedAt?.toKotlinInstant(),
    nextRunAt = nextRunAt.toKotlinInstant(),
    running = running,
    pending = pending,
    attempts = attempts,
    lastErrorReason = lastErrorReason?.let { SyncFailureReasonResponse.valueOf(it.name) },
)

fun Notification.toApi() = NotificationResponse(
    id = checkNotNull(id) { "Notification has no id until it is saved" },
    message = message,
    kind = NotificationKindResponse.valueOf(kind.name),
    createdAt = checkNotNull<Instant>(createdAt) { "Notification has no creation time until it is saved" }.toKotlinInstant(),
)

fun NotifyStudent.Sent.toApi() = notification.toApi().let {
    SentNotification(it.id, it.message, it.kind, it.createdAt, SentNotification.Recipient(recipient.id.toString(), recipient.fullName))
}

fun <T, R> Page<T>.toApi(transform: (T) -> R) = PageResponse(
    content = items.map(transform),
    page = PageResponse.Metadata(
        size = request.size,
        number = request.number,
        totalElements = totalItems,
        totalPages = ((totalItems + request.size - 1) / request.size).toInt(),
    ),
)
