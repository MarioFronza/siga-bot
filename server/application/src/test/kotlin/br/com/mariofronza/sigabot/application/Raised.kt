package br.com.mariofronza.sigabot.application

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.raise.Raise
import arrow.core.raise.recover
import br.com.mariofronza.sigabot.domain.exceptions.DomainError

inline fun assertRaised(block: Raise<DomainError>.() -> Unit): DomainError =
    recover({
        block()
        throw AssertionError("Expected an error to be raised")
    }) { it }

inline fun <A> succeeding(block: Raise<DomainError>.() -> A): A =
    recover(block) { throw AssertionError("Unexpected $it") }

fun <E, A> Either<E, A>.success(): A = getOrElse { throw AssertionError("Unexpected $it") }

fun <E, A> Either<E, A>.failure(): E = swap().getOrElse { throw AssertionError("Expected an error, got $it") }
