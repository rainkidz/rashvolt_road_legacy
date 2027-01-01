package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.model.TrackTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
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
    private lateinit var db: AppDatabase
    private lateinit var store: TimeAttackRecordStore

    @Before
    fun setUp() {
        context.getSharedPreferences(TimeAttackRecordStore.LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        store = TimeAttackRecordStore(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun only_a_faster_finish_replaces_the_best_time() = runBlocking {
        assertTrue(store.record(TrackTheme.ALPINE_VALLEY, 50.0f))
        assertFalse(store.record(TrackTheme.ALPINE_VALLEY, 55.0f))
        assertEquals(50.0f, store.load(TrackTheme.ALPINE_VALLEY)!!, 0.001f)

        assertTrue(store.record(TrackTheme.ALPINE_VALLEY, 41.5f))
        assertEquals(41.5f, store.load(TrackTheme.ALPINE_VALLEY)!!, 0.001f)
    }

    @Test
    fun best_times_are_scoped_per_theme() = runBlocking {
        store.record(TrackTheme.ALPINE_VALLEY, 50.0f)
        store.record(TrackTheme.NEON_TOKYO, 62.0f)

        assertEquals(50.0f, store.load(TrackTheme.ALPINE_VALLEY)!!, 0.001f)
        assertEquals(62.0f, store.load(TrackTheme.NEON_TOKYO)!!, 0.001f)
        assertNull(store.load(TrackTheme.PACIFIC_COAST))
    }

    @Test
    fun leaderboard_keeps_the_three_fastest_runs() = runBlocking {
        store.record(TrackTheme.ALPINE_VALLEY, 50.0f)
        store.record(TrackTheme.ALPINE_VALLEY, 41.0f)
        store.record(TrackTheme.ALPINE_VALLEY, 47.0f)
        store.record(TrackTheme.ALPINE_VALLEY, 44.0f)
        store.record(TrackTheme.ALPINE_VALLEY, 60.0f)

        assertEquals(listOf(41.0f, 44.0f, 47.0f), store.topTimes(TrackTheme.ALPINE_VALLEY).first())
    }

    @Test
    fun legacy_prefs_best_is_migrated_once_and_kept() = runBlocking {
        context.getSharedPreferences(TimeAttackRecordStore.LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat("best_${TrackTheme.ALPINE_VALLEY.name}", 39.5f)
            .commit()

        store.migrateLegacy()
        store.migrateLegacy()

        assertEquals(39.5f, store.load(TrackTheme.ALPINE_VALLEY)!!, 0.001f)
        assertEquals(listOf(39.5f), store.topTimes(TrackTheme.ALPINE_VALLEY).first())
    }
}
