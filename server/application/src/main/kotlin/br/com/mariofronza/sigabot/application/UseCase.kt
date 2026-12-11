package br.com.mariofronza.sigabot.application

abstract class UseCase<in IN, out OUT> {

    abstract suspend fun execute(input: IN): OUT
}
