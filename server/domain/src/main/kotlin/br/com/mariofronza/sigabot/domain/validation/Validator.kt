package br.com.mariofronza.sigabot.domain.validation

import arrow.core.raise.RaiseAccumulate

abstract class Validator {

    context(_: RaiseAccumulate<Error>)
    abstract fun validate()
}
