package com.example.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.RoadRashGameEngine
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Plain white translucent race controls. The left analog pad steers on its horizontal axis and
 * brakes when pulled down; positions are fractions of the playfield above the dashboard and are
 * stored per orientation.
 */
@Composable
fun RaceTouchControls(
    gameEngine: RoadRashGameEngine,
    positions: Map<RaceControl, ControlPos>,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        DisposableEffect(gameEngine) {
            onDispose {
                gameEngine.steerInput = 0f
                gameEngine.throttleInput = false
                gameEngine.brakeInput = false
            }
        }

        positions.forEach { (control, pos) ->
            val sizeDp = RaceControlLayout.sizeDp(control, isLandscape)
            val x = with(density) { (pos.x * widthPx).toDp() } - (sizeDp / 2f).dp
            val y = with(density) { (pos.y * heightPx).toDp() } - (sizeDp / 2f).dp
            val target = Modifier
                .offset(x = x, y = y)
                .size(sizeDp.dp)
                .testTag(control.testTag())

            when (control) {
                RaceControl.STEER_PAD -> SteerPadTarget(gameEngine, target)
                RaceControl.GAS -> HoldTarget(
                    modifier = target,
                    control = control,
                    sizeDp = sizeDp,
                    onPress = { gameEngine.throttleInput = true },
                    onRelease = { gameEngine.throttleInput = false }
                )
                RaceControl.NITRO -> Box(
                    modifier = target.pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { gameEngine.nitroInput = !gameEngine.nitroInput })
                    },
                    contentAlignment = Alignment.Center
                ) {
                    ControlFace(control, sizeDp, modifier = Modifier.fillMaxSize())
                }
                RaceControl.PUNCH -> TapTarget(target, control, sizeDp) { gameEngine.triggerPunch() }
                RaceControl.KICK -> TapTarget(target, control, sizeDp) { gameEngine.triggerSmartAttack(isKick = true) }
            }
        }
    }
}

@Composable
private fun SteerPadTarget(gameEngine: RoadRashGameEngine, modifier: Modifier) {
    var knob by remember(gameEngine) { mutableStateOf(Offset.Zero) }

    DisposableEffect(gameEngine) {
        onDispose {
            gameEngine.steerInput = 0f
            gameEngine.brakeInput = false
        }
    }

    Box(
        modifier = modifier.pointerInput(gameEngine) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.width / 2f
                val maxKnobOffset = radius * 0.58f
                var brakeLatched = false

                fun apply(pos: Offset) {
                    val raw = pos - center
                    val input = SteerPad.read(raw.x, raw.y, radius, brakeLatched)
                    brakeLatched = input.brake
                    gameEngine.steerInput = input.steer
                    gameEngine.brakeInput = input.brake
                    val dist = hypot(raw.x, raw.y)
                    knob = if (dist > 0.001f) {
                        val scale = minOf(dist, maxKnobOffset) / dist
                        Offset(raw.x * scale, raw.y * scale)
                    } else {
                        Offset.Zero
                    }
                }

                apply(down.position)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) break
                        apply(change.position)
                        change.consume()
                    }
                } finally {
                    knob = Offset.Zero
                    gameEngine.steerInput = 0f
                    gameEngine.brakeInput = false
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Color.White.copy(alpha = 0.16f), CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
        )
        Box(
            modifier = Modifier
                .fillMaxSize(0.42f)
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .background(Color.White.copy(alpha = 0.65f), CircleShape)
        )
    }
}

@Composable
private fun HoldTarget(
    modifier: Modifier,
    control: RaceControl,
    sizeDp: Float,
    onPress: () -> Unit,
    onRelease: () -> Unit
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    DisposableEffect(Unit) {
        onDispose { currentOnRelease() }
    }
    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                currentOnPress()
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val pointer = event.changes.firstOrNull { it.id == down.id }
                        if (pointer == null || !pointer.pressed) break
                        pointer.consume()
                    }
                } finally {
                    currentOnRelease()
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        ControlFace(control, sizeDp, modifier = Modifier.fillMaxSize())
    }
}

@Composable
private fun TapTarget(
    modifier: Modifier,
    control: RaceControl,
    sizeDp: Float,
    onTap: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(onPress = {
                currentOnTap()
                tryAwaitRelease()
            })
        },
        contentAlignment = Alignment.Center
    ) {
        ControlFace(control, sizeDp, modifier = Modifier.fillMaxSize())
    }
}
