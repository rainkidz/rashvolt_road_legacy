package com.example.ui.controls

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.RoadRashGameEngine

/**
 * Invisible, thumb-sized touch targets for the whole race HUD.
 * Positions are fractions of the layer (the playfield above the dashboard), so the user can
 * rearrange every button from the pause menu or settings and the layout is stored per orientation.
 */
@Composable
fun InvisibleRaceControls(
    gameEngine: RoadRashGameEngine,
    positions: Map<RaceControl, ControlPos>,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        var steerLeftHeld by remember(gameEngine) { mutableStateOf(false) }
        var steerRightHeld by remember(gameEngine) { mutableStateOf(false) }

        fun applySteer() {
            gameEngine.steerInput = (if (steerRightHeld) 1f else 0f) - (if (steerLeftHeld) 1f else 0f)
        }

        DisposableEffect(gameEngine) {
            onDispose {
                gameEngine.steerInput = 0f
                gameEngine.throttleInput = false
                gameEngine.brakeInput = false
            }
        }

        positions.forEach { (control, pos) ->
            val sizeDp = RaceControlLayout.sizeDp(control)
            val x = with(density) { (pos.x * widthPx).toDp() } - (sizeDp / 2f).dp
            val y = with(density) { (pos.y * heightPx).toDp() } - (sizeDp / 2f).dp
            val target = Modifier
                .offset(x = x, y = y)
                .size(sizeDp.dp)
                .testTag(control.testTag())

            when (control) {
                RaceControl.GAS -> HoldTarget(
                    modifier = target,
                    onPress = { gameEngine.throttleInput = true },
                    onRelease = { gameEngine.throttleInput = false }
                )
                RaceControl.BRAKE -> HoldTarget(
                    modifier = target,
                    onPress = { gameEngine.brakeInput = true },
                    onRelease = { gameEngine.brakeInput = false }
                )
                RaceControl.STEER_LEFT -> HoldTarget(
                    modifier = target,
                    onPress = { steerLeftHeld = true; applySteer() },
                    onRelease = { steerLeftHeld = false; applySteer() }
                )
                RaceControl.STEER_RIGHT -> HoldTarget(
                    modifier = target,
                    onPress = { steerRightHeld = true; applySteer() },
                    onRelease = { steerRightHeld = false; applySteer() }
                )
                RaceControl.PUNCH -> TapTarget(target) { gameEngine.triggerPunch() }
                RaceControl.KICK -> TapTarget(target) { gameEngine.triggerSmartAttack(isKick = true) }
                RaceControl.NITRO -> Box(
                    modifier = target.pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { gameEngine.nitroInput = !gameEngine.nitroInput })
                    }
                )
            }
        }
    }
}

private fun RaceControl.testTag(): String = when (this) {
    RaceControl.STEER_LEFT -> "steer_left_button"
    RaceControl.STEER_RIGHT -> "steer_right_button"
    RaceControl.BRAKE -> "brake_button"
    RaceControl.GAS -> "throttle_button"
    RaceControl.NITRO -> "nitro_button"
    RaceControl.PUNCH -> "punch_button"
    RaceControl.KICK -> "kick_button"
}

@Composable
private fun HoldTarget(
    modifier: Modifier,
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
        }
    )
}

@Composable
private fun TapTarget(modifier: Modifier, onTap: () -> Unit) {
    val currentOnTap by rememberUpdatedState(onTap)
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(onPress = {
                currentOnTap()
                tryAwaitRelease()
            })
        }
    )
}
