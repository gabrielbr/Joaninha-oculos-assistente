package com.fersaiyan.cyanbridge.simple

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fersaiyan.cyanbridge.shared.ui.theme.CyanBridgeExpressiveTheme

/**
 * Joaninha's colours on Material 3 Expressive. Mirrors brand/02 Design System/tokens.json:
 * change both together. Follows the phone's light or dark mode.
 */
@Immutable
internal data class JoaninhaExtras(
    /** The small "all fine" dot on the status card. */
    val ok: Color,
    /** Status card when the glasses or the internet are off. */
    val attention: Color,
    val onAttention: Color,
)

internal object JoaninhaPalette {
    val light: ColorScheme = lightColorScheme(
        primary = Color(0xFFC8331E),
        onPrimary = Color(0xFFFFFFFF),
        background = Color(0xFFFFF7EC),
        onBackground = Color(0xFF1E1512),
        surface = Color(0xFFFFF7EC),
        onSurface = Color(0xFF1E1512),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFF1E4D3),
        surfaceContainerHighest = Color(0xFFE8D7C2),
        secondaryContainer = Color(0xFFF1E4D3),
        onSecondaryContainer = Color(0xFF1E1512),
        tertiaryContainer = Color(0xFFFFD54F),
        onTertiaryContainer = Color(0xFF1E1512),
        onSurfaceVariant = Color(0xFF574842),
        outline = Color(0xFF574842),
        outlineVariant = Color(0xFFD9C8B6),
        error = Color(0xFFC8331E),
    )
    val dark: ColorScheme = darkColorScheme(
        primary = Color(0xFFFF7A66),
        onPrimary = Color(0xFF16110F),
        background = Color(0xFF16110F),
        onBackground = Color(0xFFFFF7EC),
        surface = Color(0xFF16110F),
        onSurface = Color(0xFFFFF7EC),
        surfaceContainerLowest = Color(0xFF1E1714),
        surfaceContainerHigh = Color(0xFF2B221E),
        surfaceContainerHighest = Color(0xFF382D28),
        secondaryContainer = Color(0xFF2B221E),
        onSecondaryContainer = Color(0xFFFFF7EC),
        tertiaryContainer = Color(0xFFFFD54F),
        onTertiaryContainer = Color(0xFF1E1512),
        onSurfaceVariant = Color(0xFFD2C3B8),
        outline = Color(0xFFD2C3B8),
        outlineVariant = Color(0xFF4A3D37),
        error = Color(0xFFFF7A66),
    )
    val lightExtras = JoaninhaExtras(ok = Color(0xFF1E7A3C), attention = Color(0xFFFFD54F), onAttention = Color(0xFF1E1512))
    val darkExtras = JoaninhaExtras(ok = Color(0xFF7FD99A), attention = Color(0xFFFFD54F), onAttention = Color(0xFF1E1512))
}

internal val LocalJoaninhaExtras = staticCompositionLocalOf { JoaninhaPalette.lightExtras }

@Composable
internal fun JoaninhaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalJoaninhaExtras provides if (dark) JoaninhaPalette.darkExtras else JoaninhaPalette.lightExtras) {
        CyanBridgeExpressiveTheme(colorScheme = if (dark) JoaninhaPalette.dark else JoaninhaPalette.light, content = content)
    }
}
