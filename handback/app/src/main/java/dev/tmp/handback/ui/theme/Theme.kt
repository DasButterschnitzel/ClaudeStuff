package dev.tmp.handback.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tmp.handback.data.ThemeMode

object Brand {
    val Marker = Color(0xFFF4C84C)
    val Ink = Color(0xFF172B30)
    val Panel = Color(0xFFFBF7EE)
    val PanelDeep = Color(0xFFF2EBDC)
    val Line = Color(0xFFD9D1BF)
    val Done = Color(0xFF2F6B52)
    val Missing = Color(0xFFA63A28)
    val MissingDark = Color(0xFFFF9A85)
    val DoneDark = Color(0xFF8FD3B0)
}

/** Sizes that grow in evening mode, so tap targets stay large in a dim room. */
@Immutable
data class Dimens(val touch: Dp, val bigButton: Dp, val marker: Dp, val gap: Dp, val evening: Boolean, val reduceMotion: Boolean)

val LocalDimens = staticCompositionLocalOf { Dimens(48.dp, 64.dp, 30.dp, 16.dp, evening = false, reduceMotion = false) }

@Immutable
data class StatusColors(val done: Color, val missing: Color, val marker: Color, val onMarker: Color, val panelDeep: Color, val line: Color)

val LocalStatus = staticCompositionLocalOf { StatusColors(Brand.Done, Brand.Missing, Brand.Marker, Brand.Ink, Brand.PanelDeep, Brand.Line) }

private val Light: ColorScheme = lightColorScheme(
    primary = Brand.Ink, onPrimary = Color.White,
    primaryContainer = Brand.Marker, onPrimaryContainer = Brand.Ink,
    secondary = Color(0xFF3D5A60), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EBE9), onSecondaryContainer = Brand.Ink,
    tertiary = Brand.Done, onTertiary = Color.White,
    background = Brand.Panel, onBackground = Brand.Ink,
    surface = Brand.Panel, onSurface = Brand.Ink,
    surfaceVariant = Brand.PanelDeep, onSurfaceVariant = Color(0xFF45565A),
    surfaceContainer = Brand.PanelDeep, surfaceContainerHigh = Color(0xFFEDE5D4), surfaceContainerLow = Color(0xFFF7F2E7),
    surfaceContainerHighest = Color(0xFFE7DECB), surfaceContainerLowest = Color.White,
    outline = Color(0xFF6E7C7F), outlineVariant = Brand.Line,
    error = Brand.Missing, onError = Color.White, errorContainer = Color(0xFFF9DED8), onErrorContainer = Color(0xFF5C1A0F),
)

private val Dark: ColorScheme = darkColorScheme(
    primary = Brand.Marker, onPrimary = Brand.Ink,
    primaryContainer = Color(0xFF2B4248), onPrimaryContainer = Color(0xFFF3EDE0),
    secondary = Color(0xFFB9CBC8), onSecondary = Brand.Ink,
    secondaryContainer = Color(0xFF26393E), onSecondaryContainer = Color(0xFFE3EBE9),
    tertiary = Brand.DoneDark, onTertiary = Color(0xFF0B2A1D),
    background = Color(0xFF0F1A1D), onBackground = Color(0xFFF3EDE0),
    surface = Color(0xFF0F1A1D), onSurface = Color(0xFFF3EDE0),
    surfaceVariant = Color(0xFF1B2C30), onSurfaceVariant = Color(0xFFC3CDCB),
    surfaceContainer = Color(0xFF172B30), surfaceContainerHigh = Color(0xFF1E3439), surfaceContainerLow = Color(0xFF132226),
    surfaceContainerHighest = Color(0xFF253D43), surfaceContainerLowest = Color(0xFF0A1214),
    outline = Color(0xFF8C9A9C), outlineVariant = Color(0xFF34494E),
    error = Brand.MissingDark, onError = Color(0xFF3A0A02), errorContainer = Color(0xFF5C1A0F), onErrorContainer = Color(0xFFFFDAD3),
)

/** Evening mode: near-black, pure white text, yellow accents only. Contrast stays well above 7:1. */
private val Evening: ColorScheme = Dark.copy(
    background = Color(0xFF050A0B), surface = Color(0xFF050A0B), onBackground = Color.White, onSurface = Color.White,
    surfaceVariant = Color(0xFF101C1F), onSurfaceVariant = Color(0xFFE6ECEB), surfaceContainer = Color(0xFF0C1618),
    surfaceContainerHigh = Color(0xFF132226), surfaceContainerLow = Color(0xFF081012), outlineVariant = Color(0xFF3F5559),
)

private fun typography(scale: Float): Typography {
    val base = Typography()
    fun TextStyle.s() = copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
    return Typography(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold).s(),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold).s(),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold).s(),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold).s(),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold).s(),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold).s(),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold).s(),
        titleSmall = base.titleSmall.s(),
        bodyLarge = base.bodyLarge.s(), bodyMedium = base.bodyMedium.s(), bodySmall = base.bodySmall.s(),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp * scale),
        labelMedium = base.labelMedium.s(), labelSmall = base.labelSmall.s(),
    )
}

@Composable
fun HandbackTheme(mode: ThemeMode, evening: Boolean, reduceMotion: Boolean, content: @Composable () -> Unit) {
    val dark = evening || when (mode) { ThemeMode.SYSTEM -> isSystemInDarkTheme(); ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    val scheme = when { evening -> Evening; dark -> Dark; else -> Light }
    val dimens = if (evening) Dimens(56.dp, 76.dp, 36.dp, 20.dp, true, reduceMotion) else Dimens(48.dp, 64.dp, 30.dp, 16.dp, false, reduceMotion)
    val status = if (dark) StatusColors(Brand.DoneDark, Brand.MissingDark, Brand.Marker, Brand.Ink, scheme.surfaceVariant, scheme.outlineVariant)
    else StatusColors(Brand.Done, Brand.Missing, Brand.Marker, Brand.Ink, Brand.PanelDeep, Brand.Line)
    CompositionLocalProvider(LocalDimens provides dimens, LocalStatus provides status) {
        MaterialTheme(colorScheme = scheme, typography = typography(if (evening) 1.12f else 1f), content = content)
    }
}
