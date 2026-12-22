package br.com.mariofronza.sigabot.infrastructure.user

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.exceptions.AcademicAccountAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.EmailAlreadyRegistered
import br.com.mariofronza.sigabot.domain.exceptions.UserError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.pagination.Pagination
import br.com.mariofronza.sigabot.domain.pagination.SearchQuery
import br.com.mariofronza.sigabot.domain.user.AcademicAccount
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.Role
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserGateway
import br.com.mariofronza.sigabot.domain.user.UserID
import br.com.mariofronza.sigabot.infrastructure.institution.institutionKey
import br.com.mariofronza.sigabot.infrastructure.persistence.inTransaction
import br.com.mariofronza.sigabot.infrastructure.persistence.jdbc
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.ACADEMIC_ACCOUNTS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.INSTITUTIONS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.ROLES
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USERS
import br.com.mariofronza.sigabot.infrastructure.persistence.jooq.tables.references.USER_ROLES
import br.com.mariofronza.sigabot.infrastructure.persistence.notNull
import org.jooq.Condition
import org.jooq.DSLContext
import org.jooq.Field
import org.jooq.exception.DataAccessException
import org.jooq.impl.DSL.currentOffsetDateTime
import org.jooq.impl.DSL.excluded
import org.jooq.impl.DSL.field
import org.jooq.impl.DSL.multiset
import org.jooq.impl.DSL.row
import org.jooq.impl.DSL.select
import org.jooq.impl.DSL.value
import org.postgresql.util.PSQLException

internal fun userKey(id: UserID): Field<Long?> =
    field(select(USERS.ID).from(USERS).where(USERS.EXTERNAL_ID.eq(id.value)))

