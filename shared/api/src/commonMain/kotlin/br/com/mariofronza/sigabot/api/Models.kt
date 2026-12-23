package br.com.mariofronza.sigabot.api

import kotlin.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SignUpRequest(val email: String, val password: String, val sigaCredential: SigaCredential)

@Serializable
data class SigaCredential(val cpf: String, val password: String)

@Serializable
enum class Role { STUDENT, ADMIN }

@Serializable
data class User(val id: String, val email: String, val fullName: String, val roles: Set<Role>)

@Serializable
data class Credentials(val email: String, val password: String)

@Serializable
data class DeleteAccountRequest(val password: String)

@Serializable
data class PasswordResetRequest(val email: String)

@Serializable
data class NewPasswordRequest(val password: String)

@Serializable
data class Session(val accessToken: String, val refreshToken: String, val userId: String)

@Serializable
data class RefreshRequest(val refreshToken: String)

@Serializable
data class Term(val year: Int, val term: Int)

@Serializable
data class Enrollment(
    val subject: String,
    val classSection: String,
    val courseLoad: Int,
    val finalGrade: Double?,
    val absences: Int,
    val attendancePercentage: Double?,
    val result: String,
    val partialAverage: Double? = null,
    val assessments: List<Assessment> = emptyList(),
)

@Serializable
data class Assessment(
    val code: String,
    val name: String,
    val date: String?,
    val grade: Double?,
    val classAverage: Double?,
)

@Serializable
data class SyncRequest(val scope: SyncScope? = null, val year: Int? = null, val term: Int? = null) {
    companion object {
        fun of(term: Term) = SyncRequest(year = term.year, term = term.term)
        fun everything() = SyncRequest(scope = SyncScope.FULL)
    }
}

@Serializable
enum class SyncScope {
    @SerialName("term")
    TERM,

    @SerialName("full")
    FULL,
}

@Serializable
data class SyncStatus(
    val lastSyncedAt: Instant?,
    val nextRunAt: Instant,
    val running: Boolean,
    val pending: Boolean,
    val attempts: Int,
    val lastErrorReason: SyncFailureReason?,
)

@Serializable
enum class SyncFailureReason { INVALID_CREDENTIAL, SIGA_UNAVAILABLE, SIGA_CHANGED, UNKNOWN }

@Serializable
enum class NotificationKind { GRADE_POSTED, ANNOUNCEMENT }

@Serializable
data class Notification(val id: Long, val message: String, val kind: NotificationKind, val createdAt: Instant, val term: Term? = null)

@Serializable
data class NotificationRequest(val message: String)

@Serializable
data class SentNotification(
    val id: Long,
    val message: String,
    val kind: NotificationKind,
    val createdAt: Instant,
    val recipient: Recipient,
) {
    @Serializable
    data class Recipient(val id: String, val fullName: String)
}

@Serializable
data class Page<T>(val content: List<T>, val page: Metadata) {
    @Serializable
    data class Metadata(val size: Int, val number: Int, val totalElements: Long, val totalPages: Int)
}

@Serializable
data class Problem(
    val type: String? = null,
    val status: Int,
    val title: String? = null,
    val detail: String? = null,
    val instance: String? = null,
    val field: String? = null,
    val errors: List<InvalidField>? = null,
) {
    @Serializable
    data class InvalidField(val field: String, val message: String?)
}
