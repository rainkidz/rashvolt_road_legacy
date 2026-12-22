package com.example.ui

import com.example.model.CROSSING_COLLISION_HALF_Z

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
