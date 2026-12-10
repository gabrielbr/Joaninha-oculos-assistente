package com.fersaiyan.cyanbridge.shared.ui.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp

/**
 * Joaninha's spacing, from `brand/02 Design System/README.md` §6: the scale is 4, 8, 12, 16, 24, 32, 48;
 * screens use 16 dp padding and 16 dp gaps. Every main screen (Óculos, Conversas, Mídia, Plugins, Ajustes)
 * lays out its list with [screen] and [gap], and every card pads its content by [card].
 */
object JoaninhaSpace {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Between cards and sections in a screen's list. */
    val gap = l

    /** Inside a card, around its content. */
    val card = l

    /** Between related things inside one card or group (a title and its buttons, two rows of buttons). */
    val group = s

    /** A main screen's list: 16 dp at the edges, room under the last card. */
    val screen = PaddingValues(start = l, top = l, end = l, bottom = xl)

    /** The same, with room for a floating button over the end of the list. */
    val screenWithFab = PaddingValues(start = l, top = l, end = l, bottom = 96.dp)
}
