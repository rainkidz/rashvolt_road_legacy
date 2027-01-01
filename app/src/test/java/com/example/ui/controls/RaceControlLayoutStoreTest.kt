package com.example.ui.controls

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RaceControlLayoutStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun saved_layout_is_scoped_per_orientation() {
        val portrait = RaceControlLayout.defaultPositions(isLandscape = false)
            .toMutableMap()
            .apply { this[RaceControl.GAS] = ControlPos(0.21f, 0.34f) }
        RaceControlLayoutStore.save(context, isLandscape = false, portrait)

        val loadedPortrait = RaceControlLayoutStore.load(context, isLandscape = false)
        val loadedLandscape = RaceControlLayoutStore.load(context, isLandscape = true)

        assertEquals(0.21f, loadedPortrait.getValue(RaceControl.GAS).x, 0.0001f)
        assertEquals(0.34f, loadedPortrait.getValue(RaceControl.GAS).y, 0.0001f)
        assertEquals(
            RaceControlLayout.defaultPositions(isLandscape = true).getValue(RaceControl.GAS),
            loadedLandscape.getValue(RaceControl.GAS)
        )
    }

    @Test
    fun empty_prefs_fall_back_to_defaults() {
        assertEquals(
            RaceControlLayout.defaultPositions(isLandscape = false),
            RaceControlLayoutStore.load(context, isLandscape = false)
        )
    }

    @Test
    fun tutorial_flag_starts_unseen_and_can_be_reset() {
        assertFalse(RaceControlLayoutStore.tutorialSeen(context))
        RaceControlLayoutStore.markTutorialSeen(context)
        assertTrue(RaceControlLayoutStore.tutorialSeen(context))
        RaceControlLayoutStore.resetTutorial(context)
        assertFalse(RaceControlLayoutStore.tutorialSeen(context))
    }
}
