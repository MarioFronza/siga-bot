package br.com.mariofronza.sigabot.entity.error

import arrow.core.NonEmptyList
import br.com.mariofronza.sigabot.entity.institution.InstitutionCode
import br.com.mariofronza.sigabot.entity.user.UserId

sealed interface DomainError

data class InvalidField(val field: String, val message: String)

data class InvalidInput(val errors: NonEmptyList<InvalidField>) : DomainError

sealed interface UserError : DomainError

data object EmailAlreadyRegistered : UserError

data object AcademicAccountAlreadyRegistered : UserError

data class UserNotFound(val id: UserId) : UserError

data class NoAcademicAccount(val id: UserId, val institution: InstitutionCode) : UserError

sealed interface SessionError : DomainError

data object InvalidCredentials : SessionError

data class InvalidRefreshToken(val reason: String) : SessionError

sealed interface AcademicSystemError : DomainError

data object SigaCredentialRejected : AcademicSystemError

data class SigaUnavailable(val reason: String) : AcademicSystemError

data class SigaLayoutChanged(val reason: String) : AcademicSystemError

data class SigaPeriodNotFound(val period: String) : AcademicSystemError

sealed interface NotificationError : DomainError

data class PushFailed(val reason: String) : NotificationError
