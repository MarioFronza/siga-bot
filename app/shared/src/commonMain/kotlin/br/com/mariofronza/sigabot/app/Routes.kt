package br.com.mariofronza.sigabot.app

import br.com.mariofronza.sigabot.api.TokenStore
import kotlinx.serialization.Serializable

@Serializable
data object SignIn

@Serializable
data object SignUp

@Serializable
data object Home

@Serializable
data object Notifications

@Serializable
data object Profile

@Serializable
data object UpdateSigaCredential

@Serializable
data object AppearanceSettings

suspend fun startDestination(tokens: TokenStore): Any = if (tokens.load() == null) SignIn else Home
