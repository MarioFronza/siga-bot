package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

enum class ButtonStyle { Primary, Secondary, Ghost, Danger, Text }

private const val DISABLED_ALPHA = 0.4f
private const val LOADING = "Carregando"

@Composable
fun AgisButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Primary,
    loading: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val colors = AgisTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(AgisRadius.sm)
    val (background, content) = when (style) {
        ButtonStyle.Primary -> (if (pressed) colors.accentPressed else colors.accent) to colors.textOnAccent
        ButtonStyle.Secondary -> colors.bgElevated to colors.textPrimary
        ButtonStyle.Ghost -> Color.Transparent to colors.textSecondary
        ButtonStyle.Danger -> colors.danger to colors.textOnStatus
        ButtonStyle.Text -> Color.Transparent to colors.textLink
    }
    val width = if (style == ButtonStyle.Text) Modifier else Modifier.fillMaxWidth()
    Row(
        modifier = modifier
            .then(width)
            .defaultMinSize(minWidth = TouchTarget, minHeight = TouchTarget)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .background(background, shape)
            .then(if (style == ButtonStyle.Ghost) Modifier.border(BorderStroke(1.dp, colors.borderControl), shape) else Modifier)
            .clickable(interaction, ripple(), enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics { if (loading) stateDescription = LOADING }
            .padding(horizontal = if (style == ButtonStyle.Text) AgisSpace.md else AgisSpace.xl, vertical = AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> AgisSpinner(null, size = 20.dp, tint = content)
            icon != null -> Icon(icon, null, Modifier.size(20.dp), tint = content)
        }
        Text(text, style = AgisTheme.type.label, color = content)
    }
}

@Composable
fun AgisIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = AgisTheme.colors
    Box(
        modifier = modifier
            .size(TouchTarget)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .background(colors.bgElevated, RoundedCornerShape(AgisRadius.md))
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                if (loading) stateDescription = LOADING
            },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) AgisSpinner(null, tint = colors.textLink) else Icon(icon, null, tint = colors.textLink)
    }
}

@Composable
fun AgisTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    helper: String? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
) {
    val colors = AgisTheme.colors
    val type = AgisTheme.type
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var revealed by rememberSaveable { mutableStateOf(false) }
    val border = when {
        error != null -> BorderStroke(2.dp, colors.danger)
        focused -> BorderStroke(2.dp, colors.borderFocus)
        else -> BorderStroke(1.dp, colors.borderControl)
    }
    val shape = RoundedCornerShape(AgisRadius.sm)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AgisSpace.xs)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = type.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
            interactionSource = interaction,
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = label
                error?.let { error(it) }
            },
            decorationBox = { field ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 50.dp)
                        .background(colors.bgSurface, shape)
                        .border(border, shape)
                        .padding(start = AgisSpace.lg, end = if (isPassword) AgisSpace.xs else AgisSpace.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.weight(1f).padding(vertical = AgisSpace.md)) {
                        if (value.isEmpty()) Text(label, style = type.body, color = colors.textSecondary)
                        field()
                    }
                    if (isPassword) {
                        Box(
                            Modifier.size(TouchTarget)
                                .clickable(role = Role.Switch) { revealed = !revealed }
                                .semantics { contentDescription = if (revealed) "Ocultar senha" else "Mostrar senha" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(AgisIcons.Eye, null, tint = if (revealed) colors.textLink else colors.textSecondary)
                        }
                    }
                }
            },
        )
        (error ?: helper)?.let { text ->
            Text(
                text,
                style = type.caption,
                color = if (error != null) colors.danger else colors.textSecondary,
                modifier = Modifier.semantics { if (error != null) liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
