package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.mariofronza.sigabot.app.resources.Res
import br.com.mariofronza.sigabot.app.resources.roboto_bold
import br.com.mariofronza.sigabot.app.resources.roboto_medium
import br.com.mariofronza.sigabot.app.resources.roboto_regular
import org.jetbrains.compose.resources.Font

@Immutable
data class AgisColors(
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSurfaceAlt: Color,
    val bgElevated: Color,
    val bgDeep: Color,
    val bgInverse: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnAccent: Color,
    val textOnStatus: Color,
    val textInverse: Color,
    val textLink: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentContainer: Color,
    val accentOnInverse: Color,
    val border: Color,
    val borderControl: Color,
    val borderFocus: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val scrim: Color,
)

val DarkColors = AgisColors(
    bgCanvas = Color(0xFF010A43),
    bgSurface = Color(0xFF10194E),
    bgSurfaceAlt = Color(0xFF192259),
    bgElevated = Color(0xFF212A6B),
    bgDeep = Color(0xFF00001E),
    bgInverse = Color(0xFFE4E7F7),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF858EC5),
    textOnAccent = Color(0xFFFFFFFF),
    textOnStatus = Color(0xFF010A43),
    textInverse = Color(0xFF010A43),
    textLink = Color(0xFF7B8FFF),
    accent = Color(0xFFE31556),
    accentPressed = Color(0xFFC5003A),
    accentContainer = Color(0xFF361C51),
    accentOnInverse = Color(0xFFC5003A),
    border = Color(0xFF2F3A85),
    borderControl = Color(0xFF5866B8),
    borderFocus = Color(0xFF7B8FFF),
    success = Color(0xFF1DC7AC),
    successContainer = Color(0xFF12355D),
    warning = Color(0xFFFAAD39),
    warningContainer = Color(0xFF35314B),
    danger = Color(0xFFFE4A54),
    dangerContainer = Color(0xFF2E1C46),
    info = Color(0xFF7B8FFF),
    infoContainer = Color(0xFF1C286A),
    scrim = Color(0xCC00001E),
)

val LightColors = AgisColors(
    bgCanvas = Color(0xFFF4F5FB),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceAlt = Color(0xFFECEEF8),
    bgElevated = Color(0xFFE2E6F6),
    bgDeep = Color(0xFFFFFFFF),
    bgInverse = Color(0xFF010A43),
    textPrimary = Color(0xFF010A43),
    textSecondary = Color(0xFF4B5385),
    textOnAccent = Color(0xFFFFFFFF),
    textOnStatus = Color(0xFFFFFFFF),
    textInverse = Color(0xFFFFFFFF),
    textLink = Color(0xFF3347C8),
    accent = Color(0xFFE31556),
    accentPressed = Color(0xFFB80F45),
    accentContainer = Color(0xFFFFE1EA),
    accentOnInverse = Color(0xFFFF7A9C),
    border = Color(0xFFDDE0F0),
    borderControl = Color(0xFF7F86B8),
    borderFocus = Color(0xFF3347C8),
    success = Color(0xFF08705F),
    successContainer = Color(0xFFD9F5EF),
    warning = Color(0xFF8F5300),
    warningContainer = Color(0xFFFFEDD3),
    danger = Color(0xFFC8102E),
    dangerContainer = Color(0xFFFFE3E6),
    info = Color(0xFF3347C8),
    infoContainer = Color(0xFFE2E7FF),
    scrim = Color(0x66010A43),
)

@Immutable
data class AgisTypography(
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
)

object AgisSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object AgisRadius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 24.dp
}

val TouchTarget = 48.dp

private val LocalAgisColors = staticCompositionLocalOf { DarkColors }
private val LocalAgisTypography = staticCompositionLocalOf<AgisTypography> { error("AgisTheme is missing") }

object AgisTheme {
    val colors: AgisColors
        @Composable @ReadOnlyComposable get() = LocalAgisColors.current

    val type: AgisTypography
        @Composable @ReadOnlyComposable get() = LocalAgisTypography.current
}

@Composable
fun AgisTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    val type = agisTypography()
    CompositionLocalProvider(LocalAgisColors provides colors, LocalAgisTypography provides type) {
        MaterialTheme(colorScheme = colorScheme(colors, dark), typography = materialTypography(type)) {
            CompositionLocalProvider(LocalContentColor provides colors.textPrimary) { ProvideWindowWidth(content) }
        }
    }
}

@Composable
private fun agisTypography(): AgisTypography {
    val roboto = FontFamily(
        Font(Res.font.roboto_regular, FontWeight.Normal),
        Font(Res.font.roboto_medium, FontWeight.Medium),
        Font(Res.font.roboto_bold, FontWeight.Bold),
    )
    fun style(weight: FontWeight, size: Int, lineHeight: Int) =
        TextStyle(fontFamily = roboto, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp)
    return AgisTypography(
        display = style(FontWeight.Bold, 40, 48),
        title = style(FontWeight.Medium, 22, 28),
        heading = style(FontWeight.Medium, 18, 24),
        body = style(FontWeight.Normal, 16, 24),
        bodyStrong = style(FontWeight.Medium, 16, 24),
        label = style(FontWeight.Medium, 14, 20),
        caption = style(FontWeight.Normal, 12, 16),
    )
}

private fun materialTypography(type: AgisTypography) = Typography(
    displayLarge = type.display,
    displayMedium = type.display,
    displaySmall = type.display,
    headlineLarge = type.title,
    headlineMedium = type.title,
    headlineSmall = type.title,
    titleLarge = type.title,
    titleMedium = type.heading,
    titleSmall = type.label,
    bodyLarge = type.body,
    bodyMedium = type.body,
    bodySmall = type.caption,
    labelLarge = type.label,
    labelMedium = type.caption.copy(fontWeight = FontWeight.Medium),
    labelSmall = type.caption,
)

private fun colorScheme(colors: AgisColors, dark: Boolean) = with(colors) {
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent,
        onPrimary = textOnAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = textPrimary,
        inversePrimary = accentOnInverse,
        secondary = info,
        onSecondary = textOnStatus,
        secondaryContainer = accentContainer,
        onSecondaryContainer = textPrimary,
        tertiary = info,
        onTertiary = textOnStatus,
        tertiaryContainer = infoContainer,
        onTertiaryContainer = info,
        background = bgCanvas,
        onBackground = textPrimary,
        surface = bgCanvas,
        onSurface = textPrimary,
        surfaceVariant = bgSurfaceAlt,
        onSurfaceVariant = textSecondary,
        surfaceTint = bgCanvas,
        inverseSurface = bgInverse,
        inverseOnSurface = textInverse,
        error = danger,
        onError = textOnStatus,
        errorContainer = dangerContainer,
        onErrorContainer = danger,
        outline = borderControl,
        outlineVariant = border,
        scrim = scrim,
        surfaceBright = bgSurfaceAlt,
        surfaceDim = bgDeep,
        surfaceContainerLowest = bgDeep,
        surfaceContainerLow = bgSurface,
        surfaceContainer = bgSurface,
        surfaceContainerHigh = bgSurfaceAlt,
        surfaceContainerHighest = bgElevated,
    )
}
