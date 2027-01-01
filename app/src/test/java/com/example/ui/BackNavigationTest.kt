package com.example.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.GarageRepository
import com.example.ui.theme.RoadRashTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class BackNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val repository: GarageRepository by lazy {
        GarageRepository(ApplicationProvider.getApplicationContext<Context>())
    }

    private fun showMenu() {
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
    }

    private fun pressSystemBack() {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun garage_back_returns_to_menu_instead_of_finishing_the_activity() {
        var backToMenu = 0
        compose.setContent {
            RoadRashTheme {
                GarageScreen(garageRepo = repository, onBackToMenu = { backToMenu++ })
            }
        }

        pressSystemBack()

        assertEquals(1, backToMenu)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun main_menu_back_closes_settings_before_leaving_the_app() {
        showMenu()
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("PENGATURAN").assertExists()

        pressSystemBack()

        compose.onAllNodesWithText("PENGATURAN").assertCountEquals(0)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun main_menu_back_closes_control_editor() {
        showMenu()
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("ATUR TOMBOL").performClick()
        compose.onNodeWithText("Seret tombol", substring = true).assertExists()

        pressSystemBack()

        compose.onAllNodesWithText("Seret tombol", substring = true).assertCountEquals(0)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun main_menu_back_closes_control_tutorial() {
        showMenu()
        compose.onNodeWithTag("settings_button").performClick()
        compose.onNodeWithText("LIHAT TUTORIAL KONTROL").performClick()
        compose.onNodeWithText("MENGERTI").assertExists()

        pressSystemBack()

        compose.onAllNodesWithText("MENGERTI").assertCountEquals(0)
        assertFalse(compose.activity.isFinishing)
    }
}
