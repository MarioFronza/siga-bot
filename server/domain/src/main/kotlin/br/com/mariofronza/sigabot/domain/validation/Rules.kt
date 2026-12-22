package br.com.mariofronza.sigabot.domain.validation

import arrow.core.raise.Raise
import arrow.core.raise.context.ensure
import arrow.core.raise.context.withError

context(_: Raise<Error>)
inline fun <A> field(name: String, rule: context(Raise<String>) () -> A): A =
    withError({ message: String -> Error(name, message) }) { rule() }

context(_: Raise<String>)
fun notBlank(value: String): String = value.also { ensure(it.isNotBlank()) { "must not be blank" } }

context(_: Raise<String>)
fun atMost(length: Int, value: String): String =
    value.also { ensure(it.length <= length) { "size must be between 0 and $length" } }

context(_: Raise<String>)
fun atLeast(length: Int, value: String): String =
    value.also { ensure(it.length >= length) { "size must be at least $length" } }
