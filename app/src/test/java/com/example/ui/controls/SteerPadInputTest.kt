package com.example.ui.controls

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SteerPadInputTest {
    private val radius = 100f

    @Test
    fun dead_zone_keeps_the_bars_straight() {
        assertEquals(0f, SteerPad.read(5f, 0f, radius, brakeLatched = false).steer, 0f)
        assertEquals(0f, SteerPad.read(-5f, 0f, radius, brakeLatched = false).steer, 0f)
    }

    @Test
    fun steering_is_analog_and_saturates_both_ways() {
        assertEquals(-1f, SteerPad.read(-radius, 0f, radius, brakeLatched = false).steer, 0.0001f)
        assertEquals(1f, SteerPad.read(radius, 0f, radius, brakeLatched = false).steer, 0.0001f)
        assertEquals(1f, SteerPad.read(3f * radius, 0f, radius, brakeLatched = false).steer, 0.0001f)
        assertEquals(-1f, SteerPad.read(-3f * radius, 0f, radius, brakeLatched = false).steer, 0.0001f)
    }

    @Test
    fun partial_throw_gives_partial_lock_monotonically() {
        val quarter = SteerPad.read(25f, 0f, radius, brakeLatched = false).steer
        val half = SteerPad.read(50f, 0f, radius, brakeLatched = false).steer
        val full = SteerPad.read(100f, 0f, radius, brakeLatched = false).steer
        assertTrue("quarter=$quarter", quarter in 0.01f..0.2f)
        assertTrue("half=$half", half in 0.25f..0.4f)
        assertTrue(quarter < half && half < full)
    }

    @Test
    fun pulling_down_brakes_with_hysteresis() {
        assertFalse(SteerPad.read(0f, 40f, radius, brakeLatched = false).brake)
        assertTrue(SteerPad.read(0f, 46f, radius, brakeLatched = false).brake)
        assertTrue(SteerPad.read(0f, 40f, radius, brakeLatched = true).brake)
        assertFalse(SteerPad.read(0f, 34f, radius, brakeLatched = true).brake)
        assertFalse(SteerPad.read(0f, 0f, radius, brakeLatched = true).brake)
        assertFalse(SteerPad.read(0f, -80f, radius, brakeLatched = false).brake)
    }

    @Test
    fun diagonal_pull_steers_and_brakes_together() {
        val input = SteerPad.read(-90f, 90f, radius, brakeLatched = false)
        assertTrue("steer=${input.steer}", input.steer < -0.8f)
        assertTrue(input.brake)
        assertEquals(0f, SteerPad.read(0f, 90f, radius, brakeLatched = false).steer, 0f)
    }
}
