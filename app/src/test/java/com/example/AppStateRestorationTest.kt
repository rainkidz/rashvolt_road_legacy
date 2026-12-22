package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.GarageRepository
import com.example.engine.RetroSoundEngine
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
}
