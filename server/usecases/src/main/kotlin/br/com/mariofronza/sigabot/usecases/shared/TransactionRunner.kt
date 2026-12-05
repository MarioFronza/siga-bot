package br.com.mariofronza.sigabot.usecases.shared

interface TransactionRunner {

    suspend fun <T> inTransaction(block: suspend () -> T): T
}