class UserPostgresGateway(
    private val dsl: DSLContext,
) : UserGateway {

    override suspend fun findAllActive(): List<User> = jdbc { fetch(USERS.ACTIVE.isTrue) }

    override suspend fun findById(id: UserID): User? = jdbc { fetch(USERS.EXTERNAL_ID.eq(id.value)).singleOrNull() }

    override suspend fun findByEmail(email: Email): User? = jdbc { fetch(USERS.EMAIL.eq(email.value)).singleOrNull() }

    override suspend fun search(query: SearchQuery): Pagination<User> = jdbc {
        val matches = USERS.EMAIL.containsIgnoreCase(query.terms).or(USERS.FULL_NAME.containsIgnoreCase(query.terms))
        Pagination(query.page, query.perPage, dsl.fetchCount(USERS, matches).toLong(), fetch(matches, query))
    }

    override suspend fun existsByLoginDigest(institution: InstitutionCode, loginDigest: ByteArray): Boolean = jdbc {
        dsl.fetchExists(
            ACADEMIC_ACCOUNTS,
            ACADEMIC_ACCOUNTS.INSTITUTION_ID.eq(institutionKey(institution)).and(ACADEMIC_ACCOUNTS.LOGIN_DIGEST.eq(loginDigest)),
        )
    }

    context(conflict: Raise<UserError>)
    override suspend fun register(user: User): User = try {
        save(user)
    } catch (e: DataAccessException) {
        when (e.getCause(PSQLException::class.java)?.serverErrorMessage?.constraint) {
            "users_email_key" -> conflict.raise(EmailAlreadyRegistered)
            "academic_accounts_institution_id_login_digest_key" -> conflict.raise(AcademicAccountAlreadyRegistered)
            else -> throw e
        }
    }

    override suspend fun delete(id: UserID) {
        jdbc { dsl.deleteFrom(USERS).where(USERS.EXTERNAL_ID.eq(id.value)).execute() }
    }

    override suspend fun save(user: User): User = dsl.inTransaction { jdbc {
        if (dsl.fetchExists(USERS, USERS.EXTERNAL_ID.eq(user.id.value))) update(user) else insert(user)
        user
    } }

    private fun fetch(condition: Condition, page: SearchQuery? = null): List<User> =
        dsl.select(
            USERS,
            multiset(
                select(ROLES)
                    .from(USER_ROLES)
                    .join(ROLES).on(ROLES.ID.eq(USER_ROLES.ROLE_ID))
                    .where(USER_ROLES.USER_ID.eq(USERS.ID))
            ).convertFrom { roles -> roles.map { (role) -> Role.valueOf(role.name) }.toSet() },
            multiset(
                select(ACADEMIC_ACCOUNTS, INSTITUTIONS)
                    .from(ACADEMIC_ACCOUNTS)
                    .join(INSTITUTIONS).on(INSTITUTIONS.ID.eq(ACADEMIC_ACCOUNTS.INSTITUTION_ID))
                    .where(ACADEMIC_ACCOUNTS.USER_ID.eq(USERS.ID))
            ).convertFrom { accounts ->
                accounts.map { (account, institution) ->
                    AcademicAccount(
                        institution = InstitutionCode(institution.code),
                        loginCiphertext = account.loginCiphertext,
                        loginDigest = account.loginDigest,
                        passwordCiphertext = account.passwordCiphertext,
                    )
                }
            },
        )
            .from(USERS)
            .where(condition)
            .orderBy(USERS.FULL_NAME, USERS.EMAIL)
            .limit(page?.perPage ?: Int.MAX_VALUE)
            .offset(page?.offset ?: 0)
            .fetch { (row, roles, accounts) ->
                User(
                    id = UserID(row.notNull(USERS.EXTERNAL_ID)),
                    isActive = row.notNull(USERS.ACTIVE),
                    fullName = row.notNull(USERS.FULL_NAME),
                    email = Email.of(row.email),
                    passwordHash = row.passwordHash,
                    roles = roles,
                    academicAccounts = accounts,
                )
            }

    private fun update(user: User) {
        dsl.update(USERS)
            .set(USERS.EMAIL, user.email.value)
            .set(USERS.PASSWORD_HASH, user.passwordHash)
            .set(USERS.FULL_NAME, user.fullName)
            .set(USERS.ACTIVE, user.isActive)
            .set(USERS.UPDATED_AT, currentOffsetDateTime())
            .where(USERS.EXTERNAL_ID.eq(user.id.value))
            .execute()
        dsl.deleteFrom(USER_ROLES).where(USER_ROLES.USER_ID.eq(userKey(user.id))).execute()
        insertRoles(userKey(user.id), user.roles)
        saveAccounts(userKey(user.id), user.academicAccounts)
    }

    private fun saveAccounts(userId: Field<Long?>, accounts: List<AcademicAccount>) {
        accounts.forEach {
            dsl.insertInto(ACADEMIC_ACCOUNTS)
                .set(ACADEMIC_ACCOUNTS.USER_ID, userId)
                .set(ACADEMIC_ACCOUNTS.INSTITUTION_ID, institutionKey(it.institution))
                .set(ACADEMIC_ACCOUNTS.LOGIN_CIPHERTEXT, it.loginCiphertext)
                .set(ACADEMIC_ACCOUNTS.LOGIN_DIGEST, it.loginDigest)
                .set(ACADEMIC_ACCOUNTS.PASSWORD_CIPHERTEXT, it.passwordCiphertext)
                .onConflict(ACADEMIC_ACCOUNTS.USER_ID, ACADEMIC_ACCOUNTS.INSTITUTION_ID)
                .doUpdate()
                .set(ACADEMIC_ACCOUNTS.LOGIN_CIPHERTEXT, excluded(ACADEMIC_ACCOUNTS.LOGIN_CIPHERTEXT))
                .set(ACADEMIC_ACCOUNTS.LOGIN_DIGEST, excluded(ACADEMIC_ACCOUNTS.LOGIN_DIGEST))
                .set(ACADEMIC_ACCOUNTS.PASSWORD_CIPHERTEXT, excluded(ACADEMIC_ACCOUNTS.PASSWORD_CIPHERTEXT))
                .set(ACADEMIC_ACCOUNTS.UPDATED_AT, currentOffsetDateTime())
                .where(
                    row(ACADEMIC_ACCOUNTS.LOGIN_CIPHERTEXT, ACADEMIC_ACCOUNTS.LOGIN_DIGEST, ACADEMIC_ACCOUNTS.PASSWORD_CIPHERTEXT).isDistinctFrom(
                        excluded(ACADEMIC_ACCOUNTS.LOGIN_CIPHERTEXT),
                        excluded(ACADEMIC_ACCOUNTS.LOGIN_DIGEST),
                        excluded(ACADEMIC_ACCOUNTS.PASSWORD_CIPHERTEXT),
                    ),
                )
                .execute()
        }
    }

    private fun insertRoles(userId: Field<Long?>, roles: Set<Role>) {
        roles.forEach {
            dsl.insertInto(USER_ROLES)
                .set(USER_ROLES.USER_ID, userId)
                .set(USER_ROLES.ROLE_ID, field(select(ROLES.ID).from(ROLES).where(ROLES.NAME.eq(it.name))))
                .execute()
        }
    }

    private fun insert(user: User) {
        val id = dsl.insertInto(USERS)
            .set(USERS.EXTERNAL_ID, user.id.value)
            .set(USERS.EMAIL, user.email.value)
            .set(USERS.PASSWORD_HASH, user.passwordHash)
            .set(USERS.FULL_NAME, user.fullName)
            .set(USERS.ACTIVE, user.isActive)
            .returning(USERS.ID)
            .fetchSingle { it.id }
        insertRoles(value<Long?>(id), user.roles)
        saveAccounts(value<Long?>(id), user.academicAccounts)
    }
}
