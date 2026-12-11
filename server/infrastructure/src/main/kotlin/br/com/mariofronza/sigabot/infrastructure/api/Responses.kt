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
import br.com.mariofronza.sigabot.application.enrollment.retrieve.list.EnrollmentListOutput
import br.com.mariofronza.sigabot.application.enrollment.retrieve.periods.EnrolledPeriodOutput
import br.com.mariofronza.sigabot.application.notification.create.direct.NotifyStudentOutput
import br.com.mariofronza.sigabot.application.notification.retrieve.list.NotificationListOutput
import br.com.mariofronza.sigabot.application.session.create.CreateSessionOutput
import br.com.mariofronza.sigabot.application.session.refresh.RefreshSessionOutput
import br.com.mariofronza.sigabot.application.sync.retrieve.get.SyncStatusOutput
import br.com.mariofronza.sigabot.application.user.create.CreateUserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.get.UserOutput
import br.com.mariofronza.sigabot.application.user.retrieve.list.UserListOutput
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.UserID
import kotlin.time.toKotlinInstant

private fun userResponse(id: UserID, email: Email, fullName: String, roles: Set<Role>) =
    UserResponse(id.toString(), email.value, fullName, roles.map { RoleResponse.valueOf(it.name) }.toSet())

fun CreateUserOutput.toApi() = userResponse(id, email, fullName, roles)

fun UserOutput.toApi() = userResponse(id, email, fullName, roles)

fun UserListOutput.toApi() = userResponse(id, email, fullName, roles)

fun CreateSessionOutput.toApi() = SessionResponse(accessToken, refreshToken, userId.toString())

fun RefreshSessionOutput.toApi() = SessionResponse(accessToken, refreshToken, userId.toString())

fun EnrolledPeriodOutput.toApi() = Term(year, term)

fun EnrollmentListOutput.toApi() = EnrollmentResponse(
    subject = subject,
    classSection = classSection,
    courseLoad = courseLoad,
    finalGrade = finalGrade,
    absences = absences,
    attendancePercentage = attendancePercentage,
    result = result,
)

fun SyncStatusOutput.toApi() = SyncStatusResponse(
    lastSyncedAt = lastSyncedAt?.toKotlinInstant(),
    nextRunAt = nextRunAt.toKotlinInstant(),
    running = running,
    pending = pending,
    attempts = attempts,
    lastErrorReason = lastErrorReason?.let { SyncFailureReasonResponse.valueOf(it.name) },
)

fun NotificationListOutput.toApi() = NotificationResponse(
    id = id.value,
    message = message,
    kind = NotificationKindResponse.valueOf(kind.name),
    createdAt = createdAt.toKotlinInstant(),
)

fun NotifyStudentOutput.toApi() = SentNotification(
    id = id.value,
    message = message,
    kind = NotificationKindResponse.valueOf(kind.name),
    createdAt = createdAt.toKotlinInstant(),
    recipient = SentNotification.Recipient(recipientId.toString(), recipientName),
)

fun <T, R> Pagination<T>.toApi(transform: (T) -> R) = PageResponse(
    content = items.map(transform),
    page = PageResponse.Metadata(
        size = perPage,
        number = currentPage,
        totalElements = total,
        totalPages = ((total + perPage - 1) / perPage).toInt(),
    ),
)
