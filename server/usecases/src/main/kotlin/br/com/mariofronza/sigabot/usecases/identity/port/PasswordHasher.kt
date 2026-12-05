package br.com.mariofronza.sigabot.usecases.identity.port

interface PasswordHasher {

    fun hash(rawPassword: String): String

    fun matches(rawPassword: String, hash: String): Boolean
}
