package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.Term
import br.com.mariofronza.sigabot.api.TokenStore
import kotlinx.serialization.Serializable

@Serializable
data object SignIn

@Serializable
data object SignUp

@Serializable
data class ForgotPassword(val email: String = "")

@Serializable
data class NewPassword(val token: String)

@Serializable
data class Home(val year: Int? = null, val term: Int? = null) {
    val opening: Term? get() = year?.let { year -> term?.let { Term(year, it) } }
}

@Serializable
data class SubjectDetail(val year: Int, val term: Int, val subject: String, val classSection: String) {
    val period: Term get() = Term(year, term)
}

@Serializable
data object Notifications

@Serializable
data object Profile

@Serializable
data object UpdateSigaCredential

@Serializable
data object AppearanceSettings

suspend fun startDestination(tokens: TokenStore, resetToken: String? = null): Any = when {
    resetToken != null -> NewPassword(resetToken)
    tokens.load() == null -> SignIn
    else -> Home()
}
