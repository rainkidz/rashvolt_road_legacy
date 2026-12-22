package com.example.ui.controls

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.PlayerProfile
import com.example.engine.RetroSoundEngine
import com.example.game.RoadRashGameEngine
import com.example.model.TrackTheme
import com.example.model.WeaponType
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class RaceTouchControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private fun startControls(): RoadRashGameEngine {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = RoadRashGameEngine(
            theme = TrackTheme.ALPINE_VALLEY,
            playerProfile = PlayerProfile(
                playerName = "TESTER",
                cash = 0,
                careerWins = 0,
                careerKOs = 0,
                selectedBikeId = "bike_rat_250",
                selectedWeapon = WeaponType.FISTS,
                engineLevel = 1,
                handlingLevel = 1,
                armorLevel = 1,
                nitroLevel = 1
            ),
            soundEngine = RetroSoundEngine(context)
        )
        val positions = RaceControlLayout.defaultPositions(isLandscape = false)
        compose.setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                RaceTouchControls(
                    gameEngine = engine,
                    positions = positions,
                    isLandscape = false,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return engine
    }

    @Test
    fun every_control_has_a_touch_target() {
        startControls()
        listOf(
            "steer_pad",
            "throttle_button",
            "punch_button",
            "kick_button"
        ).forEach {
            assertTrue(
                "missing touch target $it",
                compose.onAllNodesWithTag(it).fetchSemanticsNodes().size == 1
            )
        }
        assertEquals(
            "gas and nitro must share one button",
            0,
            compose.onAllNodesWithTag("nitro_button").fetchSemanticsNodes().size
        )
    }

    @Test
    fun saved_offscreen_positions_are_clamped_inside_the_touch_layer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = RoadRashGameEngine(
            theme = TrackTheme.ALPINE_VALLEY,
            playerProfile = PlayerProfile(
                playerName = "TESTER",
                cash = 0,
                careerWins = 0,
                careerKOs = 0,
                selectedBikeId = "bike_rat_250",
                selectedWeapon = WeaponType.FISTS,
                engineLevel = 1,
                handlingLevel = 1,
                armorLevel = 1,
                nitroLevel = 1
            ),
            soundEngine = RetroSoundEngine(context)
        )
        val positions = RaceControl.entries.associateWith { ControlPos(1f, 1f) }
        compose.setContent {
            Box(modifier = Modifier.size(300.dp, 180.dp).testTag("playfield")) {
                RaceTouchControls(
                    gameEngine = engine,
                    positions = positions,
                    isLandscape = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        val playfield = compose.onNodeWithTag("playfield").fetchSemanticsNode().boundsInRoot

        RaceControl.entries.forEach { control ->
            val bounds = compose.onNodeWithTag(control.testTag()).fetchSemanticsNode().boundsInRoot
            assertTrue("$control left ${bounds.left} < ${playfield.left}", bounds.left >= playfield.left - 1f)
            assertTrue("$control right ${bounds.right} > ${playfield.right}", bounds.right <= playfield.right + 1f)
            assertTrue("$control top ${bounds.top} < ${playfield.top}", bounds.top >= playfield.top - 1f)
            assertTrue("$control bottom ${bounds.bottom} > ${playfield.bottom}", bounds.bottom <= playfield.bottom + 1f)
        }
    }

    @Test
    fun gas_holds_while_pressed_and_releases_on_lift() {
        val engine = startControls()

        compose.onNodeWithTag("throttle_button").performTouchInput { down(center) }
        compose.waitForIdle()
        assertTrue(engine.throttleInput)

        compose.onNodeWithTag("throttle_button").performTouchInput { up() }
        compose.waitForIdle()
        assertFalse(engine.throttleInput)
    }

    @Test
    fun pad_slides_analog_steering_left_and_right() {
        val engine = startControls()

        compose.onNodeWithTag("steer_pad").performTouchInput { down(center) }
        compose.onNodeWithTag("steer_pad").performTouchInput { moveTo(Offset(right - 1f, center.y)) }
        compose.waitForIdle()
        assertTrue("right steer=${engine.steerInput}", engine.steerInput > 0.9f)

        compose.onNodeWithTag("steer_pad").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0f, engine.steerInput, 0.001f)

        compose.onNodeWithTag("steer_pad").performTouchInput { down(center) }
        compose.onNodeWithTag("steer_pad").performTouchInput { moveTo(Offset(left + 1f, center.y)) }
        compose.waitForIdle()
        assertTrue("left steer=${engine.steerInput}", engine.steerInput < -0.9f)

        compose.onNodeWithTag("steer_pad").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0f, engine.steerInput, 0.001f)
    }

    @Test
    fun pulling_pad_down_brakes_and_release_clears_it() {
        val engine = startControls()

        compose.onNodeWithTag("steer_pad").performTouchInput { down(center) }
        compose.onNodeWithTag("steer_pad").performTouchInput { moveTo(Offset(center.x, bottom - 1f)) }
        compose.waitForIdle()
        assertTrue(engine.brakeInput)
        assertEquals(0f, engine.steerInput, 0.001f)

        compose.onNodeWithTag("steer_pad").performTouchInput { up() }
        compose.waitForIdle()
        assertFalse(engine.brakeInput)
    }

    @Test
    fun diagonal_pad_pull_steers_and_brakes_together() {
        val engine = startControls()

        compose.onNodeWithTag("steer_pad").performTouchInput { down(center) }
        compose.onNodeWithTag("steer_pad").performTouchInput { moveTo(Offset(left + 1f, bottom - 1f)) }
        compose.waitForIdle()
        assertTrue("steer=${engine.steerInput}", engine.steerInput < -0.9f)
        assertTrue(engine.brakeInput)

        compose.onNodeWithTag("steer_pad").performTouchInput { up() }
        compose.waitForIdle()
        assertFalse(engine.brakeInput)
        assertEquals(0f, engine.steerInput, 0.001f)
    }

    @Test
    fun gas_double_tap_toggles_the_nitro_latch() {
        val engine = startControls()

        compose.onNodeWithTag("throttle_button").performTouchInput { doubleClick() }
        compose.waitForIdle()
        assertTrue(engine.nitroInput)

        compose.onNodeWithTag("throttle_button").performTouchInput { doubleClick() }
        compose.waitForIdle()
        assertFalse(engine.nitroInput)
    }

    @Test
    fun single_gas_tap_does_not_activate_nitro() {
        val engine = startControls()

        compose.onNodeWithTag("throttle_button").performTouchInput { click() }
        compose.waitForIdle()

        assertFalse(engine.nitroInput)
        assertFalse(engine.throttleInput)
    }
}
