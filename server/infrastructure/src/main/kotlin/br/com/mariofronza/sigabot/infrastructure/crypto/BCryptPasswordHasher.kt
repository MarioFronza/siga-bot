package br.com.mariofronza.sigabot.infrastructure.crypto

import at.favre.lib.crypto.bcrypt.BCrypt
import br.com.mariofronza.sigabot.application.identity.port.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BCryptPasswordHasher(private val cost: Int = DEFAULT_COST) : PasswordHasher {

    override suspend fun hash(rawPassword: String): String = withContext(Dispatchers.Default) {
        BCrypt.withDefaults().hashToString(cost, rawPassword.toCharArray())
    }

    override suspend fun matches(rawPassword: String, hash: String): Boolean = withContext(Dispatchers.Default) {
        BCrypt.verifyer().verify(rawPassword.toCharArray(), hash).verified
    }

    companion object {
        const val DEFAULT_COST = 10
    }
}
