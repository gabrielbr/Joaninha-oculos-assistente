package com.fersaiyan.cyanbridge.shared.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Joaninha's full Material 3 color scheme. Mirrors brand/02 Design System/tokens.json; change both
 * together. Used by her simple home and setup, and by the whole app as its default accent, so the
 * family's full app looks like the same product.
 */
object JoaninhaColors {
    val light: ColorScheme = lightColorScheme(
        primary = Color(0xFFC8331E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDAD3),
        onPrimaryContainer = Color(0xFF5C1209),
        inversePrimary = Color(0xFFFF7A66),
        secondary = Color(0xFF6B5A52),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF1E4D3),
        onSecondaryContainer = Color(0xFF1E1512),
        tertiary = Color(0xFF6E5300),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD54F),
        onTertiaryContainer = Color(0xFF1E1512),
        background = Color(0xFFFFF7EC),
        onBackground = Color(0xFF1E1512),
        surface = Color(0xFFFFF7EC),
        onSurface = Color(0xFF1E1512),
        surfaceVariant = Color(0xFFF1E4D3),
        onSurfaceVariant = Color(0xFF574842),
        surfaceTint = Color(0xFFC8331E),
        inverseSurface = Color(0xFF362B27),
        inverseOnSurface = Color(0xFFFFF7EC),
        error = Color(0xFFC8331E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD3),
        onErrorContainer = Color(0xFF5C1209),
        outline = Color(0xFF574842),
        outlineVariant = Color(0xFFD9C8B6),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFFFFF7EC),
        surfaceDim = Color(0xFFE6D8C7),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFBF1E4),
        surfaceContainer = Color(0xFFF6EADB),
        surfaceContainerHigh = Color(0xFFF1E4D3),
        surfaceContainerHighest = Color(0xFFE8D7C2),
    )

    val dark: ColorScheme = darkColorScheme(
        primary = Color(0xFFFF7A66),
        onPrimary = Color(0xFF16110F),
        primaryContainer = Color(0xFF7A1F12),
        onPrimaryContainer = Color(0xFFFFDAD3),
        inversePrimary = Color(0xFFC8331E),
        secondary = Color(0xFFD2C3B8),
        onSecondary = Color(0xFF2B221E),
        secondaryContainer = Color(0xFF2B221E),
        onSecondaryContainer = Color(0xFFFFF7EC),
        tertiary = Color(0xFFFFD54F),
        onTertiary = Color(0xFF1E1512),
        tertiaryContainer = Color(0xFFFFD54F),
        onTertiaryContainer = Color(0xFF1E1512),
        background = Color(0xFF16110F),
        onBackground = Color(0xFFFFF7EC),
        surface = Color(0xFF16110F),
        onSurface = Color(0xFFFFF7EC),
        surfaceVariant = Color(0xFF2B221E),
        onSurfaceVariant = Color(0xFFD2C3B8),
        surfaceTint = Color(0xFFFF7A66),
        inverseSurface = Color(0xFFFFF7EC),
        inverseOnSurface = Color(0xFF1E1512),
        error = Color(0xFFFF7A66),
        onError = Color(0xFF16110F),
        errorContainer = Color(0xFF7A1F12),
        onErrorContainer = Color(0xFFFFDAD3),
        outline = Color(0xFFD2C3B8),
        outlineVariant = Color(0xFF4A3D37),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF3E322C),
        surfaceDim = Color(0xFF16110F),
        surfaceContainerLowest = Color(0xFF110D0B),
        surfaceContainerLow = Color(0xFF1E1714),
        surfaceContainer = Color(0xFF241C19),
        surfaceContainerHigh = Color(0xFF2B221E),
        surfaceContainerHighest = Color(0xFF382D28),
    )

    fun scheme(dark: Boolean): ColorScheme = if (dark) this.dark else light
}
