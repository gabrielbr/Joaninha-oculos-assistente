package com.fersaiyan.cyanbridge.shared.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fersaiyan.cyanbridge.shared.accessibility.VisionAssistancePreferences

/**
 * "Letras grandes e telas simples": the vision-assistance choice, as state the screens can
 * observe. When on, the theme scales type by [FONT_SCALE], the Plugins tab is hidden, the glasses
 * screen drops its advanced controls and Settings keeps only the everyday sections.
 */
object LargeTextMode {
    const val FONT_SCALE = 1.3f

    private var loaded = false
    private var state by mutableStateOf(false)

    /** Whether the mode is on; read once from the device store, then kept in step by [set]. */
    val enabled: Boolean
        get() {
            if (!loaded) {
                loaded = true
                state = runCatching { VisionAssistancePreferences.isEnabled(VisionAssistancePreferences.store()) }
                    .getOrDefault(false)
            }
            return state
        }

    /** Updates every screen at once after the choice was saved elsewhere. */
    fun update(enabled: Boolean) {
        loaded = true
        state = enabled
    }

    /** Saves the choice and updates every screen at once. */
    fun set(enabled: Boolean) {
        VisionAssistancePreferences.setEnabled(VisionAssistancePreferences.store(), enabled)
        loaded = true
        state = enabled
    }
}
