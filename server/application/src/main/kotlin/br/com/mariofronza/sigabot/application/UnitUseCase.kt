package br.com.mariofronza.sigabot.application

abstract class UnitUseCase<in IN> {

    abstract suspend fun execute(input: IN)
}
