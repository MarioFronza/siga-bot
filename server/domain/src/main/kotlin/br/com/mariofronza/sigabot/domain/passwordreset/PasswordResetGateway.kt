package br.com.mariofronza.sigabot.domain.passwordreset

interface PasswordResetGateway {

    suspend fun save(reset: PasswordReset)

    suspend fun findByHash(tokenHash: ByteArray): PasswordReset?
}
