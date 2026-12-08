package com.fersaiyan.cyanbridge.simple

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.fersaiyan.cyanbridge.simple.JoaninhaActivity.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Brand rules from brand/02 Design System that code can check. */
class JoaninhaBrandTest {
    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun textAndAccentMeetContrastInLightAndDark() {
        for (scheme in listOf(JoaninhaPalette.light, JoaninhaPalette.dark)) {
            assertTrue(contrast(scheme.onBackground, scheme.background) >= 7.0)
            assertTrue(contrast(scheme.onSurface, scheme.surfaceContainerHigh) >= 7.0)
            assertTrue(contrast(scheme.onSurfaceVariant, scheme.background) >= 4.5)
            assertTrue(contrast(scheme.onPrimary, scheme.primary) >= 4.5)
            assertTrue("accent dots ≥ 3:1", contrast(scheme.primary, scheme.surfaceContainerHigh) >= 3.0)
            assertTrue("button outlines ≥ 3:1", contrast(scheme.outline, scheme.background) >= 3.0)
        }
        for (extras in listOf(JoaninhaPalette.lightExtras, JoaninhaPalette.darkExtras)) {
            assertTrue(contrast(extras.onAttention, extras.attention) >= 7.0)
        }
    }

    @Test
    fun dotsShowFourDotsAndStillFramesWithReducedMotion() {
        for (phase in Phase.values()) {
            assertEquals(4, dotFrame(phase, 0.3f, reducedMotion = false).size)
            assertEquals(dotFrame(phase, 0f, true), dotFrame(phase, 0.7f, true))
        }
        assertEquals(listOf(1f, 1f, null, null), dotFrame(Phase.THINKING, 0f, reducedMotion = true))
        assertEquals(listOf(1f, 1f, 1f, null), dotFrame(Phase.THINKING, 0.6f, reducedMotion = false))
        assertEquals(List(4) { null }, dotFrame(Phase.DONE, 0f, reducedMotion = false))
    }

    @Test
    fun everyStateEndsOnItsOwn() {
        for (phase in Phase.values()) {
            if (phase != Phase.IDLE) assertTrue(JoaninhaActivity.stalenessLimitMs(phase) in 1L..120_000L)
        }
    }
}
