package br.com.mariofronza.sigabot.domain.user

interface PasswordHasher {

    suspend fun hash(rawPassword: String): String

    suspend fun matches(rawPassword: String, hash: String): Boolean
}
