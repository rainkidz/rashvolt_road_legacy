package com.example.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DriftTest : RoboEngineTest() {
    private data class DriftRun(val dx: Float, val speedLoss: Float, val driftAmount: Float)

    private fun run(steer: Float, brake: Boolean): DriftRun {
        val engine = newEngine()
        engine.skipCountdown()
        val seg = engine.segments.filter { it.puddles.isEmpty() }.minBy { abs(it.curve) }
        val p = engine.playerBiker
        p.z = seg.worldZ + 10f
        p.x = 0f
        p.speed = 150f
        engine.steerInput = steer
        engine.throttleInput = true
        engine.brakeInput = brake
        val beforeX = p.x
        val beforeSpeed = p.speed
        engine.advance(0.25f)
        return DriftRun(p.x - beforeX, beforeSpeed - p.speed, p.driftAmount)
    }

    @Test
    fun handbrake_drift_turns_tighter_and_keeps_more_speed_than_braking() {
        val steerOnly = run(steer = 1f, brake = false)
        val drift = run(steer = 1f, brake = true)
        val brakeOnly = run(steer = 0f, brake = true)

        assertTrue("drift should turn tighter than steering alone", abs(drift.dx) > abs(steerOnly.dx) * 1.2f)
        assertTrue(
            "drift should not scrub speed like a full brake (drift=${drift.speedLoss}, brake=${brakeOnly.speedLoss})",
            drift.speedLoss < brakeOnly.speedLoss * 0.6f
        )
        assertTrue("drift amount should build up while drifting", drift.driftAmount > 0.5f)
        assertEquals(0f, steerOnly.driftAmount, 0.001f)
    }
}
