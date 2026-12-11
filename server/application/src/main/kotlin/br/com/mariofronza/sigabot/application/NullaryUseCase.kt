package br.com.mariofronza.sigabot.application

abstract class NullaryUseCase<out OUT> {

    abstract suspend fun execute(): OUT
}
