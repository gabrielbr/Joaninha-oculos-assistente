@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.fersaiyan.cyanbridge.simple

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fersaiyan.cyanbridge.shared.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import com.fersaiyan.cyanbridge.simple.JoaninhaActivity.Phase

/**
 * The brand's graphic device: the ladybug's four spots show what Joaninha is doing while she waits
 * (brand/01 Brand/device). Always with the big word; spoken cues come from the question pipeline.
 * With Android animations off, every state is a still frame.
 *
 * [progress] ("Remédio 2 de 4") sits under the dots while a list is read. [onStop] adds a calm
 * "Parar" button: she can always end a conversation without waiting for it.
 */
@Composable
internal fun WaitingCard(phase: Phase, modifier: Modifier = Modifier, progress: String? = null, onStop: (() -> Unit)? = null) {
    LaunchedEffect(phase) {
        while (true) {
            delay(500)
            JoaninhaActivity.expireIfStale()
        }
    }
    val word = when (phase) {
        Phase.LISTENING -> SimpleTexts.WAIT_LISTENING
        Phase.THINKING -> SimpleTexts.WAIT_THINKING
        Phase.SPEAKING -> SimpleTexts.WAIT_SPEAKING
        Phase.DONE, Phase.IDLE -> SimpleTexts.WAIT_DONE
    }
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Text(
                text = word,
                style = MaterialTheme.typography.displayMediumEmphasized.copy(fontSize = 40.sp, lineHeight = 46.sp),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { contentDescription = word },
            )
            Dots(phase, Modifier.clearAndSetSemantics { })
            if (progress != null) {
                Text(
                    text = progress,
                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
            if (onStop != null) {
                Button(
                    onClick = onStop,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                ) {
                    Text(VoiceSteps.STOP, style = MaterialTheme.typography.displaySmallEmphasized.copy(fontSize = 30.sp, lineHeight = 34.sp))
                }
            }
        }
    }
}

/** Fraction 0..1 of each of the four dots' size; null draws an empty ring. */
internal fun dotFrame(phase: Phase, t: Float, reducedMotion: Boolean): List<Float?> = when (phase) {
    Phase.LISTENING -> if (reducedMotion) List(4) { 0.8f } else List(4) { i ->
        // A soft wave across the dots: she sees it is listening.
        0.65f + 0.35f * kotlin.math.sin((t * 2 * Math.PI + i * 0.9).toFloat()).let { (it + 1) / 2 }
    }
    Phase.THINKING -> {
        val filled = if (reducedMotion) 2 else (t * 4).toInt().coerceIn(0, 3) + 1
        List(4) { i -> if (i < filled) 1f else null }
    }
    Phase.SPEAKING -> List(4) { if (reducedMotion) 1f else 0.85f + 0.15f * kotlin.math.sin((t * 2 * Math.PI).toFloat()).let { (it + 1) / 2 } }
    Phase.DONE, Phase.IDLE -> List(4) { null }
}

@Composable
private fun Dots(phase: Phase, modifier: Modifier) {
    val reducedMotion = LocalReducedMotion.current
    val cycleMs = when (phase) {
        Phase.THINKING -> 1600   // 400 ms per dot
        Phase.SPEAKING -> 1600   // breathing
        else -> 1200
    }
    val t = if (reducedMotion) 0f else rememberInfiniteTransition(label = "dots").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(cycleMs, easing = LinearEasing), RepeatMode.Restart),
        label = "dots-cycle",
    ).value
    val accent = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.onSurface
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), modifier = modifier) {
        dotFrame(phase, t, reducedMotion).forEach { fraction -> Dot(fraction, accent, ring) }
    }
}

@Composable
private fun Dot(fraction: Float?, fill: Color, ring: Color) {
    Canvas(Modifier.size(32.dp)) {
        val full = size.minDimension / 2
        if (fraction == null) {
            val stroke = 3.dp.toPx()
            drawCircle(ring, radius = full - stroke / 2, style = Stroke(stroke))
        } else {
            drawCircle(fill, radius = full * fraction)
        }
    }
}
