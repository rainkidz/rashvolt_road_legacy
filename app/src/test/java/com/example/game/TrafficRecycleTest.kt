package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficRecycleTest : RoboEngineTest() {
    @Test
    fun same_direction_car_behind_player_is_recycled_ahead() {
        val engine = newEngine()
        engine.skipCountdown()
        val car = engine.traffic.first { !it.isOncoming }
        car.z = engine.playerBiker.z - 700f
        car.x = car.homeLaneX
        car.isCrashed = false
        car.brakeStopTimer = 0f
        val baseSpeed = car.baseSpeed

        engine.advance(1f / 60f)

        assertTrue("must respawn well ahead of player", car.z > engine.playerBiker.z + 3000f)
        assertEquals(car.homeLaneX, car.x, 0.001f)
        assertEquals(baseSpeed, car.speed, 0.001f)
        assertTrue(car.speed > 0f)
    }

    @Test
    fun oncoming_car_behind_player_is_still_recycled_ahead() {
        val engine = newEngine()
        engine.skipCountdown()
        val car = engine.traffic.first { it.isOncoming }
        car.z = engine.playerBiker.z - 700f
        car.isCrashed = false
        car.brakeStopTimer = 0f

        engine.advance(1f / 60f)

        assertTrue(car.z > engine.playerBiker.z + 3000f)
        assertTrue(car.speed < 0f)
    }
}
