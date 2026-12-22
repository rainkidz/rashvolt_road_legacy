package com.example.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.GarageRepository
import com.example.data.TimeAttackRecordStore
import com.example.game.RoboEngineTest
import com.example.game.RoadRashGameEngine
import com.example.model.RaceMode
import com.example.model.TrackTheme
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
class TimeAttackResultsTest : RoboEngineTest() {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun finished_time_attack_shows_the_new_best_time() {
        val engine = newEngine(raceMode = RaceMode.TIME_ATTACK).apply {
            skipCountdown()
            playerBiker.finishTimeSec = 41.2f
        }
        compose.setContent {
            RoadRashTheme {
                RaceResultsDialog(
                    gameEngine = engine,
                    onRematch = {},
                    onReturnMenu = {},
                    timeAttackBestSec = 41.2f,
                    timeAttackIsNewBest = true
                )
            }
        }

        compose.onNodeWithText("NEW BEST: 41.2s").assertExists()
    }

    @Test
    fun time_up_dnf_shows_no_best_time_banner() {
        val engine = newEngine(raceMode = RaceMode.TIME_ATTACK).apply {
            skipCountdown()
            val remaining = RoadRashGameEngine::class.java.getDeclaredField("timeAttackRemaining")
            remaining.isAccessible = true
            remaining.setFloat(this, 0.01f)
            advance(0.1f)
        }
        compose.setContent {
            RoadRashTheme {
                RaceResultsDialog(
                    gameEngine = engine,
                    onRematch = {},
                    onReturnMenu = {}
                )
            }
        }

        compose.onNodeWithText("DNF - TIME UP").assertExists()
        compose.onNodeWithText("NEW BEST", substring = true).assertDoesNotExist()
    }

    @Test
    fun menu_shows_the_saved_time_attack_best() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(TimeAttackRecordStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        TimeAttackRecordStore.record(context, TrackTheme.ALPINE_VALLEY, 41.2f)
        val repository = GarageRepository(context)

        compose.setContent {
            RoadRashTheme {
                MainMenuScreen(
                    garageRepo = repository,
                    onStartSinglePlayer = {},
                    onStartTimeAttack = {},
                    onOpenGarage = {},
                    onToggleMute = {},
                    isMuted = false
                )
            }
        }

        compose.onNodeWithText("BEST 41.2s", substring = true).assertExists()
    }
}
