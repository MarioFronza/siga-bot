package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.app.design.AgisButton
import br.com.mariofronza.sigabot.app.design.AgisTextField
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.ToastHost
import br.com.mariofronza.sigabot.app.design.ButtonStyle

@Composable
fun SignInScreen(viewModel: SignInViewModel, onSignedIn: () -> Unit, onSignUp: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    Form("Entrar", state.feedback.message) {
        AgisTextField(state.email, viewModel::onEmail, "E-mail", error = state.feedback.errors[Field.Email], keyboardType = KeyboardType.Email)
        AgisTextField(state.password, viewModel::onPassword, "Senha", error = state.feedback.errors[Field.Password], isPassword = true)
        AgisButton("Entrar", { viewModel.submit() }, loading = state.submitting)
        AgisButton("Criar conta", onSignUp, style = ButtonStyle.Ghost)
    }
}

@Composable
fun SignUpScreen(viewModel: SignUpViewModel, onSignedIn: () -> Unit, onSignIn: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    Form("Criar conta", state.feedback.message) {
        AgisTextField(state.email, viewModel::onEmail, "E-mail", error = state.feedback.errors[Field.Email], keyboardType = KeyboardType.Email)
        AgisTextField(state.password, viewModel::onPassword, "Senha", error = state.feedback.errors[Field.Password], isPassword = true)
        AgisTextField(state.cpf, viewModel::onCpf, "CPF Siga", error = state.feedback.errors[Field.Cpf], keyboardType = KeyboardType.Number)
        AgisTextField(
            state.sigaPassword,
            viewModel::onSigaPassword,
            "Senha Siga",
            error = state.feedback.errors[Field.SigaPassword],
            isPassword = true,
        )
        AgisButton("Criar conta", { viewModel.submit() }, loading = state.submitting)
        AgisButton("Já tenho conta", onSignIn, style = ButtonStyle.Text)
    }
}

@Composable
fun SigaCredentialScreen(
    viewModel: SigaCredentialViewModel,
    onSaved: () -> Unit,
    onSignedOut: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }
    LaunchedEffect(state.signedOut) { if (state.signedOut) onSignedOut() }
    Form("Credencial Siga", state.feedback.message) {
        AgisTextField(state.cpf, viewModel::onCpf, "CPF Siga", error = state.feedback.errors[Field.Cpf], keyboardType = KeyboardType.Number)
        AgisTextField(state.password, viewModel::onPassword, "Senha Siga", error = state.feedback.errors[Field.SigaPassword], isPassword = true)
        AgisButton("Salvar", { viewModel.submit() }, loading = state.submitting)
        AgisButton("Voltar", onBack, style = ButtonStyle.Text)
    }
}

@Composable
private fun Form(title: String, message: String?, content: @Composable ColumnScope.() -> Unit) {
    ErrorToast(message)
    Scaffold(snackbarHost = { ToastHost() }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = AgisTheme.type.title)
            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}
