package br.com.mariofronza.sigabot.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import br.com.mariofronza.sigabot.app.design.AgisRadius
import br.com.mariofronza.sigabot.app.design.BackButton
import br.com.mariofronza.sigabot.app.design.LocalWindowWidth
import br.com.mariofronza.sigabot.app.design.WindowWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.mariofronza.sigabot.app.design.AgisButton
import br.com.mariofronza.sigabot.app.design.AgisSpace
import br.com.mariofronza.sigabot.app.design.AgisTextField
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.AgisTopBar
import br.com.mariofronza.sigabot.app.design.Brand
import br.com.mariofronza.sigabot.app.design.ButtonStyle
import br.com.mariofronza.sigabot.app.design.ErrorToast
import br.com.mariofronza.sigabot.app.design.Hint
import br.com.mariofronza.sigabot.app.design.LocalToast
import br.com.mariofronza.sigabot.app.design.SectionLabel
import br.com.mariofronza.sigabot.app.design.ToastAction
import br.com.mariofronza.sigabot.app.design.Tone

private const val SESSION_EXPIRED = "Sessão expirada. Entre novamente"
private val FORM_WIDTH = 480.dp

@Composable
fun SignInScreen(viewModel: SignInViewModel, onSignedIn: () -> Unit, onSignUp: () -> Unit, onForgotPassword: (String) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    ErrorToast(state.feedback.message, viewModel::messageShown)
    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(AgisSpace.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Brand(Modifier.padding(bottom = AgisSpace.xl))
            FormPane {
                AgisTextField(state.email, viewModel::onEmail, "E-mail", error = state.feedback.errors[Field.Email], keyboardType = KeyboardType.Email)
                AgisTextField(state.password, viewModel::onPassword, "Senha", error = state.feedback.errors[Field.Password], isPassword = true, onSubmit = { if (!state.submitting && state.retryIn == null) viewModel.submit() })
                AgisButton("Esqueceu a senha?", { onForgotPassword(state.email.trim()) }, Modifier.align(Alignment.End), style = ButtonStyle.Text)
                AgisButton(
                    state.retryIn?.let { "Entrar · ${it}s" } ?: "Entrar",
                    { viewModel.submit() },
                    loading = state.submitting,
                    enabled = state.retryIn == null,
                )
                AgisButton("Criar conta", onSignUp, style = ButtonStyle.Ghost)
            }
        }
    }
}

@Composable
fun SignUpScreen(viewModel: SignUpViewModel, onSignedIn: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.signedIn) { if (state.signedIn) onSignedIn() }
    FormScreen("Criar conta", state.feedback.message, viewModel::messageShown, onBack) {
        SectionLabel("Sua conta")
        AgisTextField(state.email, viewModel::onEmail, "E-mail", error = state.feedback.errors[Field.Email], keyboardType = KeyboardType.Email)
        AgisTextField(state.password, viewModel::onPassword, "Senha", error = state.feedback.errors[Field.Password], isPassword = true)
        SectionLabel("Credenciais do SIGA", Modifier.padding(top = AgisSpace.sm))
        Hint("Usadas só para buscar suas notas. Ficam guardadas com criptografia no servidor.")
        AgisTextField(state.cpf, viewModel::onCpf, "CPF", error = state.feedback.errors[Field.Cpf], keyboardType = KeyboardType.Number)
        AgisTextField(state.sigaPassword, viewModel::onSigaPassword, "Senha do SIGA", error = state.feedback.errors[Field.SigaPassword], isPassword = true, onSubmit = { if (!state.submitting) viewModel.submit() })
        AgisButton("Criar conta", { viewModel.submit() }, Modifier.padding(top = AgisSpace.sm), loading = state.submitting)
    }
}

@Composable
fun ForgotPasswordScreen(viewModel: ForgotPasswordViewModel, onBack: () -> Unit, onSignIn: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FormScreen("Redefinir senha", state.feedback.message, viewModel::messageShown, onBack) {
        val sentTo = state.sentTo
        if (sentTo == null) {
            Paragraph("Informe o e-mail da sua conta. Enviaremos um link para escolher uma nova senha.")
            AgisTextField(state.email, viewModel::onEmail, "E-mail", error = state.feedback.errors[Field.Email], keyboardType = KeyboardType.Email, onSubmit = { if (!state.submitting) viewModel.submit() })
            AgisButton("Enviar link", { viewModel.submit() }, Modifier.padding(top = AgisSpace.sm), loading = state.submitting)
        } else {
            Text("Confira seu e-mail", style = AgisTheme.type.title)
            Paragraph("Se existir uma conta para $sentTo, enviamos um link para redefinir a senha. Ele expira em 30 minutos.")
            AgisButton("Voltar para o login", onSignIn, Modifier.padding(top = AgisSpace.sm))
            AgisButton(
                state.resendIn?.let { "Reenviar em ${it}s" } ?: "Reenviar link",
                { viewModel.submit() },
                style = ButtonStyle.Ghost,
                loading = state.submitting,
                enabled = state.resendIn == null,
            )
        }
    }
}

