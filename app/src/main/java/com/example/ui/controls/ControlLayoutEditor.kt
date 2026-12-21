package com.example.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.RetroYellow
import com.example.ui.theme.TextLight
import com.example.ui.theme.NitroBlue

/**
 * Editable ghost of the invisible race controls: drag any circle to reposition it.
 * Changes are clamped inside the playfield and persisted by the caller on every drag end.
 */
@Composable
fun ControlLayoutEditor(
    positions: MutableMap<RaceControl, ControlPos>,
    isLandscape: Boolean,
    onPersist: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf<RaceControl?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE607090E))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ATUR TOMBOL",
                color = RetroYellow,
                fontSize = 16.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Seret tombol ke posisi paling nyaman. Tersimpan otomatis (${if (isLandscape) "landscape" else "portrait"}).",
                color = TextLight.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontFamily = ChakraPetchFontFamily,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val density = LocalDensity.current
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()

                positions.forEach { (control, pos) ->
                    val sizeDp = RaceControlLayout.sizeDp(control)
                    val (halfWidth, halfHeight) = RaceControlLayout.halfFractions(
                        control, widthPx, heightPx, density.density
                    )
                    val accent = controlAccent(control)
                    val active = dragging == control
                    Box(
                        modifier = Modifier
                            .offset(
                                x = with(density) { (pos.x * widthPx).toDp() } - (sizeDp / 2f).dp,
                                y = with(density) { (pos.y * heightPx).toDp() } - (sizeDp / 2f).dp
                            )
                            .size(sizeDp.dp)
                            .background(accent.copy(alpha = if (active) 0.28f else 0.10f), CircleShape)
                            .border(
                                width = if (active) 3.dp else 1.5.dp,
                                color = accent.copy(alpha = if (active) 1f else 0.8f),
                                shape = CircleShape
                            )
                            .pointerInput(control) {
                                detectDragGestures(
                                    onDragStart = { dragging = control },
                                    onDragEnd = {
                                        dragging = null
                                        onPersist()
                                    },
                                    onDragCancel = {
                                        dragging = null
                                        onPersist()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val current = positions[control] ?: return@detectDragGestures
                                        positions[control] = RaceControlLayout.clamp(
                                            ControlPos(
                                                current.x + dragAmount.x / widthPx,
                                                current.y + dragAmount.y / heightPx
                                            ),
                                            halfWidth,
                                            halfHeight
                                        )
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = RaceControlLayout.label(control),
                            color = TextLight,
                            fontSize = 10.sp,
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("RESET", color = TextLight, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonOrange)
                ) {
                    Text("SELESAI", color = Color.Black, fontFamily = ChakraPetchFontFamily, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

internal fun controlAccent(control: RaceControl): Color = when (control) {
    RaceControl.STEER_LEFT, RaceControl.STEER_RIGHT -> CyberCyan
    RaceControl.BRAKE -> NeonOrange
    RaceControl.GAS -> DashLedGreen
    RaceControl.NITRO -> NitroBlue
    RaceControl.PUNCH -> NeonOrange
    RaceControl.KICK -> RetroYellow
}
