package com.example.ui.controls

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ControlOverlaysTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tutorial_button_dismisses_the_walkthrough() {
        var dismissed = false
        compose.setContent {
            ControlTutorialOverlay(
                positions = RaceControlLayout.defaultPositions(isLandscape = false),
                isLandscape = false,
                buttonLabel = "MULAI BALAPAN",
                onDismiss = { dismissed = true }
            )
        }

        compose.onNodeWithText("MULAI BALAPAN").performClick()

        assertTrue(dismissed)
    }

    @Test
    fun dragging_a_button_moves_it_and_persists() {
        val positions = mutableStateMapOf<RaceControl, ControlPos>().apply {
            putAll(RaceControlLayout.defaultPositions(isLandscape = false))
        }
        var persistCount = 0
        compose.setContent {
            ControlLayoutEditor(
                positions = positions,
                isLandscape = false,
                onPersist = { persistCount++ },
                onReset = {},
                onClose = {}
            )
        }
        val before = positions.getValue(RaceControl.GAS)

        compose.onNodeWithTag("throttle_button").performTouchInput {
            swipe(start = center, end = center + Offset(-90f, -90f), durationMillis = 300)
        }
        compose.waitForIdle()

        val after = positions.getValue(RaceControl.GAS)
        assertTrue("x should move left: $before -> $after", after.x < before.x)
        assertTrue("y should move up: $before -> $after", after.y < before.y)
        assertTrue(positions.values.all { it.x in 0f..1f && it.y in 0f..1f })
        assertTrue("layout must be persisted after the drag", persistCount > 0)
    }

    @Test
    fun editor_can_drag_the_analog_pad() {
        val positions = mutableStateMapOf<RaceControl, ControlPos>().apply {
            putAll(RaceControlLayout.defaultPositions(isLandscape = false))
        }
        compose.setContent {
            ControlLayoutEditor(
                positions = positions,
                isLandscape = false,
                onPersist = {},
                onReset = {},
                onClose = {}
            )
        }
        val before = positions.getValue(RaceControl.STEER_PAD)

        compose.onNodeWithTag("steer_pad").performTouchInput {
            swipe(start = center, end = center + Offset(40f, -40f), durationMillis = 300)
        }
        compose.waitForIdle()

        val after = positions.getValue(RaceControl.STEER_PAD)
        assertTrue("pad should move right: $before -> $after", after.x > before.x)
        assertTrue("pad should move up: $before -> $after", after.y < before.y)
    }
}
