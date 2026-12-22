package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.app.design.AgisButton
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.AgisTopBar
import br.com.mariofronza.sigabot.app.design.Avatar
import br.com.mariofronza.sigabot.app.design.ButtonStyle
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.ToastHost

@Composable
fun ProfileScreen(viewModel: ProfileViewModel, onSignedOut: () -> Unit, bottomBar: @Composable () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.message)
    Scaffold(topBar = { AgisTopBar("Perfil") }, bottomBar = bottomBar, snackbarHost = { ToastHost() }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(AgisSpace.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AgisSpace.lg)) {
                ProfileHeader(state.fullName, state.email)
                AgisButton("Sair", { viewModel.signOut() }, style = ButtonStyle.Ghost)
            }
        }
    }
}

@Composable
private fun ProfileHeader(fullName: String, email: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = AgisSpace.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AgisSpace.xs),
    ) {
        Avatar(fullName, size = 88.dp)
        Text(fullName, style = AgisTheme.type.title, modifier = Modifier.padding(top = AgisSpace.sm))
        Text(email, style = AgisTheme.type.body, color = AgisTheme.colors.textSecondary)
    }
}
