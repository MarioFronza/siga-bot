package br.com.mariofronza.sigabot.application.user.create

data class CreateUserCommand(val email: String, val password: String, val cpf: String, val sigaPassword: String)
