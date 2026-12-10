package com.fersaiyan.cyanbridge.shared.ui.components

import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The Joaninha mark (the ladybug from above, four spots), drawn from the same paths as the splash
 * (app res/drawable/splash_joaninha.xml, generated from brand/01 Brand/logo). Body in the brand
 * red, head and spots in ink; both come from the theme so dark mode stays readable. Decorative:
 * no content description, the screen's title says the name.
 */
@Composable
fun JoaninhaMark(modifier: Modifier = Modifier) {
    val red = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val mark = remember(red, ink) { joaninhaVector(red, ink) }
    Image(imageVector = mark, contentDescription = null, modifier = modifier)
}

private fun joaninhaVector(red: Color, ink: Color): ImageVector =
    ImageVector.Builder(
        name = "JoaninhaMark",
        defaultWidth = 256.dp,
        defaultHeight = 256.dp,
        viewportWidth = 256f,
        viewportHeight = 256f,
    ).apply {
        addPath(addPathNodes(HEAD), fill = SolidColor(ink))
        addPath(addPathNodes(WINGS), fill = SolidColor(red))
        SPOTS.forEach { addPath(addPathNodes(it), fill = SolidColor(ink)) }
    }.build()

private const val HEAD = "M 48.32 55.09 A 108.0 108.0 0 0 1 207.68 55.09 A 150.0 150.0 0 0 1 48.32 55.09 Z"
private const val WINGS =
    "M 121.00 91.84 A 150.0 150.0 0 0 1 40.91 64.13 A 108.0 108.0 0 0 0 121.00 235.77 Z " +
        "M 135.00 91.84 A 150.0 150.0 0 0 0 215.09 64.13 A 108.0 108.0 0 0 1 135.00 235.77 Z"
private val SPOTS = listOf(
    "M 69.00 132.00 a 15 15 0 1 0 30 0 a 15 15 0 1 0 -30 0 Z",
    "M 157.00 132.00 a 15 15 0 1 0 30 0 a 15 15 0 1 0 -30 0 Z",
    "M 75.00 184.00 a 15 15 0 1 0 30 0 a 15 15 0 1 0 -30 0 Z",
    "M 151.00 184.00 a 15 15 0 1 0 30 0 a 15 15 0 1 0 -30 0 Z",
)
