package br.com.mariofronza.sigabot.domain.user

interface CredentialCipher {

    fun encrypt(plainText: String): String

    fun decrypt(cipherText: String): String

    fun digest(value: String): ByteArray
}
