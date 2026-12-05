package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SignInScreen(viewModel: SignInViewModel, onSignedIn: () -> Unit, onSignUp: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    Form("Entrar", state.feedback.message) {
        FormField("E-mail", state.email, viewModel::onEmail, state.feedback.errors[Field.Email], KeyboardType.Email)
        FormField("Senha", state.password, viewModel::onPassword, state.feedback.errors[Field.Password], KeyboardType.Password)
        SubmitButton("Entrar", state.submitting) { viewModel.submit() }
        TextButton(onClick = onSignUp) { Text("Criar conta") }
    }
}

@Composable
fun SignUpScreen(viewModel: SignUpViewModel, onSignedIn: () -> Unit, onSignIn: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    Form("Criar conta", state.feedback.message) {
        FormField("E-mail", state.email, viewModel::onEmail, state.feedback.errors[Field.Email], KeyboardType.Email)
        FormField("Senha", state.password, viewModel::onPassword, state.feedback.errors[Field.Password], KeyboardType.Password)
        FormField("CPF Siga", state.cpf, viewModel::onCpf, state.feedback.errors[Field.Cpf], KeyboardType.Number)
        FormField(
            "Senha Siga",
            state.sigaPassword,
            viewModel::onSigaPassword,
            state.feedback.errors[Field.SigaPassword],
            KeyboardType.Password,
        )
        SubmitButton("Criar conta", state.submitting) { viewModel.submit() }
        TextButton(onClick = onSignIn) { Text("Já tenho conta") }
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
        FormField("CPF Siga", state.cpf, viewModel::onCpf, state.feedback.errors[Field.Cpf], KeyboardType.Number)
        FormField("Senha Siga", state.password, viewModel::onPassword, state.feedback.errors[Field.SigaPassword], KeyboardType.Password)
        SubmitButton("Salvar", state.submitting) { viewModel.submit() }
        TextButton(onClick = onBack) { Text("Voltar") }
    }
}

@Composable
private fun Form(title: String, message: String?, content: @Composable ColumnScope.() -> Unit) {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            content()
        }
    }
}

@Composable
private fun FormField(label: String, value: String, onChange: (String) -> Unit, error: String?, type: KeyboardType) {
    if (type == KeyboardType.Password) return SecretField(label, value, onChange, error)
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    )
}

@Composable
private fun SecretField(label: String, value: String, onChange: (String) -> Unit, error: String?) {
    val field = rememberTextFieldState(value)
    LaunchedEffect(field) { snapshotFlow { field.text.toString() }.collect(onChange) }
    OutlinedSecureTextField(
        state = field,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    )
}

@Composable
private fun SubmitButton(label: String, submitting: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !submitting, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        if (submitting) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) else Text(label)
    }
}
