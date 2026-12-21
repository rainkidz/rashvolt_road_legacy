package com.example.game

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.GarageRepository
import com.example.data.PlayerProfileEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileNameTest {
    private fun seed(context: Context, name: String) {
        runBlocking {
            AppDatabase.getDatabase(context).garageDao().insertProfile(
                PlayerProfileEntity(
                    playerName = name,
                    cash = 500,
                    careerWins = 0,
                    careerKOs = 0,
                    selectedBikeId = "bike_rat_250",
                    selectedWeapon = "FISTS",
                    engineLevel = 1,
                    handlingLevel = 1,
                    armorLevel = 1,
                    nitroLevel = 1,
                    crtFilterEnabled = true
                )
            )
        }
    }

    private fun awaitName(repo: GarageRepository, name: String) {
        val deadline = System.currentTimeMillis() + 5_000
        while (repo.profile.value.playerName != name && System.currentTimeMillis() < deadline) {
            Thread.sleep(20)
        }
        assertEquals(name, repo.profile.value.playerName)
    }

    @Test
    fun savePlayerName_updates_profile_and_trims() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        seed(context, "SEEDED")
        val repo = GarageRepository(context)
        awaitName(repo, "SEEDED")

        repo.savePlayerName("  BADASS RIDER  ")
        assertEquals("BADASS RIDER", repo.profile.value.playerName)

        repo.savePlayerName("12345678901234567890")
        assertEquals("1234567890123456", repo.profile.value.playerName)
    }

    @Test
    fun savePlayerName_rejects_blank() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        seed(context, "SEEDED")
        val repo = GarageRepository(context)
        awaitName(repo, "SEEDED")

        repo.savePlayerName("   ")

        assertEquals("SEEDED", repo.profile.value.playerName)
    }
}
