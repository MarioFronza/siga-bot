package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun AgisDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
    confirming: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = AgisTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.widthIn(max = 400.dp).fillMaxWidth().background(colors.bgSurface, RoundedCornerShape(AgisRadius.lg)).padding(AgisSpace.xl),
            verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
        ) {
            if (destructive) {
                Box(Modifier.size(48.dp).background(colors.dangerContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(AgisIcons.Trash, null, tint = colors.danger)
                }
            }
            Text(title, style = AgisTheme.type.heading, modifier = Modifier.semantics { heading() })
            Text(body, style = AgisTheme.type.label.copy(fontWeight = FontWeight.Normal), color = colors.textSecondary)
            content?.invoke(this)
            Column(Modifier.padding(top = AgisSpace.sm), verticalArrangement = Arrangement.spacedBy(AgisSpace.sm)) {
                AgisButton(confirmLabel, onConfirm, style = if (destructive) ButtonStyle.Danger else ButtonStyle.Primary, loading = confirming)
                AgisButton("Cancelar", onDismiss, style = ButtonStyle.Ghost, enabled = !confirming)
            }
        }
    }
}
