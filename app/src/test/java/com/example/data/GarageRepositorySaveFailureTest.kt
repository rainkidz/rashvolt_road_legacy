package com.example.data

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GarageRepositorySaveFailureTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun profileEntity() = PlayerProfileEntity(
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
        gearboxLevel = 1
    )

    @Test
    fun failed_write_reverts_to_database_and_emits_ui_error() {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking { db.garageDao().insertProfile(profileEntity()) }
        val failingDao = object : GarageDao by db.garageDao() {
            override suspend fun insertProfile(profile: PlayerProfileEntity) {
                throw IllegalStateException("disk full")
            }
        }
        val repository = GarageRepository(context, db, failingDao)

        repository.toggleCrtFilter()
        assertFalse(repository.profile.value.crtFilterEnabled)

        awaitUntil { repository.profile.value.crtFilterEnabled }
        val message = runBlocking { repository.saveErrors.first() }

        assertTrue(message.contains("Gagal menyimpan"))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertNull(ShadowToast.getTextOfLatestToast())
    }

    private fun awaitUntil(timeoutMs: Long = 2_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(20)
        }
        assertTrue("condition not met within $timeoutMs ms", condition())
    }
}
