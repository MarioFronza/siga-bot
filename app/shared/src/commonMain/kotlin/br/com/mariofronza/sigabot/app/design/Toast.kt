package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

enum class Tone { Error, Success, Info }

class Toast(val message: String, val tone: Tone, val action: ToastAction?)

class ToastAction(val label: String, val onClick: () -> Unit)

@Stable
class ToastState(private val scope: CoroutineScope) {
    var current: Toast? by mutableStateOf(null)
        private set

    private var timer: Job? = null

    fun show(message: String, tone: Tone, action: ToastAction? = null): Toast =
        Toast(message, tone, action).also {
            current = it
            release(it)
        }

    fun dismiss(toast: Toast) {
        if (current !== toast) return
        timer?.cancel()
        current = null
    }

    fun hold(toast: Toast) {
        if (current === toast) timer?.cancel()
    }

    fun release(toast: Toast) {
        if (current !== toast || toast.action != null) return
        timer?.cancel()
        timer = scope.launch {
            delay(VISIBLE)
            dismiss(toast)
        }
    }

    companion object {
        val VISIBLE = 4.seconds
    }
}

val LocalToast = staticCompositionLocalOf<ToastState> { error("No ToastState provided") }

@Composable
fun Notice(message: String?, tone: Tone, onShown: () -> Unit, action: ToastAction? = null) {
    val toasts = LocalToast.current
    LaunchedEffect(message) {
        message ?: return@LaunchedEffect
        toasts.show(message, tone, action)
        onShown()
    }
}

@Composable
fun ErrorToast(message: String?, onShown: () -> Unit, retry: (() -> Unit)? = null) =
    Notice(message, Tone.Error, onShown, retry?.let { ToastAction("Tentar de novo", it) })

@Composable
fun ToastHost(modifier: Modifier = Modifier, state: ToastState = LocalToast.current) {
    val toast = state.current ?: return
    val hover = remember(toast) { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    LaunchedEffect(toast) {
        snapshotFlow { hovered }.drop(1).collect { if (it) state.hold(toast) else state.release(toast) }
    }
    val colors = AgisTheme.colors
    val glyph = when (toast.tone) {
        Tone.Error -> colors.danger
        Tone.Success -> colors.success
        Tone.Info -> colors.info
    }
    val shape = RoundedCornerShape(AgisRadius.md)
    Box(
        modifier
            .padding(AgisSpace.lg)
            .widthIn(max = 400.dp)
            .hoverable(hover)
            .shadow(8.dp, shape, ambientColor = colors.scrim, spotColor = colors.scrim)
            .clip(shape)
            .background(colors.bgInverse)
            .semantics { liveRegion = if (toast.tone == Tone.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite },
    ) {
        Row(
            Modifier.padding(start = AgisSpace.md, end = if (toast.action != null) AgisSpace.xs else AgisSpace.lg, top = AgisSpace.sm, bottom = AgisSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(24.dp).background(glyph, CircleShape), contentAlignment = Alignment.Center) {
                Icon(if (toast.tone == Tone.Success) AgisIcons.Check else AgisIcons.Alert, null, Modifier.size(14.dp), tint = colors.textOnStatus)
            }
            Text(toast.message, style = AgisTheme.type.label.copy(fontSize = 13.sp), color = colors.textInverse, modifier = Modifier.weight(1f, fill = false))
            toast.action?.let { action ->
                Text(
                    action.label,
                    style = AgisTheme.type.label.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = colors.accentOnInverse,
                    modifier = Modifier
                        .handCursor().clickable(role = Role.Button) {
                            state.dismiss(toast)
                            action.onClick()
                        }
                        .padding(horizontal = AgisSpace.sm, vertical = AgisSpace.sm),
                )
                Box(
                    Modifier.size(TouchTarget).handCursor().clickable(role = Role.Button, onClickLabel = "Fechar aviso") { state.dismiss(toast) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(AgisIcons.Close, "Fechar aviso", Modifier.size(16.dp), tint = colors.textInverse)
                }
            }
        }
    }
}
