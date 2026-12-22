package com.example.game

import com.example.model.CombatAction
import com.example.model.CrossingObstacle
import com.example.model.CrossingObstacleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
        assertEquals(100f - 5f, p.bikeHealth, 0.01f)
        assertNotEquals(CombatAction.WIPEOUT, p.combatAction)
        assertNotEquals(CombatAction.REMOUNTING, p.combatAction)
        assertTrue("bike should hop, airborneVelY=${p.airborneVelY}", p.airborneVelY > 0f)
        assertTrue("pedestrian should start falling", obs.fallProgress > 0f)

        val xAtHit = obs.x
        engine.advance(0.25f)
        assertEquals(1f, obs.fallProgress, 0.0001f)
        assertEquals("fallen pedestrian stays put", xAtHit, obs.x, 0.0001f)
        assertNotEquals(CombatAction.WIPEOUT, p.combatAction)
        assertTrue("bike should lift off, airborneHeight=${p.airborneHeight}", p.airborneHeight > 0.1f)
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
        assertEquals(100f - 12f - 28f, p.bikeHealth, 0.01f)
        assertEquals(0f, obs.fallProgress, 0.001f)
    }
}
