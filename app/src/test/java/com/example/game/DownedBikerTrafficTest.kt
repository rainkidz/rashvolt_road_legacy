package com.example.game

import com.example.model.CombatAction
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

class DownedBikerTrafficTest : RoboEngineTest() {
    @Test
    fun oncoming_car_stops_for_player_wiped_out_in_right_lane() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        engine.traffic.forEach { it.z = 900_000f }
        engine.opponentBikers.forEach { it.z = 0f }
        val p = engine.playerBiker
        p.z = 5000f
        p.x = 0.52f
        engine.triggerWipeout(p, isPlayer = true, reason = "TEST", impactX = 0.52f, attackerName = "TEST")
        p.speed = 0f
        assertTrue("expected WIPEOUT, was ${p.combatAction}", p.combatAction == CombatAction.WIPEOUT)

        val car = engine.traffic.first { it.isOncoming }
        car.z = p.z + 400f
        car.x = car.homeLaneX
        car.targetLaneX = car.homeLaneX
        car.speed = -100f
        car.brakeStopTimer = 0f
        car.hazardTimer = 0f
        car.isCrashed = false

        repeat(120) { engine.update(1f / 60f) }

        assertTrue("oncoming car must not pass through downed player, gap=${car.z - p.z}", car.z - p.z > 45f)
        assertTrue("oncoming car must stop, speed=${car.speed} gap=${car.z - p.z}", abs(car.speed) < 6f)
    }

    @Test
    fun same_direction_car_stops_for_downed_rival_in_its_lane() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        engine.traffic.forEach { it.z = 900_000f }
        val p = engine.playerBiker
        p.z = 5000f
        p.x = 1.2f
        p.speed = 0f
        val downed = engine.opponentBikers.first { !it.isPolice }
        val car = engine.traffic.first { !it.isOncoming }
        downed.z = 5000f
        downed.x = car.homeLaneX
        engine.triggerWipeout(downed, isPlayer = false, reason = "TEST", impactX = car.homeLaneX, attackerName = "TEST")
        downed.speed = 0f
        engine.opponentBikers.forEach { if (it !== downed) it.z = 0f }

        car.z = downed.z - 400f
        car.x = car.homeLaneX
        car.targetLaneX = car.homeLaneX
        car.speed = 100f
        car.brakeStopTimer = 0f
        car.hazardTimer = 0f
        car.isCrashed = false

        repeat(120) { engine.update(1f / 60f) }

        assertTrue("car must not pass through downed rival, gap=${downed.z - car.z}", downed.z - car.z > 45f)
        assertTrue("car must stop, speed=${car.speed}", abs(car.speed) < 6f)
    }
}
