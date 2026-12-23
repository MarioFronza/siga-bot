package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em

@Composable
fun Brand(modifier: Modifier = Modifier) {
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = "agis"; heading() }) {
        Text("agis", style = AgisTheme.type.display)
        Text(".", style = AgisTheme.type.display, color = AgisTheme.colors.accent)
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    Text(text.uppercase(), style = AgisTheme.type.caption.copy(letterSpacing = 0.06.em), color = AgisTheme.colors.textSecondary, modifier = modifier, textAlign = textAlign)
}

@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = AgisTheme.type.caption, color = AgisTheme.colors.textLink, modifier = modifier)
}
