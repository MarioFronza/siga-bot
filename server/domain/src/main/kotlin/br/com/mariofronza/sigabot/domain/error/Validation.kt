package br.com.mariofronza.sigabot.domain.error

import arrow.core.raise.Raise
import arrow.core.raise.context.ensure
import arrow.core.raise.context.withError

context(_: Raise<InvalidField>)
inline fun <A> field(name: String, rule: context(Raise<String>) () -> A): A =
    withError({ message: String -> InvalidField(name, message) }) { rule() }

context(_: Raise<String>)
fun notBlank(value: String): String = value.also { ensure(it.isNotBlank()) { "must not be blank" } }

context(_: Raise<String>)
fun atMost(length: Int, value: String): String =
    value.also { ensure(it.length <= length) { "size must be between 0 and $length" } }
