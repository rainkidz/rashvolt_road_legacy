package com.example.game

import com.example.data.bikeRoster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BikeStatsTest : RoboEngineTest() {
    private val stock = bikeRoster.first()
    private val muscle = bikeRoster.first { it.id == "bike_diablo_750" }

    @Test
    fun stock_bike_sets_player_top_speed() {
        val engine = newEngine(profile = testProfile(bikeId = stock.id, engineLv = 1))
        assertEquals(stock.baseTopSpeed + 15f, engine.playerBiker.maxSpeed, 0.001f)
    }

    @Test
    fun stock_bike_sets_player_acceleration() {
        val engine = newEngine(profile = testProfile(bikeId = stock.id, engineLv = 1, gearboxLv = 1))
        assertEquals(stock.baseAccel + 6f + 9f, engine.playerBiker.accel, 0.001f)
    }

    @Test
    fun top_bike_is_faster_than_stock() {
        val stockEngine = newEngine(profile = testProfile(bikeId = stock.id))
        val topEngine = newEngine(profile = testProfile(bikeId = "bike_corsair_1000"))
        assertTrue(topEngine.playerBiker.maxSpeed > stockEngine.playerBiker.maxSpeed)
    }

    @Test
    fun armor_increases_bike_health() {
        val stockEngine = newEngine(profile = testProfile(bikeId = stock.id, armorLv = 1))
        val muscleEngine = newEngine(profile = testProfile(bikeId = muscle.id, armorLv = 1))
        assertEquals(100f + 15f + (muscle.baseArmor - 70f), muscleEngine.playerBiker.maxBikeHealth, 0.001f)
        assertTrue(muscleEngine.playerBiker.maxBikeHealth > stockEngine.playerBiker.maxBikeHealth)
    }
}
