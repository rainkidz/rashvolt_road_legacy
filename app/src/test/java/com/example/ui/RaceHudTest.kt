package com.example.ui

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.game.RoboEngineTest
import com.example.game.RoadRashGameEngine
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class RaceHudTest : RoboEngineTest() {
    @get:Rule
    val compose = createComposeRule()

    private fun engine(): RoadRashGameEngine = newEngine().apply {
        skipCountdown()
        playerBiker.rank = 3
    }

    private fun showHud(engine: RoadRashGameEngine, isLandscape: Boolean) {
        val frameTick = mutableFloatStateOf(0f)
        val hudTick = mutableIntStateOf(0)
        compose.setContent {
            RoadRashTheme {
                GameHud(
                    gameEngine = engine,
                    frameTickState = frameTick,
                    hudRefreshTickState = hudTick,
                    isLandscape = isLandscape,
                    isPaused = false,
                    onPauseRace = {}
                )
            }
        }
    }

    @Test
    fun portrait_hud_shows_each_telemetry_value_once() {
        showHud(engine(), isLandscape = false)

        compose.onAllNodesWithText("00:00").assertCountEquals(1)
        compose.onNodeWithText("P3/17").assertExists()
        compose.onNodeWithText("KO 0").assertExists()
        compose.onAllNodesWithText("HP 100%").assertCountEquals(1)
        compose.onNodeWithText("100% OK").assertExists()
    }

    @Test
    fun landscape_hud_moves_health_meters_to_top_and_hides_bottom_strip() {
        showHud(engine(), isLandscape = true)

        compose.onAllNodesWithText("00:00").assertCountEquals(1)
        compose.onNodeWithText("P3/17").assertExists()
        compose.onAllNodesWithText("HP 100%").assertCountEquals(1)
        compose.onAllNodesWithText("BIKE 100%").assertCountEquals(1)
        compose.onNodeWithText("100% OK").assertDoesNotExist()
    }
}
