package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun AgisTopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(56.dp)
            .padding(start = if (onBack == null) AgisSpace.lg else AgisSpace.sm, end = AgisSpace.lg),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let {
            Box(
                Modifier.size(TouchTarget).clickable(role = Role.Button, onClick = it).semantics { contentDescription = "Voltar" },
                contentAlignment = Alignment.Center,
            ) { Icon(AgisIcons.Back, null) }
        }
        Text(title, style = AgisTheme.type.title, modifier = Modifier.semantics { heading() })
    }
}
