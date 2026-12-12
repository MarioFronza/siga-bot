package br.com.mariofronza.sigabot.application

import arrow.core.Either
import arrow.core.getOrElse

fun <E, A> Either<E, A>.success(): A = getOrElse { throw AssertionError("Unexpected $it") }

fun <E, A> Either<E, A>.failure(): E = swap().getOrElse { throw AssertionError("Expected an error, got $it") }
