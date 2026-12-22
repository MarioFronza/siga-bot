package br.com.mariofronza.sigabot.domain.exceptions

import arrow.core.raise.Raise
import arrow.core.raise.withError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.domain.validation.Validator
import br.com.mariofronza.sigabot.domain.validation.handler.Notification

sealed interface DomainError

sealed interface NotFound : DomainError

sealed interface Conflict : DomainError

data class InvalidInput(val notification: Notification) : DomainError {

    companion object {
        context(raise: Raise<InvalidInput>)
        fun validate(vararg validators: Validator) = raise.withError(::InvalidInput) { Notification.validate(*validators) }
    }
}

sealed interface UserError : DomainError

data object EmailAlreadyRegistered : UserError, Conflict

data object AcademicAccountAlreadyRegistered : UserError, Conflict

data class UserNotFound(val id: UserID) : UserError, NotFound

data class NoAcademicAccount(val id: UserID, val institution: InstitutionCode) : UserError

data object WrongPassword : UserError

sealed interface SessionError : DomainError

data object InvalidCredentials : SessionError

data class InvalidRefreshToken(val reason: String) : SessionError

sealed interface PasswordResetError : DomainError

data object ResetLinkExpired : PasswordResetError

sealed interface AcademicSystemError : DomainError

data object SigaCredentialRejected : AcademicSystemError

data class SigaUnavailable(val reason: String) : AcademicSystemError

data class SigaLayoutChanged(val reason: String) : AcademicSystemError

data class SigaPeriodNotFound(val period: String) : AcademicSystemError, NotFound

sealed interface NotificationError : DomainError

data class PushFailed(val reason: String) : NotificationError
