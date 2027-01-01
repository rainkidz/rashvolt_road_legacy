package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.GarageRepository
import com.example.data.PlayerProfileEntity
import com.example.engine.RetroSoundEngine
import com.example.model.TrackTheme
import com.example.ui.MainMenuScreen
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class AppStateRestorationTest {
    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val repository by lazy { GarageRepository(context) }
    private val soundEngine by lazy { RetroSoundEngine(context) }

    @Test
    fun garage_screen_survives_saved_state_restore() {
        val restorationTester = StateRestorationTester(compose)
        restorationTester.setContent {
            RoadRashTheme {
                RoadRashApp(garageRepo = repository, soundEngine = soundEngine)
            }
        }

        compose.onNodeWithTag("open_garage_button").performScrollTo().performClick()
        compose.onNodeWithTag("garage_back_button").assertExists()

        restorationTester.emulateSavedInstanceStateRestore()

        compose.onNodeWithTag("garage_back_button").assertExists()
    }

    @Test
    fun menu_track_selection_survives_saved_state_restore() {
        runBlocking {
            AppDatabase.getDatabase(context).garageDao().insertProfile(
                PlayerProfileEntity(
                    playerName = "TEST RIDER",
                    cash = 1500,
                    careerWins = 0,
                    careerKOs = 0,
                    selectedBikeId = "bike_rat_250",
                    selectedWeapon = "FISTS",
                    engineLevel = 1,
                    handlingLevel = 1,
                    armorLevel = 1,
                    nitroLevel = 1,
                    crtFilterEnabled = true,
                    tireGripLevel = 1,
                    gearboxLevel = 1,
                    unlockedThemeOrdinal = 3
                )
            )
        }
        compose.waitUntil(timeoutMillis = 5_000) {
            repository.profile.value.unlockedThemeOrdinal == 3
        }

        var startedTrack: TrackTheme? = null
        val restorationTester = StateRestorationTester(compose)
        restorationTester.setContent {
            RoadRashTheme {
                MainMenuScreen(
                    garageRepo = repository,
                    onStartSinglePlayer = {},
                    onStartTimeAttack = { startedTrack = it },
                    onOpenGarage = {},
                    onToggleMute = {},
                    isMuted = false
                )
            }
        }

        compose.onNodeWithTag("track_card_PACIFIC_COAST").performScrollTo().performClick()
        restorationTester.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("start_time_attack_button").performScrollTo().performClick()

        assertEquals(TrackTheme.PACIFIC_COAST, startedTrack)
    }
}