@Composable
fun NewPasswordScreen(viewModel: NewPasswordViewModel, onSignIn: () -> Unit, onNewLink: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toasts = LocalToast.current
    LaunchedEffect(state.saved) {
        if (!state.saved) return@LaunchedEffect
        toasts.show("Senha alterada. Entre com a nova senha", Tone.Success)
        onSignIn()
    }
    LaunchedEffect(state.expired) {
        if (state.expired) toasts.show("Este link expirou", Tone.Error, ToastAction("Novo link", onNewLink))
    }
    FormScreen("Nova senha", state.feedback.message, viewModel::messageShown, onSignIn) {
        Paragraph("Escolha uma nova senha para sua conta.")
        AgisTextField(state.password, viewModel::onPassword, "Nova senha", error = state.feedback.errors[Field.Password], isPassword = true, onSubmit = { if (!state.submitting) viewModel.submit() })
        if (Field.Password !in state.feedback.errors) Hint("Pelo menos 8 caracteres")
        AgisButton("Salvar senha", { viewModel.submit() }, Modifier.padding(top = AgisSpace.sm), loading = state.submitting)
    }
}

@Composable
private fun Paragraph(text: String) {
    Text(text, style = AgisTheme.type.label.copy(fontWeight = FontWeight.Normal), color = AgisTheme.colors.textSecondary)
}

@Composable
fun SigaCredentialScreen(
    viewModel: SigaCredentialViewModel,
    onSaved: () -> Unit,
    onSignedOut: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toasts = LocalToast.current
    LaunchedEffect(state.saved) {
        if (!state.saved) return@LaunchedEffect
        toasts.show("Credenciais salvas. Buscando suas notas", Tone.Success)
        onSaved()
    }
    OnSessionExpired(state.sessionExpired, onSignedOut)
    FormScreen("Credenciais do SIGA", state.feedback.message, viewModel::messageShown, onBack) {
        Paragraph("Use o mesmo CPF e senha com que você entra no SIGA. Eles ficam guardados com criptografia e servem só para buscar suas notas.")
        AgisTextField(state.cpf, viewModel::onCpf, "CPF", error = state.feedback.errors[Field.Cpf], keyboardType = KeyboardType.Number)
        AgisTextField(state.password, viewModel::onPassword, "Senha do SIGA", error = state.feedback.errors[Field.SigaPassword], isPassword = true, onSubmit = { if (!state.submitting) viewModel.submit() })
        AgisButton("Salvar e sincronizar", { viewModel.submit() }, Modifier.padding(top = AgisSpace.sm), loading = state.submitting)
    }
}

@Composable
fun OnSessionExpired(expired: Boolean, onSignedOut: () -> Unit) {
    val toasts = LocalToast.current
    LaunchedEffect(expired) {
        if (!expired) return@LaunchedEffect
        toasts.show(SESSION_EXPIRED, Tone.Info)
        onSignedOut()
    }
}

@Composable
internal fun FormScreen(title: String, message: String?, onMessageShown: () -> Unit, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ErrorToast(message, onMessageShown)
    val compact = LocalWindowWidth.current == WindowWidth.Compact
    Scaffold(topBar = { if (compact) AgisTopBar(title, onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(if (compact) AgisSpace.lg else AgisSpace.xl),
            verticalArrangement = if (compact) Arrangement.Top else Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FormPane {
                if (!compact) {
                    Row(
                        Modifier.padding(bottom = AgisSpace.sm),
                        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BackButton(onBack)
                        Text(title, style = AgisTheme.type.title, modifier = Modifier.semantics { heading() })
                    }
                }
                content()
            }
        }
    }
}

/** The form itself: full width on phones, a card centered on the canvas on larger windows, as web sign in pages do. */
@Composable
private fun FormPane(content: @Composable ColumnScope.() -> Unit) {
    val colors = AgisTheme.colors
    val card = if (LocalWindowWidth.current == WindowWidth.Compact) {
        Modifier
    } else {
        Modifier.background(colors.bgSurface, RoundedCornerShape(AgisRadius.lg))
            .border(1.dp, colors.border, RoundedCornerShape(AgisRadius.lg)).padding(AgisSpace.xl)
    }
    Column(
        Modifier.widthIn(max = FORM_WIDTH).fillMaxWidth().then(card),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.lg),
        content = content,
    )
}
