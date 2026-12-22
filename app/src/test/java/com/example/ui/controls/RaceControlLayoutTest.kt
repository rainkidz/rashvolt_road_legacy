package com.example.ui.controls

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RaceControlLayoutTest {
    // Reference playfields above the dashboard: portrait phone and landscape phone.
    private val portrait = 411f to 588f
    private val landscape = 872f to 246f

    private fun container(isLandscape: Boolean) = if (isLandscape) landscape else portrait

    @Test
    fun defaults_keep_every_button_inside_the_playfield() {
        for (isLandscape in listOf(false, true)) {
            val (w, h) = container(isLandscape)
            RaceControlLayout.defaultPositions(isLandscape).forEach { (control, pos) ->
                val radius = RaceControlLayout.sizeDp(control, isLandscape) / 2f
                assertTrue("$control left edge", pos.x * w >= radius - 0.01f)
                assertTrue("$control right edge", pos.x * w <= w - radius + 0.01f)
                assertTrue("$control top edge", pos.y * h >= radius - 0.01f)
                assertTrue("$control bottom edge", pos.y * h <= h - radius + 0.01f)
            }
        }
    }

    @Test
    fun default_buttons_do_not_overlap() {
        for (isLandscape in listOf(false, true)) {
            val (w, h) = container(isLandscape)
            val positions = RaceControlLayout.defaultPositions(isLandscape)
            val controls = RaceControl.entries
            for (i in controls.indices) {
                for (j in i + 1 until controls.size) {
                    val a = controls[i]
                    val b = controls[j]
                    val pa = positions.getValue(a)
                    val pb = positions.getValue(b)
                    val distance = hypot((pa.x - pb.x) * w, (pa.y - pb.y) * h)
                    val minDistance =
                        (RaceControlLayout.sizeDp(a, isLandscape) + RaceControlLayout.sizeDp(b, isLandscape)) / 2f
                    assertTrue(
                        "$a and $b overlap: distance=$distance min=$minDistance landscape=$isLandscape",
                        distance >= minDistance
                    )
                }
            }
        }
    }

    @Test
    fun defaults_match_thumb_ergonomics() {
        for (isLandscape in listOf(false, true)) {
            val p = RaceControlLayout.defaultPositions(isLandscape)
            assertTrue("the analog pad belongs to the left thumb", p.getValue(RaceControl.STEER_PAD).x < 0.5f)
            listOf(RaceControl.GAS, RaceControl.NITRO, RaceControl.PUNCH, RaceControl.KICK).forEach {
                assertTrue("$it belongs to the right thumb", p.getValue(it).x > 0.5f)
            }
            assertTrue("punch sits above gas", p.getValue(RaceControl.PUNCH).y < p.getValue(RaceControl.GAS).y)
            assertTrue("kick sits above gas", p.getValue(RaceControl.KICK).y < p.getValue(RaceControl.GAS).y)
            assertTrue("nitro sits beside gas toward the centre", p.getValue(RaceControl.NITRO).x < p.getValue(RaceControl.GAS).x)
        }
    }

    @Test
    fun analog_pad_is_the_big_control() {
        for (isLandscape in listOf(false, true)) {
            val pad = RaceControlLayout.sizeDp(RaceControl.STEER_PAD, isLandscape)
            assertTrue("pad=$pad", pad >= 140f)
            listOf(RaceControl.GAS, RaceControl.NITRO, RaceControl.PUNCH, RaceControl.KICK).forEach {
                assertTrue("pad must dwarf $it", pad >= RaceControlLayout.sizeDp(it, isLandscape) * 1.4f)
            }
        }
    }

    @Test
    fun drag_clamps_button_inside_the_touch_area() {
        val clamped = RaceControlLayout.clamp(ControlPos(-1f, 2f), halfWidthFraction = 0.1f, halfHeightFraction = 0.2f)
        assertEquals(0.1f, clamped.x, 0.0001f)
        assertEquals(0.8f, clamped.y, 0.0001f)

        val centred = RaceControlLayout.clamp(ControlPos(0.4f, 0.5f), halfWidthFraction = 0.1f, halfHeightFraction = 0.2f)
        assertEquals(0.4f, centred.x, 0.0001f)
        assertEquals(0.5f, centred.y, 0.0001f)
    }

    @Test
    fun saved_position_is_clamped_inside_a_narrow_safe_playfield() {
        val widthPx = 520f * 3f
        val heightPx = 200f * 3f
        val clamped = RaceControlLayout.clampToPlayfield(
            RaceControl.KICK,
            ControlPos(1f, 1f),
            isLandscape = true,
            widthPx = widthPx,
            heightPx = heightPx,
            density = 3f
        )
        val radiusPx = RaceControlLayout.sizeDp(RaceControl.KICK, isLandscape = true) / 2f * 3f
        assertEquals((widthPx - radiusPx) / widthPx, clamped.x, 0.0001f)
        assertEquals((heightPx - radiusPx) / heightPx, clamped.y, 0.0001f)
    }
}
