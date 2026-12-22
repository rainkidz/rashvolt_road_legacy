package com.example.game

import com.example.model.CombatAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemountTest : RoboEngineTest() {
    private fun RoadRashGameEngine.startRemounting(): Float {
        val p = playerBiker
        p.combatAction = CombatAction.REMOUNTING
        p.combatDuration = 0.95f
        p.combatTimer = 0.95f
        p.speed = 60f
        p.x = 0f
        p.nitroFuel = 100f
        throttleInput = true
        steerInput = 1f
        nitroInput = true
        return p.speed
    }

    @Test
    fun remounting_ignores_throttle_steer_and_nitro() {
        val engine = newEngine()
        engine.skipCountdown()
        val startSpeed = engine.startRemounting()
        val startX = engine.playerBiker.x
        val startFuel = engine.playerBiker.nitroFuel

        engine.advance(0.5f)

        assertTrue("speed must not rise while remounting", engine.playerBiker.speed <= startSpeed)
        assertEquals("steering must be locked while remounting", startX, engine.playerBiker.x, 0.0001f)
        assertFalse(engine.playerBiker.isNitroActive)
        assertTrue(engine.playerBiker.nitroFuel >= startFuel)
    }

    @Test
    fun throttle_works_again_once_remount_finishes() {
        val engine = newEngine()
        engine.skipCountdown()
        engine.startRemounting()
        engine.advance(1.0f)
        assertEquals(CombatAction.NONE, engine.playerBiker.combatAction)
        val speedBefore = engine.playerBiker.speed
        val xBefore = engine.playerBiker.x

        engine.advance(0.5f)

        assertTrue("throttle should accelerate after remount", engine.playerBiker.speed > speedBefore)
        assertTrue("steering should work after remount", engine.playerBiker.x > xBefore)
    }
}
