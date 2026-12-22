package com.example.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Plain white translucent buttons carry no text, so each control maps to one glyph. */
internal fun controlIcon(control: RaceControl): ImageVector = when (control) {
    RaceControl.STEER_PAD -> Icons.Default.OpenWith
    RaceControl.GAS -> Icons.Default.KeyboardDoubleArrowUp
    RaceControl.NITRO -> Icons.Default.Bolt
    RaceControl.PUNCH -> Icons.Default.SportsMma
    RaceControl.KICK -> Icons.Default.SportsMartialArts
}

@Composable
internal fun ControlGlyph(control: RaceControl, sizeDp: Float, modifier: Modifier = Modifier) {
    Icon(
        imageVector = controlIcon(control),
        contentDescription = RaceControlLayout.name(control),
        tint = Color.White,
        modifier = modifier.size(sizeDp.dp)
    )
}

/**
 * Static look of one button: translucent white disc + white icon. The analog pad is drawn as a
 * base disc with a thumb knob to hint that it can be slid.
 */
@Composable
internal fun ControlFace(
    control: RaceControl,
    sizeDp: Float,
    modifier: Modifier = Modifier,
    fillAlpha: Float = 0.30f
) {
    if (control == RaceControl.STEER_PAD) {
        Box(
            modifier = modifier
                .background(Color.White.copy(alpha = fillAlpha * 0.5f), CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize(0.42f)
                    .background(Color.White.copy(alpha = (fillAlpha + 0.28f).coerceAtMost(0.9f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ControlGlyph(control, sizeDp = sizeDp * 0.17f)
            }
        }
    } else {
        Box(
            modifier = modifier.background(Color.White.copy(alpha = fillAlpha), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ControlGlyph(control, sizeDp = sizeDp * 0.44f)
        }
    }
}
