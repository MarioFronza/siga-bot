package br.com.mariofronza.sigabot.infrastructure.enrollment.siga

import arrow.core.raise.Raise
import arrow.core.raise.recover

inline fun <E> assertRaised(block: Raise<E>.() -> Unit): E =
    recover({
        block()
        throw AssertionError("Expected an error to be raised")
    }) { it }

inline fun <E, A> succeeding(block: Raise<E>.() -> A): A =
    recover(block) { throw AssertionError("Unexpected $it") }
