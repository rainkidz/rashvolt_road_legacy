package com.example.game

import com.example.model.CombatAction
import com.example.model.CrossingObstacle
import com.example.model.CrossingObstacleType
import com.example.model.TrafficVehicle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class CrossingObstacleTest : RoboEngineTest() {
    private fun hitObstacle(
        type: CrossingObstacleType,
        speed: Float = 60f
    ): Pair<RoadRashGameEngine, CrossingObstacle> {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        val p = engine.playerBiker
        p.speed = speed
        p.health = 100f
        p.bikeHealth = 100f
        p.x = 0f
        val obs = CrossingObstacle(
            id = 0,
            type = type,
            x = 0f,
            z = p.z + 10f,
            dirX = 1f,
            speedX = 0.36f
        )
        engine.crossingObstacles.add(obs)
        engine.update(1f / 60f)
        return engine to obs
    }

    @Test
    fun pedestrian_is_a_light_bump_bike_hops_and_pedestrian_falls() {
        val (engine, obs) = hitObstacle(CrossingObstacleType.PEDESTRIAN)
        val p = engine.playerBiker

        assertTrue(obs.hit)
        assertEquals(100f - 4f, p.health, 0.01f)
        assertEquals(100f - 1.5f, p.bikeHealth, 0.01f)
        assertNotEquals(CombatAction.WIPEOUT, p.combatAction)
        assertNotEquals(CombatAction.REMOUNTING, p.combatAction)
        assertTrue("bike should hop, airborneVelY=${p.airborneVelY}", p.airborneVelY > 0f)
        assertTrue("pedestrian should start falling", obs.fallProgress > 0f)
        assertTrue("pedestrian should be flung", obs.flingVelY > 0f)

        val xAtHit = obs.x
        engine.advance(0.25f)
        assertEquals(1f, obs.fallProgress, 0.0001f)
        assertEquals("fallen pedestrian stays put", xAtHit, obs.x, 0.0001f)
        assertNotEquals(CombatAction.WIPEOUT, p.combatAction)
        assertTrue("bike should lift off, airborneHeight=${p.airborneHeight}", p.airborneHeight > 0.1f)
    }

    @Test
    fun flung_pedestrian_rises_then_lands_flat() {
        val (engine, obs) = hitObstacle(CrossingObstacleType.PEDESTRIAN, speed = 10f)

        var peak = 0f
        repeat(40) {
            engine.update(1f / 60f)
            peak = maxOf(peak, obs.flingHeight)
        }
        assertTrue("peak fling height=$peak", peak > 0.1f)
        assertEquals(0f, obs.flingHeight, 0.0001f)
        assertEquals(1f, obs.fallProgress, 0.0001f)
    }

    @Test
    fun pedestrian_hop_matches_original_road_rash_speed_scaled_arc() {
        val (engine, _) = hitObstacle(CrossingObstacleType.PEDESTRIAN, speed = 200f)
        val p = engine.playerBiker

        assertEquals(1.69f, p.airborneHeight, 0.001f)
        assertEquals(0.162f * p.speed.coerceAtMost(250f), p.airborneVelY, 0.05f)
        assertEquals(117.5f, p.airborneGravity, 0.01f)

        var peak = p.airborneHeight
        repeat(30) {
            engine.update(1f / 60f)
            peak = maxOf(peak, p.airborneHeight)
        }
        assertTrue("peak should clear a pedestrian, peak=$peak", peak in 5.5f..7.2f)

        engine.advance(0.65f - 30f / 60f)
        assertEquals("hop should land by ~0.6s", 0f, p.airborneHeight, 0.001f)
        assertEquals(6.8f, p.airborneGravity, 0.001f)
    }

    @Test
    fun pedestrian_hop_velocity_caps_at_original_top_speed() {
        val (engine, _) = hitObstacle(CrossingObstacleType.PEDESTRIAN, speed = 350f)
        val p = engine.playerBiker

        assertEquals(40.5f, p.airborneVelY, 0.05f)
    }

    @Test
    fun slow_pedestrian_hit_does_not_hop() {
        val (engine, obs) = hitObstacle(CrossingObstacleType.PEDESTRIAN, speed = 10f)
        val p = engine.playerBiker

        assertTrue(obs.hit)
        assertEquals(100f - 4f, p.health, 0.01f)
        assertEquals(0f, p.airborneHeight, 0.001f)
        assertEquals(0f, p.airborneVelY, 0.001f)
    }

    @Test
    fun deer_hit_still_wipes_out_with_reduced_bike_damage() {
        val (engine, obs) = hitObstacle(CrossingObstacleType.DEER)
        val p = engine.playerBiker

        assertTrue(obs.hit)
        assertEquals(CombatAction.WIPEOUT, p.combatAction)
        assertEquals(100f - 10f, p.bikeHealth, 0.01f)
        assertTrue("deer should topple", obs.fallProgress > 0f)
        assertTrue("deer should launch with hit physics", obs.flingVelY > 0f && abs(obs.flingVelZ) > 0f)
        engine.advance(0.25f)
        assertEquals("dead deer lies flat", 1f, obs.fallProgress, 0.0001f)
    }

    private fun placeRivalAtCrossing(type: CrossingObstacleType): Pair<RoadRashGameEngine, Pair<com.example.model.Biker, CrossingObstacle>> {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        engine.traffic.forEach { it.z = 900_000f }
        val p = engine.playerBiker
        p.x = 2f
        val op = engine.opponentBikers.first { !it.isPolice }
        engine.opponentBikers.forEach { if (it !== op) it.z = p.z - 5000f }
        op.z = p.z + 40f
        op.x = 0f
        op.speed = 100f
        op.combatAction = CombatAction.NONE
        val obs = CrossingObstacle(
            id = 0,
            type = type,
            x = 0f,
            z = op.z + 2f,
            dirX = 1f,
            speedX = 0f
        )
        engine.crossingObstacles.add(obs)
        engine.update(1f / 60f)
        return engine to (op to obs)
    }

    @Test
    fun rival_bike_hitting_deer_falls_with_it() {
        val (_, pair) = placeRivalAtCrossing(CrossingObstacleType.DEER)
        val (op, obs) = pair

        assertTrue(obs.hit)
        assertEquals(CombatAction.WIPEOUT, op.combatAction)
        assertTrue("deer should topple", obs.fallProgress > 0f)
        assertTrue("deer hit by rival bike should launch", obs.flingVelY > 0f)
    }

    @Test
    fun rival_bike_hops_over_pedestrian_and_pedestrian_is_flung() {
        val (_, pair) = placeRivalAtCrossing(CrossingObstacleType.PEDESTRIAN)
        val (op, obs) = pair

        assertTrue(obs.hit)
        assertNotEquals(CombatAction.WIPEOUT, op.combatAction)
        assertTrue("rival bike should hop, airborneVelY=${op.airborneVelY}", op.airborneVelY > 0f)
        assertTrue("pedestrian should be flung", obs.flingVelY > 0f)
    }

    private fun carHitsCrossing(type: CrossingObstacleType): Pair<TrafficVehicle, CrossingObstacle> {
        val engine = newEngine()
        engine.skipCountdown()
        engine.crossingObstacles.clear()
        val p = engine.playerBiker
        p.x = 2f
        val car = engine.traffic.first { !it.isCrashed && !it.isOncoming }
        engine.traffic.forEach { if (it !== car) it.z = 900_000f }
        car.z = p.z + 60f
        car.x = 0.25f
        car.speed = abs(car.baseSpeed).coerceAtLeast(30f)
        car.brakeStopTimer = 0f
        car.hazardTimer = 0f
        val obs = CrossingObstacle(
            id = 0,
            type = type,
            x = 0.25f,
            z = car.z,
            dirX = 1f,
            speedX = 0f
        )
        engine.crossingObstacles.add(obs)
        engine.update(1f / 60f)
        return car to obs
    }

    @Test
    fun car_hitting_deer_stops_permanently_with_hazards() {
        val (car, obs) = carHitsCrossing(CrossingObstacleType.DEER)

        assertTrue(obs.hit)
        assertTrue("car must stay stopped, timer=${car.brakeStopTimer}", car.brakeStopTimer > 100f)
        assertTrue("hazard lights must blink, timer=${car.hazardTimer}", car.hazardTimer > 100f)
        assertTrue("deer should topple", obs.fallProgress > 0f)
        assertTrue("deer hit by car should launch with 3D momentum", obs.flingVelY > 0f && abs(obs.flingVelZ) > 0f)
    }

    @Test
    fun car_hitting_pedestrian_stops_with_hazards_and_flings_them() {
        val (car, obs) = carHitsCrossing(CrossingObstacleType.PEDESTRIAN)

        assertTrue(obs.hit)
        assertTrue("car must stay stopped, timer=${car.brakeStopTimer}", car.brakeStopTimer > 100f)
        assertTrue("hazard lights must blink, timer=${car.hazardTimer}", car.hazardTimer > 100f)
        assertTrue("pedestrian should be flung", obs.flingVelY > 0f && abs(obs.flingVelZ) > 0f)
    }

    @Test
    fun jumping_over_puddle_triggers_zero_water_splash() {
        val engine = newEngine()
        engine.skipCountdown()
        val p = engine.playerBiker
        val segWithPuddle = engine.segments.firstOrNull { it.puddles.isNotEmpty() }
            ?: return
        val puddle = segWithPuddle.puddles.first()
        p.z = segWithPuddle.worldZ
        p.x = puddle.offsetX
        p.speed = 160f
        p.airborneHeight = 1.2f
        p.airborneVelY = 1.5f
        p.inPuddleTimer = 0f
        p.inPuddleSpray = 0f

        engine.update(1f / 60f)

        assertEquals("airborne bike must not trigger puddle timer", 0f, p.inPuddleTimer, 0.0001f)
        assertEquals("airborne bike must not trigger puddle spray", 0f, p.inPuddleSpray, 0.0001f)
    }
}
