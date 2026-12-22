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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.RoadRashGameEngine

/**
 * Invisible race touch layer. The left analog pad steers on its horizontal axis and brakes when
 * pulled down; positions are fractions of the playfield above the dashboard and are stored per
 * orientation. The visible white faces live only in the tutorial and layout editor previews.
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

        positions.forEach { (control, savedPos) ->
            val sizeDp = RaceControlLayout.sizeDp(control, isLandscape)
            val pos = RaceControlLayout.clampToPlayfield(
                control, savedPos, isLandscape, widthPx, heightPx, density.density
            )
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
                    onPress = { gameEngine.throttleInput = true },
                    onRelease = { gameEngine.throttleInput = false }
                )
                RaceControl.NITRO -> Box(
                    modifier = target.pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { gameEngine.nitroInput = !gameEngine.nitroInput })
                    }
                ) {}
                RaceControl.PUNCH -> TapTarget(target) { gameEngine.triggerPunch() }
                RaceControl.KICK -> TapTarget(target) { gameEngine.triggerSmartAttack(isKick = true) }
            }
        }
    }
}

@Composable
private fun SteerPadTarget(gameEngine: RoadRashGameEngine, modifier: Modifier) {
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
                var brakeLatched = false

                fun apply(pos: Offset) {
                    val raw = pos - center
                    val input = SteerPad.read(raw.x, raw.y, radius, brakeLatched)
                    brakeLatched = input.brake
                    gameEngine.steerInput = input.steer
                    gameEngine.brakeInput = input.brake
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
                    gameEngine.steerInput = 0f
                    gameEngine.brakeInput = false
                }
            }
        }
    ) {}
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
    ) {}
}

@Composable
private fun TapTarget(
    modifier: Modifier,
    onTap: () -> Unit
) {
    val currentOnTap by rememberUpdatedState(onTap)
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures(onPress = {
                currentOnTap()
                tryAwaitRelease()
            })
        }
    ) {}
}
