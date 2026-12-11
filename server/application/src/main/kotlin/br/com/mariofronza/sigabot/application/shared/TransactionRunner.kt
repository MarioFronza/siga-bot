package br.com.mariofronza.sigabot.application.shared

interface TransactionRunner {

    suspend fun <T> inTransaction(block: suspend () -> T): T
}
