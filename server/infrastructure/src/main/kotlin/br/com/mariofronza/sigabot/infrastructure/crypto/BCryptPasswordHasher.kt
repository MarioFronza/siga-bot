package br.com.mariofronza.sigabot.infrastructure.crypto

import at.favre.lib.crypto.bcrypt.BCrypt
import br.com.mariofronza.sigabot.usecases.identity.port.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Hashes on Dispatchers.Default, since BCrypt is deliberately slow and must not hold a request thread. */
class BCryptPasswordHasher(private val cost: Int = DEFAULT_COST) : PasswordHasher {

    override suspend fun hash(rawPassword: String): String = withContext(Dispatchers.Default) {
        BCrypt.withDefaults().hashToString(cost, rawPassword.toCharArray())
    }

    override suspend fun matches(rawPassword: String, hash: String): Boolean = withContext(Dispatchers.Default) {
        BCrypt.verifyer().verify(rawPassword.toCharArray(), hash).verified
    }

    companion object {
        /** The cost Spring Security's encoder used, so existing hashes keep their strength. */
        const val DEFAULT_COST = 10
    }
}
