package br.com.mariofronza.sigabot.usecases.identity.port

import arrow.core.raise.Raise
import br.com.mariofronza.sigabot.entity.error.UserError
import br.com.mariofronza.sigabot.entity.institution.InstitutionCode
import br.com.mariofronza.sigabot.entity.user.Email
import br.com.mariofronza.sigabot.entity.user.User
import br.com.mariofronza.sigabot.entity.user.UserId
import br.com.mariofronza.sigabot.usecases.shared.Page
import br.com.mariofronza.sigabot.usecases.shared.PageRequest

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
