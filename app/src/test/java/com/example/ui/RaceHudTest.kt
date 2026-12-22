package com.example.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.example.game.RoboEngineTest
import com.example.game.RoadRashGameEngine
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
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

    @Test
    @Config(qualifiers = "w520dp-h320dp-land-xhdpi", sdk = [36])
    fun landscape_top_bar_fits_a_narrow_safe_area() {
        showHud(engine(), isLandscape = true)
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot

        listOf("P3/17", "00:00", "HP 100%", "BIKE 100%").forEach { label ->
            val bounds = compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
            assertTrue("$label must stay on screen", bounds.left >= root.left && bounds.right <= root.right)
            assertTrue("$label must keep visible width", bounds.width > 1f)
        }
    }

    @Test
    fun hud_locks_internal_font_scale_against_system_setting() {
        val engine = engine()
        val frameTick = mutableFloatStateOf(0f)
        val hudTick = mutableIntStateOf(0)
        val fontScale = mutableFloatStateOf(1.3f)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale.value)) {
                RoadRashTheme {
                    GameHud(
                        gameEngine = engine,
                        frameTickState = frameTick,
                        hudRefreshTickState = hudTick,
                        isLandscape = false,
                        isPaused = false,
                        onPauseRace = {}
                    )
                }
            }
        }

        val scaled = compose.onNodeWithText("HP 100%").fetchSemanticsNode().boundsInRoot
        fontScale.floatValue = 1f
        compose.waitForIdle()
        val normal = compose.onNodeWithText("HP 100%").fetchSemanticsNode().boundsInRoot

        assertEquals(normal.left, scaled.left, 0.01f)
        assertEquals(normal.top, scaled.top, 0.01f)
        assertEquals(normal.width, scaled.width, 0.01f)
        assertEquals(normal.height, scaled.height, 0.01f)
    }
}
