package br.com.mariofronza.sigabot.application.identity.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.domain.error.UserError
import br.com.mariofronza.sigabot.domain.institution.InstitutionCode
import br.com.mariofronza.sigabot.domain.user.Email
import br.com.mariofronza.sigabot.domain.user.User
import br.com.mariofronza.sigabot.domain.user.UserId
import br.com.mariofronza.sigabot.application.shared.Page
import br.com.mariofronza.sigabot.application.shared.PageRequest

interface UserRepository {

    suspend fun findAllActive(): List<User>

    suspend fun findById(id: UserId): User?

    suspend fun findByEmail(email: Email): User?

    suspend fun search(query: String, request: PageRequest): Page<User>

    suspend fun existsByLoginDigest(institution: InstitutionCode, loginDigest: ByteArray): Boolean

    suspend fun save(user: User): User

    context(_: Raise<UserError>)
    suspend fun register(user: User): User
}
