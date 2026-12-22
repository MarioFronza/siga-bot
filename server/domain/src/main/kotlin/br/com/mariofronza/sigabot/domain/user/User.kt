package br.com.mariofronza.sigabot.domain.user

import arrow.core.raise.Raise
import arrow.core.raise.context.ensureNotNull
import br.com.mariofronza.sigabot.domain.AggregateRoot
import br.com.mariofronza.sigabot.domain.exceptions.NoAcademicAccount
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode

data class User(
    override val id: UserID = UserID.generate(),
    val isActive: Boolean,
    val fullName: String = "",
    val email: Email,
    val passwordHash: String,
    val roles: Set<Role>,
    val academicAccounts: List<AcademicAccount>,
) : AggregateRoot<UserID>() {
    val username: String
        get() = if (fullName.isNotEmpty()) fullName.split(" ").first() else ""

    context(_: Raise<NoAcademicAccount>)
    fun accountAt(institution: InstitutionCode): AcademicAccount =
        ensureNotNull(academicAccounts.firstOrNull { it.institution == institution }) { NoAcademicAccount(id, institution) }

    fun rename(fullName: String) = copy(fullName = fullName)

    fun changePassword(passwordHash: String) = copy(passwordHash = passwordHash)

    fun grant(role: Role) = copy(roles = roles + role)

    fun replaceAccount(account: AcademicAccount) =
        copy(academicAccounts = academicAccounts.filterNot { it.institution == account.institution } + account)

    companion object {
        fun registerStudent(email: Email, passwordHash: String, account: AcademicAccount) = User(
            isActive = true,
            email = email,
            passwordHash = passwordHash,
            roles = setOf(Role.STUDENT),
            academicAccounts = listOf(account),
        )
    }
}
