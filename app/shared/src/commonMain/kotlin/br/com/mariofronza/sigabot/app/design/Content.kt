package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val large = size > 48.dp
    Box(
        modifier.size(size).background(AgisTheme.colors.bgElevated, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        val initial = name.trim().firstOrNull()?.uppercase()
        if (initial == null) Icon(AgisIcons.User, null, Modifier.size(if (large) 40.dp else 24.dp))
        else Text(initial, style = if (large) AgisTheme.type.display else AgisTheme.type.heading)
    }
}
