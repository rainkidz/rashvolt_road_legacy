package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun resetDatabaseSingleton() {
        val field = AppDatabase::class.java.getDeclaredField("INSTANCE")
        field.isAccessible = true
        (field.get(null) as? AppDatabase)?.close()
        field.set(null, null)
    }

    @Test
    fun migration_from_v1_keeps_the_player_profile() {
        resetDatabaseSingleton()
        val file = context.getDatabasePath("road_rash_database")
        file.parentFile?.mkdirs()
        file.delete()
        val legacy = SQLiteDatabase.openOrCreateDatabase(file, null)
        legacy.execSQL(
            """
            CREATE TABLE player_profile (
                id INTEGER NOT NULL PRIMARY KEY,
                playerName TEXT NOT NULL,
                cash INTEGER NOT NULL,
                careerWins INTEGER NOT NULL,
                careerKOs INTEGER NOT NULL,
                selectedBikeId TEXT NOT NULL,
                selectedWeapon TEXT NOT NULL,
                engineLevel INTEGER NOT NULL,
                handlingLevel INTEGER NOT NULL,
                armorLevel INTEGER NOT NULL,
                nitroLevel INTEGER NOT NULL,
                crtFilterEnabled INTEGER NOT NULL
            )
            """.trimIndent()
        )
        legacy.execSQL("CREATE TABLE bike_unlocks (bikeId TEXT NOT NULL PRIMARY KEY, unlocked INTEGER NOT NULL)")
        legacy.execSQL("CREATE TABLE weapon_unlocks (weaponName TEXT NOT NULL PRIMARY KEY, unlocked INTEGER NOT NULL)")
        legacy.execSQL(
            """
            INSERT INTO player_profile
            (id, playerName, cash, careerWins, careerKOs, selectedBikeId, selectedWeapon,
             engineLevel, handlingLevel, armorLevel, nitroLevel, crtFilterEnabled)
            VALUES (1, 'LEGACY RIDER', 777, 2, 9, 'bike_rat_250', 'FISTS', 2, 3, 4, 5, 1)
            """.trimIndent()
        )
        legacy.version = 1
        legacy.close()

        val entity = runBlocking {
            AppDatabase.getDatabase(context).garageDao().getProfile().first()
        }

        assertNotNull(entity)
        assertEquals("LEGACY RIDER", entity!!.playerName)
        assertEquals(777, entity.cash)
        assertEquals(1, entity.tireGripLevel)
        assertEquals(1, entity.gearboxLevel)
        assertEquals(0, entity.unlockedThemeOrdinal)
        assertNull(runBlocking { AppDatabase.getDatabase(context).timeAttackDao().bestOnce("ALPINE_VALLEY") })
    }
}
