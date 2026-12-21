package com.example.ui.controls

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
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
class InvisibleRaceControlsTest {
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
                InvisibleRaceControls(
                    gameEngine = engine,
                    positions = positions,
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
            "steer_left_button",
            "steer_right_button",
            "brake_button",
            "throttle_button",
            "nitro_button",
            "punch_button",
            "kick_button"
        ).forEach {
            assertTrue(
                "missing touch target $it",
                compose.onAllNodesWithTag(it).fetchSemanticsNodes().size == 1
            )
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
    fun steering_buttons_drive_analog_steer_input() {
        val engine = startControls()

        compose.onNodeWithTag("steer_left_button").performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals(-1f, engine.steerInput, 0.001f)

        compose.onNodeWithTag("steer_left_button").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0f, engine.steerInput, 0.001f)

        compose.onNodeWithTag("steer_right_button").performTouchInput { down(center) }
        compose.waitForIdle()
        assertEquals(1f, engine.steerInput, 0.001f)

        compose.onNodeWithTag("steer_right_button").performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(0f, engine.steerInput, 0.001f)
    }

    @Test
    fun nitro_double_tap_toggles_the_latch() {
        val engine = startControls()

        compose.onNodeWithTag("nitro_button").performTouchInput { doubleClick() }
        compose.waitForIdle()
        assertTrue(engine.nitroInput)

        compose.onNodeWithTag("nitro_button").performTouchInput { doubleClick() }
        compose.waitForIdle()
        assertFalse(engine.nitroInput)
    }
}
