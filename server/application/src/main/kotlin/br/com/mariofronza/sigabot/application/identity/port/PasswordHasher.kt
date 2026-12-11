package br.com.mariofronza.sigabot.application.identity.port

interface PasswordHasher {

    suspend fun hash(rawPassword: String): String

    suspend fun matches(rawPassword: String, hash: String): Boolean
}
