package com.example.ui.hud

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Shape

/**
 * Custom chamfered sports-cockpit polygon shape so HUD surfaces look like sculpted
 * superbike/arcade hardware rather than generic rounded squares.
 */
fun chamferedHudShape(
    cutTopStart: Float = 0.18f,
    cutTopEnd: Float = 0.06f,
    cutBottomStart: Float = 0.06f,
    cutBottomEnd: Float = 0.18f
): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val ts = minOf(w, h) * cutTopStart
    val te = minOf(w, h) * cutTopEnd
    val bs = minOf(w, h) * cutBottomStart
    val be = minOf(w, h) * cutBottomEnd

    moveTo(ts, 0f)
    lineTo(w - te, 0f)
    lineTo(w, te)
    lineTo(w, h - be)
    lineTo(w - be, h)
    lineTo(bs, h)
    lineTo(0f, h - bs)
    lineTo(0f, ts)
    close()
}
