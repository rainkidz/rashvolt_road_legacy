package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.TrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TimeAttackRecordStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clearPrefs() {
        context.getSharedPreferences(TimeAttackRecordStore.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun only_a_faster_finish_replaces_the_best_time() {
        assertTrue(TimeAttackRecordStore.record(context, TrackTheme.ALPINE_VALLEY, 50.0f))
        assertFalse(TimeAttackRecordStore.record(context, TrackTheme.ALPINE_VALLEY, 55.0f))
        assertEquals(50.0f, TimeAttackRecordStore.load(context, TrackTheme.ALPINE_VALLEY)!!, 0.001f)

        assertTrue(TimeAttackRecordStore.record(context, TrackTheme.ALPINE_VALLEY, 41.5f))
        assertEquals(41.5f, TimeAttackRecordStore.load(context, TrackTheme.ALPINE_VALLEY)!!, 0.001f)
    }

    @Test
    fun best_times_are_scoped_per_theme() {
        TimeAttackRecordStore.record(context, TrackTheme.ALPINE_VALLEY, 50.0f)
        TimeAttackRecordStore.record(context, TrackTheme.NEON_TOKYO, 62.0f)

        assertEquals(50.0f, TimeAttackRecordStore.load(context, TrackTheme.ALPINE_VALLEY)!!, 0.001f)
        assertEquals(62.0f, TimeAttackRecordStore.load(context, TrackTheme.NEON_TOKYO)!!, 0.001f)
        assertNull(TimeAttackRecordStore.load(context, TrackTheme.PACIFIC_COAST))
    }
}
