package br.com.mariofronza.sigabot.app

interface Push {
    fun login(externalId: String)
    fun logout()
    suspend fun requestPermission()
}

object NoPush : Push {
    override fun login(externalId: String) = Unit
    override fun logout() = Unit
    override suspend fun requestPermission() = Unit
}
