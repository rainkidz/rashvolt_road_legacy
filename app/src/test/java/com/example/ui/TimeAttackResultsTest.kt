package com.example.ui

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.GarageRepository
import com.example.data.TimeAttackRecordStore
import com.example.game.RoboEngineTest
import com.example.game.RoadRashGameEngine
import com.example.model.RaceMode
import com.example.model.TrackTheme
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.runBlocking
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
        val field = AppDatabase::class.java.getDeclaredField("INSTANCE")
        field.isAccessible = true
        (field.get(null) as? AppDatabase)?.close()
        field.set(null, null)
        context.deleteDatabase("road_rash_database")
        runBlocking {
            val store = TimeAttackRecordStore(context)
            store.record(TrackTheme.ALPINE_VALLEY, 41.2f)
            store.record(TrackTheme.ALPINE_VALLEY, 44.8f)
            store.record(TrackTheme.ALPINE_VALLEY, 47.1f)
        }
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

        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("BEST 41.2s", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("BEST 41.2s", substring = true).assertExists()
        compose.onNodeWithText("TOP 3: 41.2s  44.8s  47.1s").assertExists()
    }
}
