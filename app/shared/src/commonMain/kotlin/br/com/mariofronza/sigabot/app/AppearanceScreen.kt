package br.com.mariofronza.sigabot.app

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import br.com.mariofronza.sigabot.app.design.AgisTheme
import br.com.mariofronza.sigabot.app.design.ListDivider
import br.com.mariofronza.sigabot.app.design.ListGroup
import br.com.mariofronza.sigabot.app.design.RadioRow
import br.com.mariofronza.sigabot.app.design.SectionLabel

@Composable
fun AppearanceScreen(appearance: Appearance, onBack: () -> Unit) {
    FormScreen("Aparência", message = null, onMessageShown = {}, onBack = onBack) {
        SectionLabel("Tema")
        ListGroup(selectable = true) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                if (index > 0) ListDivider()
                RadioRow(
                    mode.label,
                    selected = appearance.mode == mode,
                    onClick = { appearance.choose(mode) },
                    description = "Segue a configuração do aparelho".takeIf { mode == ThemeMode.System },
                )
            }
        }
        Text("Aplica na hora. Fica salvo só neste aparelho.", style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary)
    }
}
