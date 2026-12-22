package br.com.mariofronza.sigabot.application.passwordreset.reset

data class ResetPasswordCommand(val token: String, val password: String)
