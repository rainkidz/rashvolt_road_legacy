package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.example.game.RoboEngineTest
import com.example.ui.theme.RoadRashTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-land-xhdpi", sdk = [36])
class OverlayFitTest : RoboEngineTest() {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pause_menu_buttons_stay_reachable_on_a_short_landscape_screen() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                RoadRashTheme {
                    PauseMenuDialog(
                        trackName = "ALPINE VALLEY",
                        isMuted = false,
                        onResume = {},
                        onToggleMute = {},
                        onOpenControls = {},
                        onRestart = {},
                        onExitGame = {}
                    )
                }
            }
        }

        compose.onNodeWithTag("pause_exit_button").performScrollTo().assertIsDisplayed()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val exit = compose.onNodeWithTag("pause_exit_button").fetchSemanticsNode().boundsInRoot
        assertTrue("exit button must stay on screen: $exit vs $root", exit.top >= root.top - 1f && exit.bottom <= root.bottom + 1f)
        assertTrue("exit button must keep visible width", exit.width > 1f)
    }

    @Test
    fun results_buttons_stay_reachable_on_a_short_landscape_screen() {
        val engine = newEngine().apply {
            skipCountdown()
            playerBiker.rank = 3
            playerBiker.finishTimeSec = 42.5f
        }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                RoadRashTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RaceResultsDialog(
                            gameEngine = engine,
                            onRematch = {},
                            onReturnMenu = {},
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("results_rematch_button").performScrollTo().assertIsDisplayed()
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val rematch = compose.onNodeWithTag("results_rematch_button").fetchSemanticsNode().boundsInRoot
        assertTrue("rematch button must stay on screen: $rematch vs $root", rematch.top >= root.top - 1f && rematch.bottom <= root.bottom + 1f)
        assertTrue("rematch button must keep visible width", rematch.width > 1f)
    }
}
