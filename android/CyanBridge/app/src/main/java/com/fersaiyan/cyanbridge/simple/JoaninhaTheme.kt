package com.fersaiyan.cyanbridge.simple

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fersaiyan.cyanbridge.shared.ui.theme.CyanBridgeExpressiveTheme
import com.fersaiyan.cyanbridge.shared.ui.theme.JoaninhaColors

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
    // One source for the colours: the shared scheme the whole app uses by default.
    val light: ColorScheme = JoaninhaColors.light
    val dark: ColorScheme = JoaninhaColors.dark
    val lightExtras = JoaninhaExtras(ok = Color(0xFF1E7A3C), attention = Color(0xFFFFD54F), onAttention = Color(0xFF1E1512))
    val darkExtras = JoaninhaExtras(ok = Color(0xFF7FD99A), attention = Color(0xFFD9A520), onAttention = Color(0xFF1E1512))
}

internal val LocalJoaninhaExtras = staticCompositionLocalOf { JoaninhaPalette.lightExtras }

@Composable
internal fun JoaninhaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalJoaninhaExtras provides if (dark) JoaninhaPalette.darkExtras else JoaninhaPalette.lightExtras) {
        CyanBridgeExpressiveTheme(colorScheme = if (dark) JoaninhaPalette.dark else JoaninhaPalette.light, content = content)
    }
}
