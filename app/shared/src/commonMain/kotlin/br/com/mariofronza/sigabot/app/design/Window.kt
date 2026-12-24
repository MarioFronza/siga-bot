package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material 3 window size classes by width. */
enum class WindowWidth {
    Compact, Medium, Expanded, Large;

    companion object {
        fun of(width: Dp) = when {
            width < 600.dp -> Compact
            width < 840.dp -> Medium
            width < 1200.dp -> Expanded
            else -> Large
        }
    }
}

val LocalWindowWidth = staticCompositionLocalOf { WindowWidth.Compact }

@Composable
internal fun ProvideWindowWidth(content: @Composable () -> Unit) {
    BoxWithConstraints {
        CompositionLocalProvider(LocalWindowWidth provides WindowWidth.of(maxWidth), content = content)
    }
}

/** Pointer cursor over clickable things, as web and desktop users expect. */
fun Modifier.handCursor() = pointerHoverIcon(PointerIcon.Hand)
