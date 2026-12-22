package br.com.mariofronza.sigabot.app.design

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

enum class Tone { Error, Success, Info }

class Toast(val message: String, val tone: Tone, val action: ToastAction?, val progress: Boolean)

class ToastAction(val label: String, val onClick: () -> Unit)

@Stable
class ToastState {
    var current: Toast? by mutableStateOf(null)
        private set

    fun show(message: String, tone: Tone, action: ToastAction? = null, progress: Boolean = false): Toast =
        Toast(message, tone, action, progress).also { current = it }

    fun dismiss(toast: Toast) {
        if (current === toast) current = null
    }
}

val LocalToast = staticCompositionLocalOf<ToastState> { error("No ToastState provided") }

@Composable
fun ErrorToast(message: String?, retry: (() -> Unit)? = null) {
    val toasts = LocalToast.current
    LaunchedEffect(message) { message?.let { toasts.show(it, Tone.Error, retry?.let { ToastAction("Tentar de novo", it) }) } }
}

@Composable
fun ToastHost(modifier: Modifier = Modifier, state: ToastState = LocalToast.current) {
    val toast = state.current ?: return
    LaunchedEffect(toast) {
        if (toast.progress) return@LaunchedEffect
        delay(if (toast.action != null) 8.seconds else 4.seconds)
        state.dismiss(toast)
    }
    val colors = AgisTheme.colors
    val glyph = when (toast.tone) {
        Tone.Error -> colors.danger
        Tone.Success -> colors.success
        Tone.Info -> colors.info
    }
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .padding(AgisSpace.lg)
            .widthIn(max = 360.dp)
            .shadow(8.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.bgInverse)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.padding(start = AgisSpace.xs, end = 14.dp, top = AgisSpace.xs, bottom = AgisSpace.xs),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp).background(glyph, CircleShape), contentAlignment = Alignment.Center) {
                when {
                    toast.progress -> AgisSpinner(null, size = 14.dp, tint = colors.textOnStatus)
                    toast.tone == Tone.Success -> Icon(AgisIcons.Check, null, Modifier.size(14.dp), tint = colors.textOnStatus)
                    else -> Icon(AgisIcons.Alert, null, Modifier.size(14.dp), tint = colors.textOnStatus)
                }
            }
            Text(toast.message, style = AgisTheme.type.label.copy(fontSize = 13.sp), color = colors.textInverse, modifier = Modifier.weight(1f, fill = false))
            toast.action?.let { action ->
                Box(Modifier.width(1.dp).height(20.dp).background(colors.borderControl))
                Text(
                    action.label,
                    style = AgisTheme.type.label.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = colors.accentOnInverse,
                    modifier = Modifier
                        .handCursor().clickable(role = Role.Button) {
                            state.dismiss(toast)
                            action.onClick()
                        }
                        .padding(vertical = AgisSpace.sm),
                )
            }
        }
        if (toast.progress) ProgressLine(Modifier.matchParentSize(), colors.info)
    }
}

@Composable
private fun ProgressLine(modifier: Modifier, color: Color) {
    val fraction by rememberInfiniteTransition().animateFloat(0.15f, 0.85f, infiniteRepeatable(tween(900), RepeatMode.Reverse))
    Box(modifier, contentAlignment = Alignment.BottomStart) {
        Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(color, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)))
    }
}
