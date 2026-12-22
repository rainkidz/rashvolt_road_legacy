package com.example.ui

import com.example.model.CROSSING_COLLISION_HALF_Z
import kotlin.math.exp

internal fun crossingRenderSegment(
    obsZ: Float,
    baseSegmentIndex: Int,
    segLength: Float
): Float = (obsZ - (baseSegmentIndex - 1) * segLength) / segLength

internal fun isCrossingRenderable(relZ: Float, maxActorDistZ: Float): Boolean =
    relZ >= -CROSSING_COLLISION_HALF_Z && relZ <= maxActorDistZ

internal const val CROSSING_SPRITE_HEIGHT = 180f

internal fun crossingSpriteHeight(
    playerSpriteScale: Float,
    projScale: Float,
    baseProjScale: Float
): Float = CROSSING_SPRITE_HEIGHT * playerSpriteScale * (projScale / baseProjScale)

// Room between the biker's head and the horizon; the visual lift never needs to exceed it.
internal fun bikerAvailableLiftPx(
    groundY: Float,
    horizonY: Float,
    spriteHeightPx: Float
): Float = (groundY - horizonY - spriteHeightPx).coerceAtLeast(0f)

// Soft-compresses only the top-speed tail so the bike+rider top stays below the horizon on short landscape views.
internal fun visualAirborneLiftPx(
    airborneHeight: Float,
    pxPerUnit: Float,
    availableLiftPx: Float
): Float {
    if (airborneHeight <= 0f || pxPerUnit <= 0f || availableLiftPx <= 0f) return 0f
    val raw = airborneHeight * pxPerUnit
    val knee = availableLiftPx * 0.78f
    val limit = availableLiftPx * 0.94f
    if (raw <= knee) return raw
    val headroom = limit - knee
    return knee + headroom * (1f - exp(-(raw - knee) / headroom))
}

internal fun baseRoadScreenY(
    horizonY: Float,
    baseProjScale: Float,
    cameraHeight: Float,
    actorElevScaleFactor: Float
): Float = horizonY + baseProjScale * cameraHeight * actorElevScaleFactor

internal fun nearRivalScreenY(
    roadY: Float,
    playerAnchorY: Float,
    playerRoadY: Float,
    nearAlign: Float
): Float = roadY + (playerAnchorY - playerRoadY) * nearAlign
