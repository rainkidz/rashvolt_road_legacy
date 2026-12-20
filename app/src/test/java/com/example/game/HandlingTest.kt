package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HandlingTest : RoboEngineTest() {
    @Test
    fun nitro_blocked_below_85_percent() {
        val engine = newEngine()
        engine.skipCountdown()
        val p = engine.playerBiker
        p.speed = p.maxSpeed * 0.5f
        p.nitroFuel = 100f
        engine.throttleInput = true
        engine.nitroInput = true

        engine.advance(1f / 60f)

        assertFalse(p.isNitroActive)
        assertEquals(100f, p.nitroFuel, 0.001f)
    }

    @Test
    fun nitro_allowed_above_85_percent() {
        val engine = newEngine()
        engine.skipCountdown()
        val p = engine.playerBiker
        p.speed = p.maxSpeed * 0.9f
        p.nitroFuel = 100f
        engine.throttleInput = true
        engine.nitroInput = true

        engine.advance(1f / 60f)

        assertTrue(p.isNitroActive)
        assertTrue(p.nitroFuel < 100f)
    }

    @Test
    fun nitro_latched_between_75_and_85() {
        val engine = newEngine()
        engine.skipCountdown()
        val p = engine.playerBiker
        p.speed = p.maxSpeed * 0.9f
        p.nitroFuel = 100f
        engine.throttleInput = true
        engine.nitroInput = true
        engine.advance(1f / 60f)
        assertTrue(p.isNitroActive)

        p.speed = p.maxSpeed * 0.8f
        engine.advance(1f / 60f)

        assertTrue("nitro should stay latched above 75%", p.isNitroActive)
    }

    @Test
    fun puddle_reduces_steering_delta() {
        val probe = newEngine()
        val seg = probe.segments.filter { it.puddles.isNotEmpty() }.minBy { kotlin.math.abs(it.curve) }
        val puddle = seg.puddles.first()
        val wetX = puddle.offsetX
        val dryX = (wetX + puddle.widthRatio * 0.8f + 0.3f).let { if (it > 1.0f) wetX - puddle.widthRatio * 0.8f - 0.3f else it }

        fun steerDelta(startX: Float, steer: Float): Float {
            val engine = newEngine()
            engine.skipCountdown()
            val p = engine.playerBiker
            p.z = seg.worldZ + 10f
            p.x = startX
            p.speed = 150f
            engine.steerInput = steer
            val before = p.x
            engine.advance(1f / 60f)
            return p.x - before
        }

        // Difference between +steer and -steer cancels the constant curve push.
        val wetDelta = steerDelta(wetX, 1f) - steerDelta(wetX, -1f)
        val dryDelta = steerDelta(dryX, 1f) - steerDelta(dryX, -1f)

        assertTrue("dry steering should move right: $dryDelta", dryDelta > 0f)
        assertTrue("puddle must reduce steering delta (wet=$wetDelta dry=$dryDelta)", wetDelta < dryDelta)
    }
}
