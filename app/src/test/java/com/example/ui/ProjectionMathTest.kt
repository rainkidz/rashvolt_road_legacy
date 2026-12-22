package com.example.ui

import com.example.model.CROSSING_COLLISION_HALF_Z
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectionMathTest {
    @Test
    fun crossing_depth_is_relative_to_base_segment_minus_one() {
        assertEquals(4.0f, crossingRenderSegment(6000f, 37, 150f), 0.001f)
        assertEquals(1.3333f, crossingRenderSegment(3200f, 21, 150f), 0.001f)
    }

    @Test
    fun crossing_depth_matches_camera_relative_math_plus_base_frac() {
        val segLength = 150f
        for (playerZ in listOf(5573f, 5724.7f, 5999.5f, 4750.25f)) {
            val baseSeg = (playerZ / segLength).toInt()
            val baseFrac = playerZ / segLength - baseSeg
            val expected = (6000f - playerZ) / segLength + baseFrac + 1f
            assertEquals(expected, crossingRenderSegment(6000f, baseSeg, segLength), 0.001f)
        }
    }

    @Test
    fun crossing_segment_stays_inside_projected_range_through_the_pass_by() {
        val segLength = 150f
        val drawDistance = 64
        for (playerZ in listOf(5976f, 5850f, 5700f, 5400f, 3750f)) {
            val baseSeg = (playerZ / segLength).toInt()
            val relSeg = crossingRenderSegment(6000f, baseSeg, segLength)
            assertTrue("relSeg=$relSeg playerZ=$playerZ", relSeg >= 0f && relSeg <= drawDistance)
        }
    }

    @Test
    fun crossing_stays_renderable_through_the_collision_band() {
        assertTrue(isCrossingRenderable(16.977f, 7500f))
        assertTrue(isCrossingRenderable(0.46f, 7500f))
        assertTrue(isCrossingRenderable(-10f, 7500f))
        assertTrue(isCrossingRenderable(-CROSSING_COLLISION_HALF_Z, 7500f))
        assertFalse(isCrossingRenderable(-CROSSING_COLLISION_HALF_Z - 0.01f, 7500f))
        assertFalse(isCrossingRenderable(7500.01f, 7500f))
    }

    @Test
    fun crossing_sprite_uses_player_metric_height_and_keeps_perspective() {
        val baseProjScale = 185f / 220f
        val playerSpriteScale = 1.5f
        assertEquals(
            CROSSING_SPRITE_HEIGHT * playerSpriteScale,
            crossingSpriteHeight(playerSpriteScale, baseProjScale, baseProjScale),
            0.001f
        )
        assertEquals(
            CROSSING_SPRITE_HEIGHT * playerSpriteScale * 0.5f,
            crossingSpriteHeight(playerSpriteScale, baseProjScale * 0.5f, baseProjScale),
            0.001f
        )
        // Far more readable than the old raw 128 * projScale size
        assertTrue(
            crossingSpriteHeight(playerSpriteScale, baseProjScale * 0.5f, baseProjScale) >
                128f * baseProjScale * 0.5f
        )
    }

    private fun hopApex(speedKmh: Float): Float {
        // Matches RoadRashGameEngine pedestrian hop: pop 1.69 units then ballistic arc with capped velocity.
        val velY = 0.162f * minOf(speedKmh, 250f)
        return 1.69f + (velY * velY) / (2f * 117.5f)
    }

    private fun assertHopStaysBelowHorizon(
        label: String,
        viewHeightDp: Float,
        horizonFactor: Float,
        targetMinDp: Float,
        targetMaxDp: Float,
        roadProportion: Float
    ) {
        val horizonY = viewHeightDp * horizonFactor
        val playerAnchorY = viewHeightDp - 14f
        val visibleRoadHeight = playerAnchorY - horizonY
        val targetHeight = (visibleRoadHeight * roadProportion).coerceIn(targetMinDp, targetMaxDp)
        val bikerScale = targetHeight / 166f * 0.86f
        val spriteHeight = 176f * bikerScale
        val pxPerUnit = 62f * bikerScale
        val availableLift = bikerAvailableLiftPx(playerAnchorY, horizonY, spriteHeight)
        val lifts = listOf(100f, 200f, 250f, 350f).map { speed ->
            visualAirborneLiftPx(hopApex(speed), pxPerUnit, availableLift)
        }
        lifts.zipWithNext { low, high ->
            assertTrue("$label hop lift must stay monotonic: $lifts", high >= low - 0.001f)
        }
        lifts.forEachIndexed { index, lift ->
            val topAfterHop = playerAnchorY - lift - spriteHeight
            assertTrue(
                "$label speed=${listOf(100, 200, 250, 350)[index]} top=$topAfterHop horizon=$horizonY lift=$lift",
                topAfterHop > horizonY
            )
        }
    }

    @Test
    fun hop_stays_below_horizon_in_short_landscape_view() {
        assertHopStaysBelowHorizon(
            label = "landscape",
            viewHeightDp = 278f,
            horizonFactor = 0.44f,
            targetMinDp = 60f,
            targetMaxDp = 104f,
            roadProportion = 0.48f
        )
    }

    @Test
    fun hop_stays_below_horizon_in_portrait_view() {
        assertHopStaysBelowHorizon(
            label = "portrait",
            viewHeightDp = 779f,
            horizonFactor = 0.41f,
            targetMinDp = 54f,
            targetMaxDp = 96f,
            roadProportion = 0.25f
        )
    }

    @Test
    fun normal_hop_height_is_not_visually_changed() {
        val availableLiftPx = 400f
        val raw = 150f
        assertEquals(raw, visualAirborneLiftPx(raw / 62f, 62f, availableLiftPx), 0.001f)
    }

    @Test
    fun high_hop_lift_stays_under_soft_limit_and_keeps_scaling() {
        val availableLiftPx = 240f
        val limit = availableLiftPx * 0.94f
        val low = visualAirborneLiftPx(6.157f, 30f, availableLiftPx)
        val high = visualAirborneLiftPx(8.67f, 30f, availableLiftPx)
        assertTrue("high-speed hop should still rise, got $high vs $low", high > low)
        assertTrue("lift must stay under soft limit, got $high limit=$limit", high <= limit + 0.001f)
        assertTrue("raw high-speed lift would exceed the limit", 8.67f * 30f > limit)
    }

    @Test
    fun soft_lift_is_continuous_at_the_knee() {
        val availableLiftPx = 400f
        val kneeRaw = availableLiftPx * 0.78f
        val before = visualAirborneLiftPx((kneeRaw - 0.01f) / 62f, 62f, availableLiftPx)
        val after = visualAirborneLiftPx((kneeRaw + 0.01f) / 62f, 62f, availableLiftPx)
        assertEquals(before, after, 0.05f)
    }

    @Test
    fun zero_hop_or_no_headroom_has_no_lift() {
        assertEquals(0f, visualAirborneLiftPx(0f, 62f, 400f), 0.001f)
        assertEquals(0f, visualAirborneLiftPx(8f, 62f, 0f), 0.001f)
        assertEquals(0f, bikerAvailableLiftPx(groundY = 200f, horizonY = 120f, spriteHeightPx = 90f), 0.001f)
    }

    @Test
    fun player_road_anchor_is_the_normalized_base_road_line() {
        val flatRoadY = baseRoadScreenY(818.2f, 185f / 220f, 900f, 1.6019f)
        assertEquals(2030.7f, flatRoadY, 1f)
        assertEquals(
            1959f,
            nearRivalScreenY(roadY = flatRoadY, playerAnchorY = 1959f, playerRoadY = flatRoadY, nearAlign = 1f),
            0.01f
        )
    }

    @Test
    fun near_rival_blend_matches_measured_flat_ground_sample() {
        val opY = nearRivalScreenY(
            roadY = 1626.5547f,
            playerAnchorY = 1959f,
            playerRoadY = 2030.7034f,
            nearAlign = 0.24137932f
        )
        assertEquals(1609.247f, opY, 0.01f)
    }
}
