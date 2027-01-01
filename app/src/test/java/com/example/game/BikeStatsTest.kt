package com.example.game

import com.example.data.GarageRepository
import com.example.data.bikeRoster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BikeStatsTest : RoboEngineTest() {
    private val stock = bikeRoster.first()
    private val muscle = bikeRoster.first { it.id == "bike_diablo_750" }

    @Test
    fun stock_bike_sets_player_top_speed() {
        val profile = testProfile(bikeId = stock.id, engineLv = 1)
        val engine = newEngine(profile = profile)
        assertEquals(GarageRepository.effectiveTopSpeed(stock, profile), engine.playerBiker.maxSpeed, 0.001f)
    }

    @Test
    fun stock_bike_sets_player_acceleration() {
        val profile = testProfile(bikeId = stock.id, engineLv = 1, gearboxLv = 1)
        val engine = newEngine(profile = profile)
        assertEquals(GarageRepository.effectiveAccel(stock, profile), engine.playerBiker.accel, 0.001f)
    }

    @Test
    fun top_bike_is_faster_than_stock() {
        val stockEngine = newEngine(profile = testProfile(bikeId = stock.id))
        val topEngine = newEngine(profile = testProfile(bikeId = "bike_corsair_1000"))
        assertTrue(topEngine.playerBiker.maxSpeed > stockEngine.playerBiker.maxSpeed)
    }

    @Test
    fun armor_increases_bike_health() {
        val stockProfile = testProfile(bikeId = stock.id, armorLv = 1)
        val muscleProfile = testProfile(bikeId = muscle.id, armorLv = 1)
        val stockEngine = newEngine(profile = stockProfile)
        val muscleEngine = newEngine(profile = muscleProfile)
        assertEquals(
            GarageRepository.effectiveBikeDurability(muscle, muscleProfile),
            muscleEngine.playerBiker.maxBikeHealth,
            0.001f
        )
        assertTrue(muscleEngine.playerBiker.maxBikeHealth > stockEngine.playerBiker.maxBikeHealth)
    }
}
