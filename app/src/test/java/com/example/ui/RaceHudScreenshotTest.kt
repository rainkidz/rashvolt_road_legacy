package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.example.game.RoboEngineTest
import com.example.game.RoadRashGameEngine
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class RaceHudScreenshotTest : RoboEngineTest() {
    @get:Rule
    val compose = createComposeRule()

    private fun engine(): RoadRashGameEngine = newEngine().apply {
        skipCountdown()
        playerBiker.rank = 3
    }

    private fun capture(name: String, isLandscape: Boolean, fontScale: Float = 1f) {
        val engine = engine()
        val frameTick = mutableFloatStateOf(0f)
        val hudTick = mutableIntStateOf(0)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, density.fontScale * fontScale)
            ) {
                RoadRashTheme {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B1016))) {
                        GameHud(
                            gameEngine = engine,
                            frameTickState = frameTick,
                            hudRefreshTickState = hudTick,
                            isLandscape = isLandscape,
                            // Hides the post-countdown banner without advancing AI/combat randomness.
                            isPaused = true,
                            onPauseRace = {}
                        )
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun portrait() = capture("race_hud_portrait", isLandscape = false)

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xhdpi", sdk = [36])
    fun landscape_360dp() = capture("race_hud_landscape_360dp", isLandscape = true)

    @Test
    fun portrait_font_scale_13() = capture("race_hud_portrait_font_scale_13", isLandscape = false, fontScale = 1.3f)
}
