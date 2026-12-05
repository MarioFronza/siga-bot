package br.com.mariofronza.sigabot.infrastructure.crypto

import at.favre.lib.crypto.bcrypt.BCrypt
import br.com.mariofronza.sigabot.usecases.identity.port.PasswordHasher

class BCryptPasswordHasher(private val cost: Int = DEFAULT_COST) : PasswordHasher {

    override fun hash(rawPassword: String): String = BCrypt.withDefaults().hashToString(cost, rawPassword.toCharArray())

    override fun matches(rawPassword: String, hash: String): Boolean =
        BCrypt.verifyer().verify(rawPassword.toCharArray(), hash).verified

    companion object {
        /** The cost Spring Security's encoder used, so existing hashes keep their strength. */
        const val DEFAULT_COST = 10
    }
}
