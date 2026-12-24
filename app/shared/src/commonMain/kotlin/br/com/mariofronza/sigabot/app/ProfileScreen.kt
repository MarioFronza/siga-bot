package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import br.com.mariofronza.sigabot.app.design.AgisPageHeader
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.PageFrame
import br.com.mariofronza.sigabot.app.design.PageWidth
import br.com.mariofronza.sigabot.app.design.SectionLabel
import br.com.mariofronza.sigabot.app.design.WindowWidth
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.app.design.AgisDialog
import br.com.mariofronza.sigabot.app.design.AgisIcons
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisTextField
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.AgisTopBar
import br.com.mariofronza.sigabot.app.design.Avatar
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.ListDivider
import br.com.mariofronza.sigabot.app.design.ListGroup
import br.com.mariofronza.sigabot.app.design.ListRow
import br.com.mariofronza.sigabot.app.design.LocalToast
import br.com.mariofronza.sigabot.app.design.ToastHost
import br.com.mariofronza.sigabot.app.design.Tone

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    theme: ThemeMode,
    onSigaCredential: () -> Unit,
    onAppearance: () -> Unit,
    onSignedOut: () -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var deleting by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    ErrorToast(state.message)
    val toasts = LocalToast.current
    LaunchedEffect(state.syncsRequested) {
        if (state.syncsRequested > 0) toasts.show("Buscando todos os períodos no SIGA", Tone.Info)
    }
    if (LocalWindowWidth.current >= WindowWidth.Expanded) {
        WideProfile(state, theme, onSyncAll = { viewModel.syncAll() }, onSigaCredential, onAppearance, onSignOut = { viewModel.signOut() }, onDelete = { deleting = true })
    } else {
        Scaffold(topBar = { AgisTopBar("Perfil") }, bottomBar = bottomBar, snackbarHost = { ToastHost() }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(AgisSpace.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AgisSpace.lg)) {
                    ProfileHeader(state.fullName, state.email)
                    ListGroup {
                        ListRow("Sincronizar todos os períodos", AgisIcons.Sync, { viewModel.syncAll() })
                        ListDivider()
                        ListRow("Credenciais do SIGA", AgisIcons.Key, onSigaCredential, chevron = true)
                        ListDivider()
                        ListRow("Aparência", AgisIcons.Eye, onAppearance, value = theme.label, chevron = true)
                    }
                    ListGroup {
                        ListRow("Sair", AgisIcons.Logout, { viewModel.signOut() }, danger = true)
                        ListDivider()
                        ListRow("Excluir conta", AgisIcons.Trash, { deleting = true }, danger = true)
                    }
                }
            }
        }
    }
    if (deleting) DeleteAccountDialog(state, onDelete = { viewModel.deleteAccount(it) }, onDismiss = { deleting = false })
}

@Composable
private fun WideProfile(
    state: ProfileState,
    theme: ThemeMode,
    onSyncAll: () -> Unit,
    onSigaCredential: () -> Unit,
    onAppearance: () -> Unit,
    onSignOut: () -> Unit,
    onDelete: () -> Unit,
) {
    PageFrame(PageWidth.Reading) {
        Scaffold(snackbarHost = { ToastHost() }, topBar = { AgisPageHeader("Perfil") }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = AgisSpace.xl),
                verticalArrangement = Arrangement.spacedBy(AgisSpace.sm),
            ) {
                SectionLabel("Conta", Modifier.semantics { heading() })
                ListGroup {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = AgisSpace.lg, vertical = AgisSpace.md),
                        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(state.fullName)
                        Column {
                            Text(state.fullName, style = AgisTheme.type.bodyStrong)
                            Text(state.email, style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
                        }
                    }
                    ListDivider()
                    ListRow("Credenciais do SIGA", AgisIcons.Key, onSigaCredential, chevron = true)
                    ListDivider()
                    ListRow("Sincronizar todos os períodos", AgisIcons.Sync, onSyncAll)
                }
                SectionLabel("Preferências", Modifier.padding(top = AgisSpace.lg).semantics { heading() })
                ListGroup { ListRow("Aparência", AgisIcons.Eye, onAppearance, value = theme.label, chevron = true) }
                SectionLabel("Zona de perigo", Modifier.padding(top = AgisSpace.lg).semantics { heading() })
                ListGroup {
                    ListRow("Sair", AgisIcons.Logout, onSignOut, danger = true)
                    ListDivider()
                    ListRow("Excluir conta", AgisIcons.Trash, onDelete, danger = true)
                }
            }
        }
    }
}

@Composable
private fun DeleteAccountDialog(state: ProfileState, onDelete: (String) -> Unit, onDismiss: () -> Unit) {
    var password by rememberSaveable { mutableStateOf("") }
    AgisDialog(
        "Excluir sua conta?",
        "Isso remove suas notas, notificações e credencial do SIGA e encerra a sessão em todos os aparelhos. Não dá para desfazer.",
        "Excluir conta",
        onConfirm = { onDelete(password) },
        onDismiss = onDismiss,
        destructive = true,
        confirming = state.deleting,
    ) {
        AgisTextField(
            password,
            { password = it },
            "Sua senha",
            error = state.deleteFeedback.errors[Field.Password] ?: state.deleteFeedback.message,
            helper = "Digite sua senha para confirmar",
            isPassword = true,
        )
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
