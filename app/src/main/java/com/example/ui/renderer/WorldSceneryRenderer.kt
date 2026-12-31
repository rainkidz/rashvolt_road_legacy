package com.example.ui.renderer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import android.graphics.Matrix as AndroidMatrix
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.CarType
import com.example.model.SceneryProp
import com.example.model.SceneryType
import com.example.model.TrackTheme
import com.example.model.TrafficVehicle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val scratchSceneryPath = Path()
private val scratchCarSidePath = Path()
private val scratchCarGlassPath = Path()
private val scratchCarTrimPath = Path()
private val scratchCarShadowPath = Path()
private val palmFrondAngles = floatArrayOf(-1.05f, -0.7f, -0.35f, 0.35f, 0.7f, 1.05f)
private val truckMarkerOffsets = floatArrayOf(-0.11f, 0f, 0.11f)
private val carTireBlurLanes = floatArrayOf(-0.55f, 0f, 0.55f)
private val crashSparkDirX = floatArrayOf(-0.95f, -0.78f, -0.48f, -0.15f, 0.22f, 0.56f, 0.84f, 0.98f)
private val crashSparkDirY = floatArrayOf(-0.22f, -0.62f, -0.88f, -0.98f, -0.96f, -0.82f, -0.52f, -0.18f)
private val crashSparkSpeed = floatArrayOf(1.05f, 1.32f, 0.94f, 1.40f, 1.18f, 1.28f, 0.92f, 1.12f)
private val sharedAndroidPerspMatrix = AndroidMatrix()
private val sharedAndroidSrcPts = FloatArray(8)
private val sharedAndroidDstPts = FloatArray(8)
private val sharedAndroidMatrixValues = FloatArray(9)
private val sharedComposePerspMatrix = ComposeMatrix()

internal class CarTurnSheetFrame(
    var frameIndex: Int = 0,
    var rowIndex: Int = 0,
    var flipX: Boolean = false,
    var useSheet: Boolean = false
)

private val sharedCarTurnFrame = CarTurnSheetFrame()

private fun SpriteSheetStrip?.isUsableSheet(): Boolean =
    this != null && frameWidth > 0 && frameHeight > 0

/**
 * Selects a single solid pitch-tier sprite sheet for a traffic car based on [perspectiveElevationT]:
 * - `< 0.24f` -> Tier 0: Far (`4.2°`, `maxAngleDeg = 48°`)
 * - `< 0.48f` -> Tier 1: Mid-Far (`8.8°`, `maxAngleDeg = 40°`)
 * - `< 0.72f` -> Tier 2: Mid-Near (`13.2°`, `maxAngleDeg = 35°`)
 * - `>= 0.72f` -> Tier 3: Near (`17.57°`, `maxAngleDeg = 30°`)
 * Falls back gracefully to the nearest non-null usable sheet if any tier is missing.
 * Zero heap allocations.
 */
private fun selectCarPitchTierSheet(
    sprites: WorldSpriteBundle,
    carType: CarType,
    isOncoming: Boolean,
    perspectiveElevationT: Float,
    nearSheet: SpriteSheetStrip
): SpriteSheetStrip {
    val tier = when {
        perspectiveElevationT < 0.24f -> 0
        perspectiveElevationT < 0.48f -> 1
        perspectiveElevationT < 0.72f -> 2
        else -> 3
    }
    if (tier == 3) return nearSheet

    val farSheet: SpriteSheetStrip?
    val midFarSheet: SpriteSheetStrip?
    val midNearSheet: SpriteSheetStrip?
    if (isOncoming) {
        when (carType) {
            CarType.SEDAN -> {
                farSheet = sprites.carSedanFrontFarSheet
                midFarSheet = sprites.carSedanFrontMidFarSheet
                midNearSheet = sprites.carSedanFrontMidNearSheet
            }
            CarType.SPORTS_CAR -> {
                farSheet = sprites.carSportsFrontFarSheet
                midFarSheet = sprites.carSportsFrontMidFarSheet
                midNearSheet = sprites.carSportsFrontMidNearSheet
            }
            CarType.SUV -> {
                farSheet = sprites.carSuvFrontFarSheet
                midFarSheet = sprites.carSuvFrontMidFarSheet
                midNearSheet = sprites.carSuvFrontMidNearSheet
            }
            CarType.PICKUP -> {
                farSheet = sprites.carPickupFrontFarSheet
                midFarSheet = sprites.carPickupFrontMidFarSheet
                midNearSheet = sprites.carPickupFrontMidNearSheet
            }
            CarType.MINIBUS -> {
                farSheet = sprites.carMinibusFrontFarSheet
                midFarSheet = sprites.carMinibusFrontMidFarSheet
                midNearSheet = sprites.carMinibusFrontMidNearSheet
            }
            CarType.TAXI -> {
                farSheet = sprites.carTaxiFrontFarSheet
                midFarSheet = sprites.carTaxiFrontMidFarSheet
                midNearSheet = sprites.carTaxiFrontMidNearSheet
            }
            CarType.TRUCK -> {
                farSheet = sprites.carTruckFrontFarSheet
                midFarSheet = sprites.carTruckFrontMidFarSheet
                midNearSheet = sprites.carTruckFrontMidNearSheet
            }
            CarType.POLICE_CRUISER -> {
                farSheet = sprites.carPoliceFrontFarSheet
                midFarSheet = sprites.carPoliceFrontMidFarSheet
                midNearSheet = sprites.carPoliceFrontMidNearSheet
            }
        }
    } else {
        when (carType) {
            CarType.SEDAN -> {
                farSheet = sprites.carSedanRearFarSheet
                midFarSheet = sprites.carSedanRearMidFarSheet
                midNearSheet = sprites.carSedanRearMidNearSheet
            }
            CarType.SPORTS_CAR -> {
                farSheet = sprites.carSportsRearFarSheet
                midFarSheet = sprites.carSportsRearMidFarSheet
                midNearSheet = sprites.carSportsRearMidNearSheet
            }
            CarType.SUV -> {
                farSheet = sprites.carSuvRearFarSheet
                midFarSheet = sprites.carSuvRearMidFarSheet
                midNearSheet = sprites.carSuvRearMidNearSheet
            }
            CarType.PICKUP -> {
                farSheet = sprites.carPickupRearFarSheet
                midFarSheet = sprites.carPickupRearMidFarSheet
                midNearSheet = sprites.carPickupRearMidNearSheet
            }
            CarType.MINIBUS -> {
                farSheet = sprites.carMinibusRearFarSheet
                midFarSheet = sprites.carMinibusRearMidFarSheet
                midNearSheet = sprites.carMinibusRearMidNearSheet
            }
            CarType.TAXI -> {
                farSheet = sprites.carTaxiRearFarSheet
                midFarSheet = sprites.carTaxiRearMidFarSheet
                midNearSheet = sprites.carTaxiRearMidNearSheet
            }
            CarType.TRUCK -> {
                farSheet = sprites.carTruckRearFarSheet
                midFarSheet = sprites.carTruckRearMidFarSheet
                midNearSheet = sprites.carTruckRearMidNearSheet
            }
            CarType.POLICE_CRUISER -> {
                farSheet = sprites.carPoliceRearFarSheet
                midFarSheet = sprites.carPoliceRearMidFarSheet
                midNearSheet = sprites.carPoliceRearMidNearSheet
            }
        }
    }

    return when (tier) {
        0 -> when {
            farSheet.isUsableSheet() -> farSheet!!
            midFarSheet.isUsableSheet() -> midFarSheet!!
            midNearSheet.isUsableSheet() -> midNearSheet!!
            else -> nearSheet
        }
        1 -> when {
            midFarSheet.isUsableSheet() -> midFarSheet!!
            farSheet.isUsableSheet() -> farSheet!!
            midNearSheet.isUsableSheet() -> midNearSheet!!
            else -> nearSheet
        }
        else -> when {
            midNearSheet.isUsableSheet() -> midNearSheet!!
            nearSheet.isUsableSheet() -> nearSheet
            midFarSheet.isUsableSheet() -> midFarSheet!!
            farSheet.isUsableSheet() -> farSheet!!
            else -> nearSheet
        }
    }
}

private class CarShadowFootprint(
    var nearOuterX: Float = 0f,
    var nearOuterLiftY: Float = 0f,
    var nearInnerX: Float = 0f,
    var farX: Float = 0f,
    var farLiftY: Float = 0f,
    var tireHalfW: Float = 0f
)

private val sharedCarShadowFootprint = CarShadowFootprint()

/**
 * Resolves column/row indices and horizontal flip for an optional car turning sprite sheet:
 * - 1-row turn strip (3-frame mirrored [0°, +15°, +30°] or 5-frame asymmetric [-30°, -15°, 0°, +15°, +30°])
 * - 2D animated grid (rowCount > 1, e.g. 6 angle columns [0°..30°] mirrored for negative angles x 4 wheel-spin rows)
 * with zero per-frame heap allocation.
 */
internal fun resolveCarTurnSheetFrame(
    sheet: SpriteSheetStrip?,
    turnVis: Float,
    isSymmetric3Frame: Boolean = true,
    smoothedAngleDeg: Float = turnVis * 30f,
    wheelPhase: Float = 0f,
    out: CarTurnSheetFrame = sharedCarTurnFrame
): CarTurnSheetFrame {
    if (sheet == null || sheet.frameCount <= 1 || sheet.frameWidth <= 0 || sheet.frameHeight <= 0) {
        out.frameIndex = 0
        out.rowIndex = 0
        out.flipX = false
        out.useSheet = false
        return out
    }
    if (sheet.rowCount > 1) {
        val maxDeg = sheet.maxAngleDeg.coerceAtLeast(1f)
        val norm = (abs(smoothedAngleDeg) / maxDeg).coerceIn(0f, 1f)
        out.frameIndex = (norm * (sheet.frameCount - 1)).roundToInt().coerceIn(0, sheet.frameCount - 1)
        out.flipX = if (isSymmetric3Frame) smoothedAngleDeg < -1.5f else false
        val twoPi = (2.0 * Math.PI).toFloat()
        val wrappedPhase = ((wheelPhase % twoPi) + twoPi) % twoPi
        out.rowIndex = (((wrappedPhase / twoPi) * sheet.rowCount).toInt() % sheet.rowCount)
            .coerceIn(0, sheet.rowCount - 1)
        out.useSheet = true
        return out
    }
    out.rowIndex = 0
    val absTurn = abs(turnVis)
    if (isSymmetric3Frame) {
        out.flipX = turnVis < -0.08f
        out.frameIndex = when {
            absTurn >= 0.88f -> 2.coerceAtMost(sheet.frameCount - 1)
            absTurn >= 0.26f -> 1.coerceAtMost(sheet.frameCount - 1)
            else -> 0
        }
    } else {
        out.flipX = false
        out.frameIndex = when {
            turnVis <= -0.88f -> 0
            turnVis <= -0.26f -> 1
            turnVis < 0.26f -> 2
            turnVis < 0.88f -> 3
            else -> 4
        }.coerceIn(0, sheet.frameCount - 1)
    }
    out.useSheet = true
    return out
}

/**
 * Builds a zero-allocation 2D projective warp matrix anchored at local ground contact (0, 0)
 * so vehicle bodies converge along 3D perspective rays toward/from the horizon vanishing point
 * and bank into road curvature without lifting tires off the asphalt.
 */
internal fun buildHorizonPerspectiveMatrix(
    screenX: Float,
    groundY: Float,
    vanishingX: Float,
    horizonY: Float,
    spriteW: Float,
    spriteH: Float,
    depthFactor: Float,
    curveTangent: Float,
    yawHint: Float = 0f,
    topTaper: Float = 0.93f,
    rollShearDeg: Float = 0f
): ComposeMatrix? {
    if (spriteW < 4f || spriteH < 4f) return null
    val dy = (groundY - horizonY).coerceAtLeast(24f)
    val dx = vanishingX - screenX
    val raySlope = (dx / dy).coerceIn(-1.25f, 1.25f)

    val curveShift = (curveTangent * spriteH * 0.045f) + (yawHint * spriteH * 0.055f)
    // Ground-pinned horizontal shear for suspension body roll: keeps tires flat on y=0 while leaning the roof
    val rollShift = -rollShearDeg * 0.017453292f * spriteH * 0.45f
    val rawTopShiftX = raySlope * spriteH * depthFactor + curveShift + rollShift
    val maxShift = spriteW * 0.42f
    val topShiftX = rawTopShiftX.coerceIn(-maxShift, maxShift)

    val sideRatio = (raySlope * 0.65f + curveTangent * 0.14f + yawHint * 0.25f).coerceIn(-1f, 1f)
    val halfW = spriteW * 0.5f
    val topHalfW = halfW * topTaper
    val edgeDrop = spriteH * 0.042f * abs(sideRatio)
    val leftTopY = -spriteH + (if (sideRatio > 0f) edgeDrop else 0f)
    val rightTopY = -spriteH + (if (sideRatio < 0f) edgeDrop else 0f)

    sharedAndroidSrcPts[0] = -halfW; sharedAndroidSrcPts[1] = -spriteH
    sharedAndroidSrcPts[2] = halfW;  sharedAndroidSrcPts[3] = -spriteH
    sharedAndroidSrcPts[4] = halfW;  sharedAndroidSrcPts[5] = 0f
    sharedAndroidSrcPts[6] = -halfW; sharedAndroidSrcPts[7] = 0f

    sharedAndroidDstPts[0] = -topHalfW + topShiftX; sharedAndroidDstPts[1] = leftTopY
    sharedAndroidDstPts[2] = topHalfW + topShiftX;  sharedAndroidDstPts[3] = rightTopY
    sharedAndroidDstPts[4] = halfW;                 sharedAndroidDstPts[5] = 0f
    sharedAndroidDstPts[6] = -halfW;                sharedAndroidDstPts[7] = 0f

    if (!sharedAndroidPerspMatrix.setPolyToPoly(sharedAndroidSrcPts, 0, sharedAndroidDstPts, 0, 4)) {
        return null
    }

    sharedAndroidPerspMatrix.getValues(sharedAndroidMatrixValues)
    val v = sharedComposePerspMatrix.values
    v[0] = sharedAndroidMatrixValues[0];  v[1] = sharedAndroidMatrixValues[3];  v[2] = 0f; v[3] = sharedAndroidMatrixValues[6]
    v[4] = sharedAndroidMatrixValues[1];  v[5] = sharedAndroidMatrixValues[4];  v[6] = 0f; v[7] = sharedAndroidMatrixValues[7]
    v[8] = 0f;                            v[9] = 0f;                            v[10] = 1f; v[11] = 0f
    v[12] = sharedAndroidMatrixValues[2]; v[13] = sharedAndroidMatrixValues[5]; v[14] = 0f; v[15] = sharedAndroidMatrixValues[8]
    return sharedComposePerspMatrix
}

/**
 * Draws a pre-rendered vehicle/rider sprite with an alpha-locked (`SrcAtop`) directional
 * key-light + shadow pass anchored to the single upper-right sun (`sunLocalSign` compensates
 * for horizontal sprite mirroring when `flipX = true`).
 */
internal fun DrawScope.drawDirectionalLitSprite(
    image: ImageBitmap,
    dstW: Int,
    dstH: Int,
    alpha: Float,
    colorFilter: ColorFilter?,
    sunLocalSign: Float,
    isNight: Boolean,
    enableRelight: Boolean,
    highlightStrength: Float,
    shadowStrength: Float,
    srcOffset: IntOffset = IntOffset.Zero,
    srcSize: IntSize = IntSize(image.width, image.height),
    rimTintColor: Color? = null,
    bounceFillColor: Color? = null
) {
    if (!enableRelight || dstW < 8 || dstH < 8) {
        drawImage(
            image = image,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset(-(dstW / 2), -dstH),
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.Medium
        )
        return
    }

    val w = dstW.toFloat()
    val h = dstH.toFloat()
    val keyTint = rimTintColor ?: if (isNight) Color(0xFFB8D8FF) else Color(0xFFFFF1C9)
    val shadeTint = if (isNight) Color(0xFF040814) else Color(0xFF0C1422)
    val fillTint = bounceFillColor ?: if (isNight) Color(0xFF186888) else Color(0xFF8AA8C0)
    val rimCrownTint = rimTintColor ?: if (isNight) Color(0xFF80EAFF) else Color(0xFFFFFDE7)

    drawIntoCanvas { canvas ->
        val nativeCanvas = canvas.nativeCanvas
        val saveCount = nativeCanvas.saveLayer(-w * 0.54f, -h * 1.04f, w * 0.54f, 4f, null)
        drawImage(
            image = image,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset(-(dstW / 2), -dstH),
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
            colorFilter = colorFilter,
            filterQuality = FilterQuality.Medium
        )
        // 1. Key Light (upper-right sun / night lamp) + Core Opposite Shadow
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to keyTint.copy(alpha = highlightStrength),
                    0.40f to Color.Transparent,
                    0.62f to Color.Transparent,
                    1.00f to shadeTint.copy(alpha = shadowStrength)
                ),
                start = Offset(sunLocalSign * w * 0.46f, -h * 0.94f),
                end = Offset(-sunLocalSign * w * 0.46f, -h * 0.08f)
            ),
            topLeft = Offset(-w * 0.52f, -h * 1.02f),
            size = Size(w * 1.04f, h * 1.04f),
            blendMode = BlendMode.SrcAtop
        )
        // 2. Ground-Bounce Fill Light (soft upward biome reflection from road/terrain)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    fillTint.copy(alpha = if (isNight) 0.16f else 0.11f)
                ),
                startY = -h * 0.44f,
                endY = 2f
            ),
            topLeft = Offset(-w * 0.52f, -h * 0.44f),
            size = Size(w * 1.04f, h * 0.46f),
            blendMode = BlendMode.SrcAtop
        )
        // 3. Crisp Crown / Edge Rim-Light (separates helmet, shoulders & roofline sharply from horizon)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    rimCrownTint.copy(alpha = if (isNight) 0.24f else 0.17f),
                    Color.Transparent
                ),
                startY = -h * 1.02f,
                endY = -h * 0.72f
            ),
            topLeft = Offset(-w * 0.52f, -h * 1.02f),
            size = Size(w * 1.04f, h * 0.30f),
            blendMode = BlendMode.SrcAtop
        )
        nativeCanvas.restoreToCount(saveCount)
    }
}

/**
 * Draws the photorealistic panoramic backdrop (mountains, clouds, distant forest/skyline)
 * with smooth horizontal parallax based on road curves and seamless atmospheric horizon blending.
 */
fun DrawScope.drawPhotorealisticBackdrop(
    backdrop: ImageBitmap?,
    theme: TrackTheme,
    horizonY: Float,
    parallaxOffset: Float,
    width: Float
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(theme.skyColorTop), Color(theme.skyColorBottom)),
            startY = 0f,
            endY = horizonY + 12f
        ),
        topLeft = Offset.Zero,
        size = Size(width, horizonY + 12f)
    )

    if (backdrop != null) {
        val destHeight = (horizonY + 26f).roundToInt().coerceAtLeast(1)
        val aspect = backdrop.width.toFloat() / backdrop.height.toFloat()
        val destWidth = maxOf((width * 1.45f).roundToInt(), (destHeight * aspect).roundToInt())
        val extraW = (destWidth - width).coerceAtLeast(0f)
        val wrapped = ((parallaxOffset % 1f) + 1f) % 1f
        val offsetX = -(wrapped * extraW * 0.6f) - (extraW * 0.2f)

        drawImage(
            image = backdrop,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(backdrop.width, backdrop.height),
            dstOffset = IntOffset(offsetX.roundToInt(), 0),
            dstSize = IntSize(destWidth, destHeight),
            filterQuality = FilterQuality.Medium
        )
    }

    val sunCenterX = width * 0.80f
    val sunCenterY = horizonY * 0.23f
    if (!theme.isNight) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x52FFFDE7),
                    Color(0x28FFE082),
                    Color(0x0AFFF8E1),
                    Color.Transparent
                ),
                center = Offset(sunCenterX, sunCenterY),
                radius = width * 0.50f
            ),
            topLeft = Offset.Zero,
            size = Size(width, horizonY + 20f),
            blendMode = BlendMode.Screen
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xCCFFFFFF), Color(0x55FFF59D), Color.Transparent),
                center = Offset(sunCenterX, sunCenterY),
                radius = horizonY * 0.24f
            ),
            radius = horizonY * 0.24f,
            center = Offset(sunCenterX, sunCenterY),
            blendMode = BlendMode.Screen
        )
    } else {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x28CFE4FF),
                    Color(0x1090CAF9),
                    Color.Transparent
                ),
                center = Offset(sunCenterX, sunCenterY),
                radius = width * 0.44f
            ),
            topLeft = Offset.Zero,
            size = Size(width, horizonY + 20f),
            blendMode = BlendMode.Screen
        )
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(theme.fogColor).copy(alpha = if (theme.isNight) 0.36f else 0.50f),
                Color(theme.fogColor).copy(alpha = if (theme.isNight) 0.62f else 0.78f),
                Color(theme.groundColor).copy(alpha = 0.94f)
            ),
            startY = horizonY - 46f,
            endY = horizonY + 18f
        ),
        topLeft = Offset(0f, horizonY - 46f),
        size = Size(width, 64f)
    )
}

/**
 * Renders subtle additive Volumetric Lighting:
 *  - Daytime biomes (Alpine, Pacific, Mojave): diagonal crepuscular god rays pouring from the
 *    upper-right sun with gentle parallax sway.
 *  - Neon Tokyo night: sweeping overhead volumetric expressway neon/rain mist shafts.
 * Strictly zero per-frame allocations (reuses scratchSceneryPath).
 */
fun DrawScope.drawVolumetricLightingPass(
    theme: TrackTheme,
    width: Float,
    viewHeight: Float,
    horizonY: Float,
    parallaxOffset: Float,
    animTime: Float
) {
    if (!theme.isNight) {
        val sunX = width * 0.80f
        val sunY = horizonY * 0.21f
        val rayColor = when (theme) {
            TrackTheme.ALPINE_VALLEY -> Color(0xFFFFF8E1)
            TrackTheme.PACIFIC_COAST -> Color(0xFFFFFDE7)
            TrackTheme.DESERT_CANYON -> Color(0xFFFFCC80)
            TrackTheme.NEON_TOKYO -> Color(0xFF80D8FF)
        }
        val baseAlpha = when (theme) {
            TrackTheme.DESERT_CANYON -> 0.115f
            TrackTheme.ALPINE_VALLEY -> 0.095f
            else -> 0.085f
        }
        val sway = sin(animTime * 0.45f + parallaxOffset * 4.5f) * width * 0.03f
        val reachY = (horizonY + (viewHeight - horizonY) * 0.58f).coerceAtMost(viewHeight)
        for (i in 0 until 4) {
            val spreadT = i / 3f
            val endX = width * (0.04f + spreadT * 0.62f) + sway * (0.7f + spreadT * 0.5f)
            val halfBaseW = width * (0.055f + (i % 2) * 0.025f)
            val topW = width * 0.018f
            val rayAlpha = baseAlpha * (0.82f + 0.18f * sin(animTime * 0.9f + i * 1.7f))
            scratchSceneryPath.rewind()
            scratchSceneryPath.moveTo(sunX - topW, sunY)
            scratchSceneryPath.lineTo(sunX + topW, sunY)
            scratchSceneryPath.lineTo(endX + halfBaseW, reachY)
            scratchSceneryPath.lineTo(endX - halfBaseW, reachY)
            scratchSceneryPath.close()
            drawPath(
                path = scratchSceneryPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        rayColor.copy(alpha = rayAlpha),
                        rayColor.copy(alpha = rayAlpha * 0.38f),
                        Color.Transparent
                    ),
                    startY = sunY,
                    endY = reachY
                ),
                blendMode = BlendMode.Screen
            )
        }
    } else {
        // Tokyo midnight atmospheric volumetric neon shafts cutting diagonally across wet rain mist
        val reachY = (horizonY + (viewHeight - horizonY) * 0.48f).coerceAtMost(viewHeight)
        for (i in 0 until 3) {
            val phase = ((animTime * 0.28f + i * 0.33f) % 1f)
            val anchorX = width * (0.14f + i * 0.36f) + sin(animTime * 0.7f + i) * width * 0.03f
            val col = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF1E8A)
            val a = (0.08f * sin(phase * Math.PI).toFloat()).coerceIn(0.015f, 0.085f)
            scratchSceneryPath.rewind()
            scratchSceneryPath.moveTo(anchorX - width * 0.02f, 0f)
            scratchSceneryPath.lineTo(anchorX + width * 0.035f, 0f)
            scratchSceneryPath.lineTo(anchorX + width * 0.14f, reachY)
            scratchSceneryPath.lineTo(anchorX - width * 0.09f, reachY)
            scratchSceneryPath.close()
            drawPath(
                path = scratchSceneryPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        col.copy(alpha = a),
                        col.copy(alpha = a * 0.4f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = reachY
                ),
                blendMode = BlendMode.Screen
            )
        }
    }
}

/**
 * Draws roadside scenery using generated HD transparent WebP sprites for trees, cacti, boulders,
 * billboards, streetlights, and delineator posts with unified sun-angle shadows & distance fog.
 */
fun DrawScope.drawDetailedSceneryProp(
    prop: SceneryProp,
    x: Float,
    y: Float,
    baseScale: Float,
    roadHalfW: Float = 265f * baseScale,
    fogFactor: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle? = null,
    vanishingX: Float = x,
    horizonY: Float = 0f,
    roadCurve: Float = 0f,
    raceStarted: Boolean = true,
    countdownStage: Int = 0,
    goBannerTimer: Float = 0f,
    isStartMarshalWaving: Boolean = false,
    animTime: Float = 0f,
    perspectiveElevationT: Float = 1f
) {
    if (fogFactor > 0.94f || baseScale < 0.028f) return
    val s = (baseScale * prop.scaleVar).coerceIn(0.024f, 4.2f)
    val distFade = if (fogFactor > 0.72f) ((1f - fogFactor) / 0.28f).coerceIn(0f, 1f) else 1f
    val fogAlpha = ((1f - fogFactor * 0.45f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    when (prop.type) {
        SceneryType.PINE_TREE_TALL -> drawHdPineTree(x, y, s, tall = true, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.PINE_TREE_SHORT -> drawHdPineTree(x, y, s * 0.88f, tall = false, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.ALPINE_BOULDER -> drawHdBoulder(x, y, s, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = false, sprites = sprites)
        SceneryType.GRASS_TUFT -> drawGrassTuft(x, y, s, withFlowers = false, seed = prop.shadeSeed, alpha = fogAlpha)
        SceneryType.WILDFLOWERS -> drawGrassTuft(x, y, s, withFlowers = true, seed = prop.shadeSeed, alpha = fogAlpha)
        SceneryType.WOODEN_POST -> drawWoodenRoadPost(x, y, s, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites, alpha = fogAlpha)
        SceneryType.CURVE_CHEVRON_LEFT -> drawCurveChevronSign(x, y, s, pointRight = false, isNight = theme.isNight, alpha = fogAlpha)
        SceneryType.CURVE_CHEVRON_RIGHT -> drawCurveChevronSign(x, y, s, pointRight = true, isNight = theme.isNight, alpha = fogAlpha)
        SceneryType.PALM_TREE -> drawDetailedPalm(x, y, s, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites, alpha = fogAlpha)
        SceneryType.COASTAL_CYPRESS -> drawHdPineTree(x, y, s * 1.08f, tall = false, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.CACTUS -> drawDetailedCactus(x, y, s, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites, alpha = fogAlpha)
        SceneryType.DESERT_MESA_ROCK -> drawHdBoulder(x, y, s * 1.85f, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = true, sprites = sprites)
        SceneryType.ROCK_BOULDER -> drawHdBoulder(x, y, s * 1.12f, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = theme == TrackTheme.DESERT_CANYON, sprites = sprites)
        SceneryType.NEON_GANTRY -> drawNeonGantry(x, y, baseScale, roadHalfW = roadHalfW, seed = prop.shadeSeed, fogFactor = fogFactor, distFade = distFade)
        SceneryType.BILLBOARD_RASH -> drawDetailedBillboard(x, y, s, isNitro = false, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.BILLBOARD_NITRO -> drawDetailedBillboard(x, y, s, isNitro = true, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.STREET_LAMP -> drawDetailedStreetLamp(x, y, s, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites, onRightSide = prop.offsetX > 0f)
        SceneryType.POLICE_CAR -> drawParkedPatrolCar(
            x = x,
            y = y,
            s = s,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            vanishingX = vanishingX,
            horizonY = horizonY,
            roadCurve = roadCurve,
            perspectiveElevationT = perspectiveElevationT
        )
        SceneryType.SPECTATOR_CROWD -> drawSpectatorCrowd(
            prop = prop,
            x = x,
            y = y,
            s = s,
            roadHalfW = roadHalfW,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            raceStarted = raceStarted,
            goBannerTimer = goBannerTimer,
            animTime = animTime
        )
        SceneryType.START_MARSHAL -> drawStartFlagMarshal(
            prop = prop,
            x = x,
            y = y,
            s = s,
            roadHalfW = roadHalfW,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            raceStarted = raceStarted,
            countdownStage = countdownStage,
            goBannerTimer = goBannerTimer,
            isStartMarshalWaving = isStartMarshalWaving,
            animTime = animTime
        )
        SceneryType.FINISH_MARSHAL -> drawFinishFlagMarshal(
            prop = prop,
            x = x,
            y = y,
            s = s,
            roadHalfW = roadHalfW,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            animTime = animTime
        )
    }
}

private fun DrawScope.drawSoftPenumbraOval(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    baseColor: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || width < 1f || height < 1f) return
    val cx = left + width * 0.5f
    val cy = top + height * 0.5f
    val radius = (width * 0.52f).coerceAtLeast(1f)
    drawOval(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to baseColor.copy(alpha = (alpha * 0.92f).coerceIn(0f, 0.72f)),
                0.56f to baseColor.copy(alpha = (alpha * 0.54f).coerceIn(0f, 0.45f)),
                1.00f to Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = radius
        ),
        topLeft = Offset(left, top),
        size = Size(width, height)
    )
}

private fun DrawScope.drawHdPineTree(
    x: Float,
    y: Float,
    s: Float,
    tall: Boolean,
    seed: Int,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?
) {
    // Towering Alpine mountain pine (+50% taller: ~11.5m mature pine vs ~7.6m young conifer)
    val totalH = (if (tall) 1320f else 870f) * s
    val aspect = if (sprites != null) sprites.pineTree.width.toFloat() / sprites.pineTree.height.toFloat() else 0.58f
    // Proportional ~1.42x width growth keeps the canopy naturally conical rather than skinny/stretched
    val totalW = totalH * aspect * 0.945f

    // PCF-style soft feathered cast shadow on grass falling leftward from upper-right sun
    if (s >= 0.08f) {
        drawSoftPenumbraOval(
            left = x - totalW * 0.68f,
            top = y - 14f * s,
            width = totalW * 1.12f,
            height = 30f * s,
            baseColor = Color(0xFF0A120A),
            alpha = ((1f - fogFactor * 0.6f) * distFade * 0.62f).coerceIn(0f, 0.60f)
        )
    }

    if (sprites != null) {
        val dstW = totalW.roundToInt().coerceAtLeast(1)
        val dstH = totalH.roundToInt().coerceAtLeast(1)
        // Per-instance organic variation from shadeSeed (eliminates clone-stamp repetition across forests)
        val flipX = (seed and 1) != 0
        val leanDeg = (((seed / 2) % 5) - 2) * 1.1f
        val organicBase = when (abs(seed) % 4) {
            1 -> Color(0xFFF3FBE8) // slightly sunlit lush green
            2 -> Color(0xFFE6F0E6) // slightly deeper alpine conifer
            3 -> Color(0xFFFAF5E4) // subtle warm sun-kissed foliage
            else -> Color.White
        }
        val tintCol = if (fogFactor > 0.05f) {
            lerpColor(organicBase, Color(theme.fogColor), (fogFactor * 0.52f).coerceIn(0f, 0.55f))
        } else organicBase
        val filter = if (tintCol == Color.White) null else ColorFilter.tint(tintCol, BlendMode.Modulate)
        if (flipX || leanDeg != 0f) {
            withTransform({
                if (leanDeg != 0f) rotate(degrees = leanDeg, pivot = Offset(x, y))
                if (flipX) scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, y))
            }) {
                drawImage(
                    image = sprites.pineTree,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(sprites.pineTree.width, sprites.pineTree.height),
                    dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 3f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = distFade,
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = sprites.pineTree,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(sprites.pineTree.width, sprites.pineTree.height),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 3f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = distFade,
                colorFilter = filter,
                filterQuality = FilterQuality.Medium
            )
        }
    } else {
        drawRect(Color(0xFF3E2723).copy(alpha = distFade), Offset(x - 6f * s, y - totalH * 0.25f), Size(12f * s, totalH * 0.25f))
        drawOval(Color(0xFF234722).copy(alpha = distFade), Offset(x - totalW * 0.4f, y - totalH), Size(totalW * 0.8f, totalH * 0.82f))
    }
}

private fun DrawScope.drawHdBoulder(
    x: Float,
    y: Float,
    s: Float,
    seed: Int,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    desertTint: Boolean,
    sprites: WorldSpriteBundle?
) {
    // Roadside granite boulder ~0.78m waist/knee high relative to 1.45m rider
    val h = 88f * s
    val aspect = if (sprites != null) sprites.alpineBoulder.width.toFloat() / sprites.alpineBoulder.height.toFloat() else 1.25f
    val w = h * aspect

    if (s >= 0.08f) {
        drawSoftPenumbraOval(
            left = x - w * 0.72f,
            top = y - 8f * s,
            width = w * 1.22f,
            height = 18f * s,
            baseColor = Color(0xFF0E1010),
            alpha = ((1f - fogFactor * 0.6f) * distFade * 0.64f).coerceIn(0f, 0.62f)
        )
    }

    if (sprites != null) {
        val dstW = w.roundToInt().coerceAtLeast(1)
        val dstH = h.roundToInt().coerceAtLeast(1)
        val flipX = (seed and 1) != 0
        val rockVar = when (abs(seed) % 3) {
            1 -> Color(0xFFEDEBE6)
            2 -> Color(0xFFF7F2EA)
            else -> Color.White
        }
        val baseTint = if (desertTint) lerpColor(Color(0xFFD6895B), rockVar, 0.18f) else rockVar
        val tintCol = if (fogFactor > 0.05f) {
            lerpColor(baseTint, Color(theme.fogColor), (fogFactor * 0.48f).coerceIn(0f, 0.5f))
        } else baseTint
        val filter = if (tintCol == Color.White) null else ColorFilter.tint(tintCol, BlendMode.Modulate)
        if (flipX) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, y))
            }) {
                drawImage(
                    image = sprites.alpineBoulder,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(sprites.alpineBoulder.width, sprites.alpineBoulder.height),
                    dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 3f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = distFade,
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = sprites.alpineBoulder,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(sprites.alpineBoulder.width, sprites.alpineBoulder.height),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 3f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = distFade,
                colorFilter = filter,
                filterQuality = FilterQuality.Medium
            )
        }
    } else {
        drawOval(Color(0xFF6B7073).copy(alpha = distFade), Offset(x - w * 0.5f, y - h), Size(w, h))
    }
}

private fun DrawScope.drawGrassTuft(
    x: Float,
    y: Float,
    s: Float,
    withFlowers: Boolean,
    seed: Int,
    alpha: Float
) {
    // Ankle/tire-high grass tuft ~0.38m tall
    val h = 44f * s
    val spread = 54f * s
    val grassDark = Color(0xFF3E5422).copy(alpha = alpha)
    val grassLit = Color(0xFF7D9441).copy(alpha = alpha)
    val strokeW = (3.4f * s).coerceAtLeast(1f)

    drawOval(
        color = grassDark.copy(alpha = 0.72f * alpha),
        topLeft = Offset(x - spread * 0.52f, y - h * 0.36f),
        size = Size(spread * 1.04f, h * 0.44f)
    )

    val blades = 7
    for (b in 0 until blades) {
        val norm = (b - blades / 2f) / (blades / 2f)
        val tipX = x + norm * spread * 0.62f
        val tipY = y - h * (0.72f + ((b + seed) % 3) * 0.16f)
        drawLine(
            color = if (b % 2 == 0) grassLit else grassDark,
            start = Offset(x + norm * spread * 0.16f, y),
            end = Offset(tipX, tipY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        if (withFlowers && b % 2 == 1) {
            val flowerColor = if ((seed + b) % 3 == 0) Color(0xFFFFF176) else Color(0xFFFFFDE7)
            drawCircle(
                color = flowerColor.copy(alpha = alpha),
                radius = (2.4f * s).coerceAtLeast(1.1f),
                center = Offset(tipX, tipY)
            )
        }
    }
}

private fun DrawScope.drawWoodenRoadPost(
    x: Float,
    y: Float,
    s: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    alpha: Float
) {
    // Highway delineator post ~0.95m tall
    val h = 112f * s
    drawOval(
        color = Color(0x55000000).copy(alpha = (0.45f * distFade * (1f - fogFactor * 0.5f)).coerceIn(0f, 0.45f)),
        topLeft = Offset(x - 30f * s, y - 4.5f * s),
        size = Size(36f * s, 9.5f * s)
    )
    val postBmp = sprites?.roadPost
    if (postBmp != null) {
        val aspect = postBmp.width.toFloat() / postBmp.height.toFloat().coerceAtLeast(1f)
        val w = h * aspect
        val dstW = w.roundToInt().coerceAtLeast(1)
        val dstH = h.roundToInt().coerceAtLeast(1)
        val filter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.52f).coerceIn(0f, 0.55f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null
        drawImage(
            image = postBmp,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(postBmp.width, postBmp.height),
            dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 2f * s).roundToInt()),
            dstSize = IntSize(dstW, dstH),
            alpha = distFade,
            colorFilter = filter,
            filterQuality = FilterQuality.Medium
        )
        return
    }
    val w = 15f * s
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF5D4632), Color(0xFFA68B6B)),
            startX = x - w * 0.5f,
            endX = x + w * 0.5f
        ),
        topLeft = Offset(x - w * 0.5f, y - h),
        size = Size(w, h),
        alpha = alpha
    )
    drawRect(
        color = Color(0xFFFFD54F).copy(alpha = alpha),
        topLeft = Offset(x - w * 0.42f, y - h * 0.84f),
        size = Size(w * 0.84f, h * 0.16f)
    )
}

private fun DrawScope.drawCurveChevronSign(
    x: Float,
    y: Float,
    s: Float,
    pointRight: Boolean,
    isNight: Boolean,
    alpha: Float
) {
    val postW = 10f * s
    val postH = 148f * s
    val plateW = 74f * s
    val plateH = 92f * s
    val plateLeft = x - plateW * 0.5f
    val plateTop = y - postH

    // Ground contact oval shadow
    drawOval(
        color = Color(0x55000000).copy(alpha = 0.48f * alpha),
        topLeft = Offset(x - 30f * s, y - 4.5f * s),
        size = Size(38f * s, 9.5f * s)
    )

    // Galvanized steel mounting post
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF424A54), Color(0xFF8C96A2), Color(0xFF56606C)),
            startX = x - postW * 0.5f,
            endX = x + postW * 0.5f
        ),
        topLeft = Offset(x - postW * 0.5f, y - postH + plateH * 0.4f),
        size = Size(postW, postH - plateH * 0.4f),
        alpha = alpha
    )

    // Black outer sign frame
    val borderPad = 3.5f * s
    drawRect(
        color = Color(0xFF141619).copy(alpha = alpha),
        topLeft = Offset(plateLeft - borderPad, plateTop - borderPad),
        size = Size(plateW + borderPad * 2f, plateH + borderPad * 2f)
    )

    // Reflective highway yellow plate
    val yellowFace = if (isNight) Color(0xFFFFEB3B) else Color(0xFFFFD600)
    drawRect(
        color = yellowFace.copy(alpha = alpha),
        topLeft = Offset(plateLeft, plateTop),
        size = Size(plateW, plateH)
    )

    // Bold black chevron arrow pointing in turn direction (> or <)
    val dir = if (pointRight) 1f else -1f
    val outerBackX = x - dir * plateW * 0.28f
    val outerTipX = x + dir * plateW * 0.30f
    val innerBackX = outerBackX + dir * plateW * 0.20f
    val innerTipX = outerTipX - dir * plateW * 0.20f
    val midY = plateTop + plateH * 0.50f
    val halfArrowH = plateH * 0.34f

    scratchSceneryPath.rewind()
    scratchSceneryPath.moveTo(outerBackX, midY - halfArrowH)
    scratchSceneryPath.lineTo(innerBackX, midY - halfArrowH)
    scratchSceneryPath.lineTo(outerTipX, midY)
    scratchSceneryPath.lineTo(innerBackX, midY + halfArrowH)
    scratchSceneryPath.lineTo(outerBackX, midY + halfArrowH)
    scratchSceneryPath.lineTo(innerTipX, midY)
    scratchSceneryPath.close()

    drawPath(
        path = scratchSceneryPath,
        color = Color(0xFF111214).copy(alpha = alpha)
    )
}

private fun DrawScope.drawDetailedPalm(
    x: Float,
    y: Float,
    s: Float,
    seed: Int,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    alpha: Float
) {
    // Towering coastal palm ~8.6m crown height
    val totalH = 1040f * s
    val palmBmp = sprites?.palmTree
    if (palmBmp != null) {
        val aspect = palmBmp.width.toFloat() / palmBmp.height.toFloat().coerceAtLeast(1f)
        val totalW = totalH * aspect
        val dstW = totalW.roundToInt().coerceAtLeast(1)
        val dstH = totalH.roundToInt().coerceAtLeast(1)

        if (s >= 0.08f) {
            drawSoftPenumbraOval(
                left = x - totalW * 0.62f,
                top = y - 15f * s,
                width = totalW * 1.02f,
                height = 30f * s,
                baseColor = Color(0xFF0A140A),
                alpha = ((1f - fogFactor * 0.6f) * distFade * 0.56f).coerceIn(0f, 0.54f)
            )
        }
        val filter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.50f).coerceIn(0f, 0.54f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null
        val flipX = (seed % 2 != 0)
        if (flipX) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, y))
            }) {
                drawImage(
                    image = palmBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(palmBmp.width, palmBmp.height),
                    dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 6f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = distFade,
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = palmBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(palmBmp.width, palmBmp.height),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 6f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = distFade,
                colorFilter = filter
            )
        }
        return
    }

    val trunkH = 820f * s
    val curveDir = if (seed % 2 == 0) 1f else -1f
    val crownX = x + curveDir * 78f * s
    val crownY = y - trunkH

    drawOval(
        color = Color(0x44000000),
        topLeft = Offset(x - 148f * s, y - 16f * s),
        size = Size(218f * s, 32f * s)
    )

    scratchSceneryPath.rewind()
    scratchSceneryPath.moveTo(x - 21f * s, y)
    scratchSceneryPath.quadraticTo(x + curveDir * 32f * s, y - trunkH * 0.5f, crownX - 11f * s, crownY)
    scratchSceneryPath.lineTo(crownX + 11f * s, crownY)
    scratchSceneryPath.quadraticTo(x + curveDir * 52f * s, y - trunkH * 0.5f, x + 21f * s, y)
    scratchSceneryPath.close()
    drawPath(
        path = scratchSceneryPath,
        color = Color(0xFF6D4C41).copy(alpha = alpha)
    )

    for (idx in palmFrondAngles.indices) {
        val dir = palmFrondAngles[idx]
        val frondLen = (238f + (idx % 2) * 46f) * s
        val endX = crownX + dir * frondLen
        val endY = crownY + (74f + kotlin.math.abs(dir) * 86f) * s
        val ctrlX = crownX + dir * frondLen * 0.55f
        val ctrlY = crownY - 88f * s
        scratchSceneryPath.rewind()
        scratchSceneryPath.moveTo(crownX, crownY)
        scratchSceneryPath.quadraticTo(ctrlX, ctrlY, endX, endY)
        scratchSceneryPath.quadraticTo(ctrlX, ctrlY + 34f * s, crownX, crownY + 14f * s)
        scratchSceneryPath.close()
        drawPath(
            path = scratchSceneryPath,
            color = (if (dir > 0f) Color(0xFF4B8A35) else Color(0xFF285C24)).copy(alpha = alpha)
        )
    }
}

private fun DrawScope.drawDetailedCactus(
    x: Float,
    y: Float,
    s: Float,
    seed: Int,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    alpha: Float
) {
    // Giant saguaro desert cactus ~4.2m tall
    val cH = 465f * s
    val cactusBmp = sprites?.cactus
    if (cactusBmp != null) {
        val aspect = cactusBmp.width.toFloat() / cactusBmp.height.toFloat().coerceAtLeast(1f)
        val cW = cH * aspect
        val dstW = cW.roundToInt().coerceAtLeast(1)
        val dstH = cH.roundToInt().coerceAtLeast(1)
        if (s >= 0.08f) {
            drawSoftPenumbraOval(
                left = x - cW * 0.76f,
                top = y - 12f * s,
                width = cW * 1.15f,
                height = 26f * s,
                baseColor = Color(0xFF281306),
                alpha = ((1f - fogFactor * 0.6f) * distFade * 0.56f).coerceIn(0f, 0.54f)
            )
        }
        val flipX = (seed and 1) != 0
        val leanDeg = (((seed / 2) % 5) - 2) * 0.9f
        val baseVar = when (abs(seed) % 3) {
            1 -> Color(0xFFF6FBE8)
            2 -> Color(0xFFEBEFD8)
            else -> Color.White
        }
        val tintCol = if (fogFactor > 0.05f) {
            lerpColor(baseVar, Color(theme.fogColor), (fogFactor * 0.50f).coerceIn(0f, 0.54f))
        } else baseVar
        val filter = if (tintCol == Color.White) null else ColorFilter.tint(tintCol, BlendMode.Modulate)
        if (flipX || leanDeg != 0f) {
            withTransform({
                if (leanDeg != 0f) rotate(degrees = leanDeg, pivot = Offset(x, y))
                if (flipX) scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, y))
            }) {
                drawImage(
                    image = cactusBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(cactusBmp.width, cactusBmp.height),
                    dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 4f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = distFade,
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = cactusBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(cactusBmp.width, cactusBmp.height),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 4f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = distFade,
                colorFilter = filter,
                filterQuality = FilterQuality.Medium
            )
        }
        return
    }

    val cW = 54f * s
    drawOval(Color(0x44000000), Offset(x - 94f * s, y - 11f * s), Size(132f * s, 24f * s))
    val brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF2C4D27).copy(alpha = alpha), Color(0xFF5D8A47).copy(alpha = alpha)),
        startX = x - cW * 0.5f,
        endX = x + cW * 0.5f
    )
    drawRoundRect(brush, Offset(x - cW * 0.5f, y - cH), Size(cW, cH), CornerRadius(26f * s, 26f * s))
    drawRoundRect(Color(0xFF345B2A).copy(alpha = alpha), Offset(x - 90f * s, y - cH * 0.65f), Size(78f * s, 34f * s), CornerRadius(17f * s, 17f * s))
    drawRoundRect(Color(0xFF3E6A32).copy(alpha = alpha), Offset(x - 90f * s, y - cH * 0.88f), Size(38f * s, 98f * s), CornerRadius(18f * s, 18f * s))
    drawRoundRect(Color(0xFF477237).copy(alpha = alpha), Offset(x + 12f * s, y - cH * 0.52f), Size(78f * s, 34f * s), CornerRadius(17f * s, 17f * s))
    drawRoundRect(Color(0xFF527F3F).copy(alpha = alpha), Offset(x + 52f * s, y - cH * 0.74f), Size(38f * s, 92f * s), CornerRadius(18f * s, 18f * s))
}

private fun DrawScope.drawNeonGantry(
    x: Float,
    y: Float,
    s: Float,
    roadHalfW: Float,
    seed: Int,
    fogFactor: Float,
    distFade: Float
) {
    // Express highway steel truss gantry with dual pillars outside the shoulder (±1.44 * roadHalfW)
    val halfSpan = (roadHalfW * 1.44f).coerceAtLeast(180f * s)
    val postW = 26f * s
    val postH = 445f * s
    val beamH = 54f * s
    val topY = y - postH
    val fade = ((1f - fogFactor * 0.42f) * distFade).coerceIn(0f, 1f)
    if (fade <= 0.03f) return

    val steelDark = Color(0xFF1A232B).copy(alpha = fade)
    val steelMid = Color(0xFF33434E).copy(alpha = fade)
    val steelHighlight = Color(0xFF5C7280).copy(alpha = fade * 0.75f)
    val accent = if (seed % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF1E8A)
    val secondaryAccent = if (seed % 2 == 0) Color(0xFFFF1E8A) else Color(0xFF00E5FF)

    // Soft additive wet-asphalt reflection bloom cast across the highway beneath the neon gantry
    if (s >= 0.09f) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.34f * fade), accent.copy(alpha = 0.10f * fade), Color.Transparent),
                center = Offset(x, y - 4f * s),
                radius = halfSpan * 0.90f
            ),
            topLeft = Offset(x - halfSpan * 0.90f, y - 26f * s),
            size = Size(halfSpan * 1.80f, 48f * s),
            blendMode = BlendMode.Screen
        )
    }

    // Twin vertical steel truss columns with concrete footings & metallic sheen
    val leftColX = x - halfSpan
    val rightColX = x + halfSpan
    for (colX in floatArrayOf(leftColX, rightColX)) {
        drawRect(Color(0xFF10161C).copy(alpha = fade), Offset(colX - postW * 0.72f, y - 22f * s), Size(postW * 1.44f, 22f * s))
        drawRect(steelDark, Offset(colX - postW * 0.5f, topY), Size(postW, postH))
        drawRect(steelHighlight, Offset(colX - postW * 0.36f, topY), Size(postW * 0.22f, postH))
        // Diagonal lattice braces on columns when close enough
        if (s >= 0.14f) {
            val strutW = (2.2f * s).coerceAtLeast(1f)
            val segs = 6
            val stepH = postH / segs
            for (i in 0 until segs) {
                val y0 = topY + i * stepH
                val y1 = y0 + stepH
                drawLine(steelMid, Offset(colX - postW * 0.45f, y0), Offset(colX + postW * 0.45f, y1), strokeWidth = strutW)
                drawLine(steelMid, Offset(colX + postW * 0.45f, y0), Offset(colX - postW * 0.45f, y1), strokeWidth = strutW)
            }
        }
    }

    // Overhead horizontal steel truss bridge (top & bottom chords + cross-bracing)
    val spanW = halfSpan * 2f + postW
    val spanLeft = leftColX - postW * 0.5f
    drawRect(steelDark, Offset(spanLeft, topY), Size(spanW, 9f * s))
    drawRect(steelDark, Offset(spanLeft, topY + beamH - 9f * s), Size(spanW, 9f * s))
    drawRect(steelHighlight, Offset(spanLeft, topY + 2f * s), Size(spanW, 3f * s))
    if (s >= 0.12f) {
        val trussCount = 10
        val cellW = spanW / trussCount
        val strutW = (2.0f * s).coerceAtLeast(1f)
        for (i in 0 until trussCount) {
            val cx0 = spanLeft + i * cellW
            val cx1 = cx0 + cellW
            drawLine(steelMid, Offset(cx0, topY + 6f * s), Offset(cx1, topY + beamH - 6f * s), strokeWidth = strutW)
            drawLine(steelMid, Offset(cx1, topY + 6f * s), Offset(cx0, topY + beamH - 6f * s), strokeWidth = strutW)
        }
    }

    // Glowing overhead Tokyo Expressway neon display box with additive outer aura
    val signW = halfSpan * 1.18f
    val signH = beamH + 22f * s
    val signLeft = x - signW * 0.5f
    val signTop = topY - 12f * s
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.48f * fade), accent.copy(alpha = 0.14f * fade), Color.Transparent),
            center = Offset(x, signTop + signH * 0.5f),
            radius = signW * 0.78f
        ),
        topLeft = Offset(signLeft - 28f * s, signTop - 24f * s),
        size = Size(signW + 56f * s, signH + 48f * s),
        blendMode = BlendMode.Screen
    )
    drawRect(Color(0xFF070E18).copy(alpha = fade), Offset(signLeft, signTop), Size(signW, signH))
    drawRect(accent.copy(alpha = fade), Offset(signLeft, signTop), Size(signW, 5.5f * s))
    drawRect(accent.copy(alpha = fade), Offset(signLeft, signTop + signH - 5.5f * s), Size(signW, 5.5f * s))
    // Express lane glowing indicator chevrons / bars inside the sign panel
    val barY = signTop + signH * 0.34f
    drawRect(Color(0xFFE0F7FA).copy(alpha = 0.90f * fade), Offset(signLeft + signW * 0.12f, barY), Size(signW * 0.42f, 9f * s))
    drawRect(secondaryAccent.copy(alpha = 0.92f * fade), Offset(signLeft + signW * 0.62f, barY), Size(signW * 0.26f, 9f * s))
    drawRect(accent.copy(alpha = 0.55f * fade), Offset(signLeft + signW * 0.12f, barY + 16f * s), Size(signW * 0.76f, 5f * s))
}

private fun DrawScope.drawDetailedBillboard(
    x: Float,
    y: Float,
    s: Float,
    isNitro: Boolean,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?
) {
    val bmp = if (isNitro) sprites?.billboardNitro else sprites?.billboardRash
    val isNight = theme.isNight
    if (bmp != null) {
        val totalW = 420f * s
        val aspect = bmp.height.toFloat() / bmp.width.toFloat().coerceAtLeast(1f)
        val totalH = totalW * aspect
        val dstW = totalW.roundToInt().coerceAtLeast(1)
        val dstH = totalH.roundToInt().coerceAtLeast(1)

        if (s >= 0.08f) {
            drawSoftPenumbraOval(
                left = x - totalW * 0.58f,
                top = y - 11f * s,
                width = totalW * 1.06f,
                height = 23f * s,
                baseColor = Color(0xFF0A0D10),
                alpha = ((1f - fogFactor * 0.6f) * distFade * 0.54f).coerceIn(0f, 0.52f)
            )
        }
        if (isNight) {
            val accent = if (isNitro) Color(0xFF00E5FF) else Color(0xFFFF6D00)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.36f * distFade), accent.copy(alpha = 0.08f * distFade), Color.Transparent),
                    center = Offset(x, y - totalH * 0.66f),
                    radius = totalW * 0.72f
                ),
                radius = totalW * 0.72f,
                center = Offset(x, y - totalH * 0.66f),
                blendMode = BlendMode.Screen
            )
        }
        val filter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.48f).coerceIn(0f, 0.52f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null
        drawImage(
            image = bmp,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bmp.width, bmp.height),
            dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 4f * s).roundToInt()),
            dstSize = IntSize(dstW, dstH),
            alpha = distFade,
            colorFilter = filter,
            filterQuality = FilterQuality.Medium
        )
        return
    }

    val bW = 300f * s
    val bH = 150f * s
    val poleH = 155f * s
    drawRect(Color(0xFF37474F), Offset(x - bW * 0.36f, y - poleH), Size(15f * s, poleH))
    drawRect(Color(0xFF37474F), Offset(x + bW * 0.36f - 15f * s, y - poleH), Size(15f * s, poleH))

    val accent = if (isNitro) Color(0xFF00E5FF) else Color(0xFFFF5722)
    val panelBg = if (isNitro) Color(0xFF0D2847) else Color(0xFF1D171C)
    if (isNight) {
        drawRect(accent.copy(alpha = 0.22f), Offset(x - bW * 0.56f, y - poleH - bH - 12f * s), Size(bW * 1.12f, bH + 24f * s))
    }
    drawRect(Color(0xFF263238), Offset(x - bW * 0.52f, y - poleH - bH - 5f * s), Size(bW * 1.04f, bH + 10f * s))
    drawRect(panelBg, Offset(x - bW * 0.48f, y - poleH - bH), Size(bW * 0.96f, bH))
    drawRect(accent, Offset(x - bW * 0.48f, y - poleH - bH), Size(bW * 0.96f, 18f * s))
    drawRect(Color(0xFFFFD600), Offset(x - bW * 0.32f, y - poleH - bH * 0.58f), Size(bW * 0.64f, 22f * s))
    drawRect(Color(0xFFE0E0E0), Offset(x - bW * 0.24f, y - poleH - bH * 0.34f), Size(bW * 0.48f, 12f * s))
}

private fun DrawScope.drawDetailedStreetLamp(
    x: Float,
    y: Float,
    s: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    onRightSide: Boolean = false
) {
    // Highway cobra-head streetlight ~4.6m tall; overhangs toward road from both sides
    val lH = 515f * s
    val isNight = theme.isNight
    val lampBmp = sprites?.streetLamp
    if (lampBmp != null) {
        val aspect = lampBmp.width.toFloat() / lampBmp.height.toFloat().coerceAtLeast(1f)
        val lW = lH * aspect
        val dstW = lW.roundToInt().coerceAtLeast(1)
        val dstH = lH.roundToInt().coerceAtLeast(1)
        // Base of pole in sprite is at ~26% from left edge -> anchor pole base right at x
        val baseOffsetX = lW * 0.26f
        val headOffsetX = if (onRightSide) -(lW * 0.56f) else (lW * 0.56f)
        val headY = y - lH * 0.94f

        if (isNight) {
            val glowAlpha = ((1f - fogFactor * 0.5f) * distFade).coerceIn(0f, 1f)
            // Volumetric rain-mist light cone descending from luminaire head onto wet highway
            if (s >= 0.13f) {
                scratchSceneryPath.rewind()
                scratchSceneryPath.moveTo(x + headOffsetX - 18f * s, headY + 4f * s)
                scratchSceneryPath.lineTo(x + headOffsetX + 18f * s, headY + 4f * s)
                scratchSceneryPath.lineTo(x + headOffsetX + 118f * s, y)
                scratchSceneryPath.lineTo(x + headOffsetX - 118f * s, y)
                scratchSceneryPath.close()
                drawPath(
                    path = scratchSceneryPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0x28FFF59D).copy(alpha = 0.22f * glowAlpha),
                            Color(0x10FFD54F).copy(alpha = 0.10f * glowAlpha),
                            Color.Transparent
                        ),
                        startY = headY,
                        endY = y
                    ),
                    blendMode = BlendMode.Screen
                )
            }
            // Additive luminaire halo + warm downward light pool on wet asphalt
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xDDFFF8C4).copy(alpha = glowAlpha), Color(0x55FFD54F).copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(x + headOffsetX, headY),
                    radius = 136f * s
                ),
                radius = 136f * s,
                center = Offset(x + headOffsetX, headY),
                blendMode = BlendMode.Screen
            )
            if (s >= 0.11f) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x48FFE082).copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(x + headOffsetX, y - 4f * s),
                        radius = 148f * s
                    ),
                    topLeft = Offset(x + headOffsetX - 148f * s, y - 24f * s),
                    size = Size(296f * s, 46f * s),
                    blendMode = BlendMode.Screen
                )
            }
        } else if (s >= 0.08f) {
            drawOval(
                color = Color(0x520B0E12).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.45f)),
                topLeft = Offset(x - 62f * s, y - 5f * s),
                size = Size(72f * s, 11f * s)
            )
        }

        val filter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.50f).coerceIn(0f, 0.54f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null

        if (onRightSide) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(x, y))
            }) {
                drawImage(
                    image = lampBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(lampBmp.width, lampBmp.height),
                    dstOffset = IntOffset((x - baseOffsetX).roundToInt(), (y - dstH + 4f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = distFade,
                    colorFilter = filter,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = lampBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(lampBmp.width, lampBmp.height),
                dstOffset = IntOffset((x - baseOffsetX).roundToInt(), (y - dstH + 4f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = distFade,
                colorFilter = filter,
                filterQuality = FilterQuality.Medium
            )
        }
        return
    }

    val lW = 14f * s
    drawRect(Color(0xFF546E7A), Offset(x - lW * 0.5f, y - lH), Size(lW, lH))
    drawLine(
        color = Color(0xFF78909C),
        start = Offset(x, y - lH),
        end = Offset(x + 64f * s, y - lH - 14f * s),
        strokeWidth = 9f * s
    )
    if (isNight) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xAAFFF59D), Color(0x33FFD54F), Color.Transparent),
                center = Offset(x + 64f * s, y - lH - 8f * s),
                radius = 110f * s
            ),
            radius = 110f * s,
            center = Offset(x + 64f * s, y - lH - 8f * s)
        )
    }
    drawOval(Color(0xFFFFF9C4), Offset(x + 44f * s, y - lH - 17f * s), Size(38f * s, 16f * s))
}

private fun DrawScope.drawParkedPatrolCar(
    x: Float,
    y: Float,
    s: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    vanishingX: Float = x,
    horizonY: Float = 0f,
    roadCurve: Float = 0f,
    perspectiveElevationT: Float = 1f
) {
    val isNight = theme.isNight
    val fogAlpha = ((1f - fogFactor * 0.42f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return
    val blink = (System.currentTimeMillis() / 160) % 2 == 0L
    val leftGlow = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
    val rightGlow = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
    val isFar = s < 0.28f

    if (sprites != null) {
        // Match calibrated CarType.POLICE_CRUISER rear height (162f) with 4-tier 3D-to-2D PBR sheets
        val policeBaseHeight = 162f
        val nearSheet = sprites.carPoliceRearSheet
        val activeSheet = selectCarPitchTierSheet(
            sprites = sprites,
            carType = CarType.POLICE_CRUISER,
            isOncoming = false,
            perspectiveElevationT = perspectiveElevationT,
            nearSheet = nearSheet
        )
        val useSheet = activeSheet.isUsableSheet()
        val hasBakedShadow = useSheet && activeSheet.hasBakedShadow
        val fillRatio = if (useSheet) 106f / 168f else 1f
        val frameIndex = if (useSheet && activeSheet.frameCount > 1) 1 else 0
        val flipX = useSheet && frameIndex > 0 && x > vanishingX

        val refTargetH = (policeBaseHeight / fillRatio) * s
        val refAspect = if (useSheet && nearSheet.frameHeight > 0) {
            nearSheet.frameWidth.toFloat() / nearSheet.frameHeight.toFloat()
        } else {
            sprites.carPolice.width.toFloat() / sprites.carPolice.height.toFloat()
        }
        val refTargetW = refTargetH * refAspect

        val targetH: Float
        val targetW: Float
        val tierHeightRatio: Float
        if (useSheet && activeSheet !== nearSheet) {
            val nearWN = nearSheet.frameOpaqueWidthNorm
            val nearHN = nearSheet.frameOpaqueHeightNorm
            val activeWN = activeSheet.frameOpaqueWidthNorm
            val activeHN = activeSheet.frameOpaqueHeightNorm
            val nearW0 = if (nearWN != null && nearWN.isNotEmpty() && nearWN[0] > 0.02f) nearWN[0] else 0.42f
            val nearH0 = if (nearHN != null && nearHN.isNotEmpty() && nearHN[0] > 0.02f) nearHN[0] else fillRatio
            val activeW0 = if (activeWN != null && activeWN.isNotEmpty() && activeWN[0] > 0.02f) activeWN[0] else nearW0
            val activeH0 = if (activeHN != null && activeHN.isNotEmpty() && activeHN[0] > 0.02f) activeHN[0] else nearH0
            val activeAspect = activeSheet.frameWidth.toFloat() / activeSheet.frameHeight.toFloat()
            val nearOpaqueW = refTargetW * nearW0
            val nearOpaqueH = refTargetH * nearH0
            val widthMatchedH = (nearOpaqueW / activeW0) / activeAspect
            tierHeightRatio = if (nearOpaqueH > 0.01f) {
                ((widthMatchedH * activeH0) / nearOpaqueH).coerceIn(0.62f, 1.08f)
            } else {
                0.90f
            }
            targetH = (tierHeightRatio * nearOpaqueH) / activeH0
            targetW = targetH * activeAspect
        } else {
            tierHeightRatio = 1f
            targetH = refTargetH
            targetW = refTargetW
        }
        if (targetH < 2.5f) return

        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val bodyH = policeBaseHeight * s * tierHeightRatio
        val bottomMarginNorm = if (useSheet) {
            val margins = activeSheet.frameBottomMarginNorm
            if (margins != null && frameIndex in margins.indices) {
                margins[frameIndex]
            } else {
                4f / activeSheet.frameHeight.toFloat()
            }
        } else {
            0f
        }
        val groundPinOffsetY = if (useSheet) targetH * bottomMarginNorm else 0f

        val spriteImage = if (useSheet) activeSheet.bitmap else sprites.carPolice
        val spriteSrcOffset = if (useSheet) {
            IntOffset(frameIndex * activeSheet.frameWidth, 0)
        } else {
            IntOffset.Zero
        }
        val spriteSrcSize = if (useSheet) {
            IntSize(activeSheet.frameWidth, activeSheet.frameHeight)
        } else {
            IntSize(sprites.carPolice.width, sprites.carPolice.height)
        }

        // Skip synthetic shadow when the 3D-to-2D PBR sheet already carries a baked ground shadow
        if (!hasBakedShadow) {
            val shadowShiftX = -targetW * 0.11f
            if (isFar) {
                drawOval(
                    color = Color(0x88000000).copy(alpha = 0.55f * fogAlpha),
                    topLeft = Offset(x + shadowShiftX - targetW * 0.50f, y - 7f * s),
                    size = Size(targetW * 1.04f, 14f * s)
                )
            } else {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xC0000000), Color(0x55000000), Color.Transparent),
                        center = Offset(x + shadowShiftX, y + 1f * s),
                        radius = targetW * 0.62f
                    ),
                    topLeft = Offset(x + shadowShiftX - targetW * 0.58f, y - 9f * s),
                    size = Size(targetW * 1.16f, 20f * s),
                    alpha = fogAlpha
                )
            }
        }

        val fogFilter = if (fogFactor > 0.05f) {
            val fogTint = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.55f))
            ColorFilter.tint(fogTint, BlendMode.Modulate)
        } else null
        val perspMatrix = if (!hasBakedShadow && horizonY > 0f && y > horizonY + 8f) {
            buildHorizonPerspectiveMatrix(
                screenX = x,
                groundY = y,
                vanishingX = vanishingX,
                horizonY = horizonY,
                spriteW = targetW,
                spriteH = bodyH,
                depthFactor = 0.14f,
                curveTangent = roadCurve,
                topTaper = 0.92f
            )
        } else null

        withTransform({
            translate(left = x, top = y)
            if (perspMatrix != null) {
                transform(perspMatrix)
            }
        }) {
            val spriteSunSign = if (flipX) -1f else 1f
            if (flipX || groundPinOffsetY != 0f) {
                withTransform({
                    if (groundPinOffsetY != 0f) {
                        translate(left = 0f, top = groundPinOffsetY)
                    }
                    if (flipX) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = spriteImage,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = fogAlpha,
                        colorFilter = fogFilter,
                        sunLocalSign = spriteSunSign,
                        isNight = isNight,
                        enableRelight = !isFar && !hasBakedShadow,
                        highlightStrength = 0.14f,
                        shadowStrength = 0.18f,
                        srcOffset = spriteSrcOffset,
                        srcSize = spriteSrcSize
                    )
                }
            } else {
                drawDirectionalLitSprite(
                    image = spriteImage,
                    dstW = dstW,
                    dstH = dstH,
                    alpha = fogAlpha,
                    colorFilter = fogFilter,
                    sunLocalSign = 1f,
                    isNight = isNight,
                    enableRelight = !isFar && !hasBakedShadow,
                    highlightStrength = 0.14f,
                    shadowStrength = 0.18f,
                    srcOffset = spriteSrcOffset,
                    srcSize = spriteSrcSize
                )
            }

            val nearFaceW = if (useSheet) refTargetW * 0.532f else targetW

            // Taillight standby glow + synchronized flashing emergency roof lightbar bloom
            if (!isFar) {
                val tailAlpha = (if (isNight) 0.52f else 0.24f) * fogAlpha
                val tailY = -bodyH * 0.36f
                val tailSpan = nearFaceW * 0.35f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF2A2A).copy(alpha = tailAlpha), Color.Transparent),
                        center = Offset(-tailSpan, tailY),
                        radius = 16f * s
                    ),
                    radius = 16f * s,
                    center = Offset(-tailSpan, tailY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF2A2A).copy(alpha = tailAlpha), Color.Transparent),
                        center = Offset(tailSpan, tailY),
                        radius = 16f * s
                    ),
                    radius = 16f * s,
                    center = Offset(tailSpan, tailY)
                )
            }

            val barY = -bodyH * 0.94f
            val barAlpha = (if (isNight) 0.58f else 0.36f) * fogAlpha
            val barHalfSpan = nearFaceW * 0.14f
            if (isFar) {
                drawCircle(leftGlow.copy(alpha = barAlpha * 0.7f), 14f * s, Offset(-barHalfSpan, barY))
                drawCircle(rightGlow.copy(alpha = barAlpha * 0.7f), 14f * s, Offset(barHalfSpan, barY))
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(leftGlow.copy(alpha = barAlpha), Color.Transparent),
                        center = Offset(-barHalfSpan, barY),
                        radius = 22f * s
                    ),
                    radius = 22f * s,
                    center = Offset(-barHalfSpan, barY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(rightGlow.copy(alpha = barAlpha), Color.Transparent),
                        center = Offset(barHalfSpan, barY),
                        radius = 22f * s
                    ),
                    radius = 22f * s,
                    center = Offset(barHalfSpan, barY)
                )
            }
        }
        return
    }

    val carW = 115f * s
    val carH = 54f * s
    drawOval(Color(0x77000000), Offset(x - carW * 0.56f, y - 9f * s), Size(carW * 1.12f, 18f * s))
    drawRoundRect(Color(0xFF141416), Offset(x - carW * 0.45f, y - 22f * s), Size(18f * s, 22f * s), CornerRadius(4f * s, 4f * s))
    drawRoundRect(Color(0xFF141416), Offset(x + carW * 0.45f - 18f * s, y - 22f * s), Size(18f * s, 22f * s), CornerRadius(4f * s, 4f * s))
    drawRoundRect(Color(0xFF1A1E24), Offset(x - carW * 0.48f, y - carH * 0.85f), Size(carW * 0.96f, carH * 0.65f), CornerRadius(8f * s, 8f * s))
    drawRect(Color(0xFFECEFF1), Offset(x - carW * 0.44f, y - carH * 0.8f), Size(carW * 0.88f, carH * 0.34f))
    val cabinPath = Path().apply {
        moveTo(x - carW * 0.38f, y - carH * 0.84f)
        lineTo(x - carW * 0.28f, y - carH * 1.24f)
        lineTo(x + carW * 0.28f, y - carH * 1.24f)
        lineTo(x + carW * 0.38f, y - carH * 0.84f)
        close()
    }
    drawPath(cabinPath, Color(0xFF1E293B))
    if (isNight || blink) {
        drawCircle(leftGlow.copy(alpha = 0.32f), 26f * s, Offset(x - 14f * s, y - carH * 1.32f))
        drawCircle(rightGlow.copy(alpha = 0.32f), 26f * s, Offset(x + 14f * s, y - carH * 1.32f))
    }
    drawRoundRect(leftGlow, Offset(x - 20f * s, y - carH * 1.35f), Size(18f * s, 9f * s), CornerRadius(3f * s, 3f * s))
    drawRoundRect(rightGlow, Offset(x + 2f * s, y - carH * 1.35f), Size(18f * s, 9f * s), CornerRadius(3f * s, 3f * s))
}

private fun DrawScope.drawSpectatorCrowd(
    prop: SceneryProp,
    x: Float,
    y: Float,
    s: Float,
    roadHalfW: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    raceStarted: Boolean,
    goBannerTimer: Float,
    animTime: Float
) {
    val hitT = if (prop.isHit) prop.hitTimer.coerceIn(0f, 2.2f) else 0f
    val spectatorsGone = prop.isHit && hitT >= 2.2f
    val hitFade = if (prop.isHit && hitT > 1.35f) {
        (1f - ((hitT - 1.35f) / 0.85f)).coerceIn(0f, 1f)
    } else 1f
    val baseFogAlpha = ((1f - fogFactor * 0.42f) * distFade).coerceIn(0f, 1f)
    if (baseFogAlpha <= 0.02f) return
    val spectatorAlpha = (baseFogAlpha * hitFade).coerceIn(0f, 1f)

    // Staggered cheering cadence across stands; kicks into high gear on GO! and near Finish
    val excitement = if (raceStarted) {
        if (goBannerTimer > 0f) 1.52f else 1.24f
    } else {
        0.96f
    }
    val isFar = s < 0.25f
    val fogFilter = if (fogFactor > 0.05f) {
        val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.46f).coerceIn(0f, 0.52f))
        ColorFilter.tint(tintCol, BlendMode.Modulate)
    } else null

    // Facing inward toward road: left shoulder (offsetX < 0) normal, right shoulder (offsetX > 0) flipX=true
    val flipX = prop.offsetX > 0f

    val variants = sprites?.spectatorVariants
    val cheerSheet = if (!variants.isNullOrEmpty()) {
        val variantIdx = ((prop.variant % variants.size) + variants.size) % variants.size
        variants[variantIdx] ?: sprites.spectatorCheerSheet
    } else {
        sprites?.spectatorCheerSheet
    }

    // Animated varied cheering spectators standing behind the continuous 3D roadside barrier
    if (!spectatorsGone && spectatorAlpha > 0.02f) {
        val flyX = if (prop.isHit) prop.hitVelX * hitT * roadHalfW else 0f
        val rawArc = if (prop.isHit) (prop.hitVelY * hitT - 3.1f * hitT * hitT).coerceAtLeast(0f) else 0f
        val flyLiftY = rawArc * 185f * s
        val flySpinDeg = if (prop.isHit) prop.hitSpinDeg * hitT else 0f
        val spectatorBaseX = x

        if (cheerSheet != null && cheerSheet.frameWidth > 0 && cheerSheet.frameHeight > 0) {
            val cadenceHz = if (cheerSheet.frameCount <= 2) 3.2f else 5.2f
            val rawPhase = animTime * cadenceHz * excitement + prop.phaseOffset
            val frameCycle = ((rawPhase % cheerSheet.frameCount) + cheerSheet.frameCount) % cheerSheet.frameCount
            val frameIdx = frameCycle.toInt().coerceIn(0, cheerSheet.frameCount - 1)
            val specH = 224f * s
            val specW = specH * (cheerSheet.frameWidth.toFloat() / cheerSheet.frameHeight.toFloat())
            val dstW = specW.roundToInt().coerceAtLeast(1)
            val dstH = specH.roundToInt().coerceAtLeast(1)
            val margins = cheerSheet.frameBottomMarginNorm
            val marginNorm = if (margins != null && frameIdx in margins.indices) margins[frameIdx] else 0.04f
            val groundPinY = if (cheerSheet.hasBakedShadow && !prop.isHit) specH * marginNorm else 0f

            if (prop.isHit && s >= 0.06f) {
                val airShrink = (1f - (rawArc * 0.35f)).coerceIn(0.42f, 1f)
                val shW = specW * 0.68f * airShrink
                val shH = 14f * s * airShrink
                drawOval(
                    color = Color(0x660B100A).copy(alpha = (0.45f * airShrink * hitFade * distFade).coerceIn(0f, 0.45f)),
                    topLeft = Offset(spectatorBaseX + flyX - shW * 0.5f, y - shH * 0.5f),
                    size = Size(shW, shH)
                )
            }

            val cheerPulse = if (isFar || prop.isHit) 0f else abs(sin(animTime * 6.4f * excitement + prop.phaseOffset * 2.1f))
            val stretchY = 1f + cheerPulse * 0.024f
            val swayDeg = if (isFar || prop.isHit) 0f else sin(animTime * 4.0f * excitement + prop.phaseOffset * 1.7f) * 1.4f

            withTransform({
                translate(left = spectatorBaseX + flyX, top = y - flyLiftY + groundPinY)
                if (prop.isHit) {
                    rotate(degrees = flySpinDeg, pivot = Offset(0f, -dstH * 0.5f))
                }
                if (flipX || stretchY != 1f) {
                    scale(scaleX = if (flipX) -1f else 1f, scaleY = stretchY, pivot = Offset.Zero)
                }
                if (swayDeg != 0f) {
                    rotate(degrees = swayDeg, pivot = Offset.Zero)
                }
            }) {
                drawDirectionalLitSprite(
                    image = cheerSheet.bitmap,
                    dstW = dstW,
                    dstH = dstH,
                    alpha = spectatorAlpha,
                    colorFilter = fogFilter,
                    sunLocalSign = if (flipX) -1f else 1f,
                    isNight = theme.isNight,
                    enableRelight = !isFar,
                    highlightStrength = 0.14f,
                    shadowStrength = 0.18f,
                    srcOffset = IntOffset(frameIdx * cheerSheet.frameWidth, 0),
                    srcSize = IntSize(cheerSheet.frameWidth, cheerSheet.frameHeight)
                )
            }
        } else {
            val fallbackBmp = sprites?.spectatorCrowdSide ?: sprites?.spectatorCrowd
            val targetW = 240f * s
            val aspect = if (fallbackBmp != null) fallbackBmp.width.toFloat() / fallbackBmp.height.toFloat() else 1.25f
            val targetH = targetW / aspect
            if (fallbackBmp != null) {
                val dstW = targetW.roundToInt().coerceAtLeast(1)
                val dstH = targetH.roundToInt().coerceAtLeast(1)
                withTransform({
                    translate(left = spectatorBaseX + flyX, top = y - flyLiftY)
                    if (prop.isHit) {
                        rotate(degrees = flySpinDeg, pivot = Offset(0f, -dstH * 0.5f))
                    }
                    if (flipX) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = fallbackBmp,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = spectatorAlpha,
                        colorFilter = fogFilter,
                        sunLocalSign = if (flipX) -1f else 1f,
                        isNight = theme.isNight,
                        enableRelight = !isFar,
                        highlightStrength = 0.14f,
                        shadowStrength = 0.18f
                    )
                }
            } else {
                drawRect(
                    Color(0xFF90A4AE).copy(alpha = spectatorAlpha),
                    Offset(spectatorBaseX + flyX - targetW * 0.46f, y - flyLiftY - targetH * 0.55f),
                    Size(targetW * 0.92f, targetH * 0.55f)
                )
            }
        }
    }
}

private fun DrawScope.drawStartFlagMarshal(
    prop: SceneryProp,
    x: Float,
    y: Float,
    s: Float,
    roadHalfW: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    raceStarted: Boolean,
    countdownStage: Int,
    goBannerTimer: Float,
    isStartMarshalWaving: Boolean,
    animTime: Float
) {
    val hitT = if (prop.isHit) prop.hitTimer.coerceIn(0f, 2.2f) else 0f
    if (prop.isHit && hitT >= 2.2f) return
    val hitFade = if (prop.isHit && hitT > 1.35f) {
        (1f - ((hitT - 1.35f) / 0.85f)).coerceIn(0f, 1f)
    } else 1f
    val fogAlpha = ((1f - fogFactor * 0.40f) * distFade * hitFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    val isFar = s < 0.22f
    val flipX = prop.offsetX > 0f
    val flyX = if (prop.isHit) prop.hitVelX * hitT * roadHalfW else 0f
    val rawArc = if (prop.isHit) (prop.hitVelY * hitT - 3.1f * hitT * hitT).coerceAtLeast(0f) else 0f
    val flyLiftY = rawArc * 185f * s
    val flySpinDeg = if (prop.isHit) prop.hitSpinDeg * hitT else 0f

    val fogFilter = if (fogFactor > 0.05f) {
        val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.50f))
        ColorFilter.tint(tintCol, BlendMode.Modulate)
    } else null

    val marshalSheet = sprites?.marshalWaveSheet
    if (marshalSheet != null && marshalSheet.frameWidth > 0 && marshalSheet.frameHeight > 0) {
        val shouldWave = isStartMarshalWaving || !raceStarted || goBannerTimer > 0f
        val waveRate = when {
            goBannerTimer > 0f -> 10.5f
            !raceStarted && countdownStage <= 1 -> 8.5f
            else -> 6.8f
        }
        val frameIdx = if (shouldWave && !prop.isHit) {
            (((animTime * waveRate).toInt() % marshalSheet.frameCount) + marshalSheet.frameCount) % marshalSheet.frameCount
        } else 0

        val targetH = 220f * s
        val aspect = marshalSheet.frameWidth.toFloat() / marshalSheet.frameHeight.toFloat()
        val targetW = targetH * aspect
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val margins = marshalSheet.frameBottomMarginNorm
        val marginNorm = if (margins != null && frameIdx in margins.indices) margins[frameIdx] else 0.04f
        val groundPinY = if (marshalSheet.hasBakedShadow && !prop.isHit) targetH * marginNorm else 0f

        if (prop.isHit && s >= 0.06f) {
            val airShrink = (1f - (rawArc * 0.35f)).coerceIn(0.42f, 1f)
            val shW = targetW * 0.65f * airShrink
            val shH = 14f * s * airShrink
            drawOval(
                color = Color(0x700B100A).copy(alpha = ((1f - fogFactor * 0.6f) * distFade * hitFade * airShrink).coerceIn(0f, 0.56f)),
                topLeft = Offset(x + flyX - shW * 0.5f, y - shH * 0.5f),
                size = Size(shW, shH)
            )
        }

        val waveDeg = if (prop.isHit || !shouldWave) 0f else sin(animTime * waveRate * 1.15f) * 3.2f
        val lungeScaleY = if (prop.isHit || !shouldWave) 1f else 1f + abs(sin(animTime * waveRate * 1.15f)) * 0.022f

        withTransform({
            translate(left = x + flyX, top = y - flyLiftY + groundPinY)
            if (prop.isHit) {
                rotate(degrees = flySpinDeg, pivot = Offset(0f, -dstH * 0.5f))
            }
            if (flipX || lungeScaleY != 1f) {
                scale(scaleX = if (flipX) -1f else 1f, scaleY = lungeScaleY, pivot = Offset.Zero)
            }
            if (waveDeg != 0f) {
                rotate(degrees = waveDeg, pivot = Offset.Zero)
            }
        }) {
            drawDirectionalLitSprite(
                image = marshalSheet.bitmap,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = if (flipX) -1f else 1f,
                isNight = theme.isNight,
                enableRelight = !isFar,
                highlightStrength = 0.16f,
                shadowStrength = 0.18f,
                srcOffset = IntOffset(frameIdx * marshalSheet.frameWidth, 0),
                srcSize = IntSize(marshalSheet.frameWidth, marshalSheet.frameHeight)
            )
        }
    } else {
        drawRect(Color(0xFFFF6D00).copy(alpha = fogAlpha), Offset(x + flyX - 12f * s, y - flyLiftY - 150f * s), Size(24f * s, 150f * s))
    }
}

private fun DrawScope.drawFinishFlagMarshal(
    prop: SceneryProp,
    x: Float,
    y: Float,
    s: Float,
    roadHalfW: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    animTime: Float
) {
    val hitT = if (prop.isHit) prop.hitTimer.coerceIn(0f, 2.2f) else 0f
    if (prop.isHit && hitT >= 2.2f) return
    val hitFade = if (prop.isHit && hitT > 1.35f) {
        (1f - ((hitT - 1.35f) / 0.85f)).coerceIn(0f, 1f)
    } else 1f
    val fogAlpha = ((1f - fogFactor * 0.40f) * distFade * hitFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    val isFar = s < 0.22f
    val flipX = prop.offsetX > 0f
    val flyX = if (prop.isHit) prop.hitVelX * hitT * roadHalfW else 0f
    val rawArc = if (prop.isHit) (prop.hitVelY * hitT - 3.1f * hitT * hitT).coerceAtLeast(0f) else 0f
    val flyLiftY = rawArc * 185f * s
    val flySpinDeg = if (prop.isHit) prop.hitSpinDeg * hitT else 0f

    val fogFilter = if (fogFactor > 0.05f) {
        val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.50f))
        ColorFilter.tint(tintCol, BlendMode.Modulate)
    } else null

    val marshalSheet = sprites?.marshalWaveSheet
    if (marshalSheet != null && marshalSheet.frameWidth > 0 && marshalSheet.frameHeight > 0) {
        val waveRate = 8.4f
        val frameIdx = if (!prop.isHit) {
            (((animTime * waveRate).toInt() % marshalSheet.frameCount) + marshalSheet.frameCount) % marshalSheet.frameCount
        } else 0
        val targetH = 220f * s
        val aspect = marshalSheet.frameWidth.toFloat() / marshalSheet.frameHeight.toFloat()
        val targetW = targetH * aspect
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val margins = marshalSheet.frameBottomMarginNorm
        val marginNorm = if (margins != null && frameIdx in margins.indices) margins[frameIdx] else 0.04f
        val groundPinY = if (marshalSheet.hasBakedShadow && !prop.isHit) targetH * marginNorm else 0f

        if (prop.isHit && s >= 0.06f) {
            val airShrink = (1f - (rawArc * 0.35f)).coerceIn(0.42f, 1f)
            val shW = targetW * 0.65f * airShrink
            val shH = 14f * s * airShrink
            drawOval(
                color = Color(0x700B100A).copy(alpha = ((1f - fogFactor * 0.6f) * distFade * hitFade * airShrink).coerceIn(0f, 0.56f)),
                topLeft = Offset(x + flyX - shW * 0.5f, y - shH * 0.5f),
                size = Size(shW, shH)
            )
        }

        val waveDeg = if (prop.isHit) 0f else sin(animTime * 8.4f) * 4.5f
        val lungeScaleY = if (prop.isHit) 1f else 1f + abs(sin(animTime * 8.4f)) * 0.026f

        withTransform({
            translate(left = x + flyX, top = y - flyLiftY + groundPinY)
            if (prop.isHit) {
                rotate(degrees = flySpinDeg, pivot = Offset(0f, -dstH * 0.5f))
            }
            if (flipX || lungeScaleY != 1f) {
                scale(scaleX = if (flipX) -1f else 1f, scaleY = lungeScaleY, pivot = Offset.Zero)
            }
            if (waveDeg != 0f) {
                rotate(degrees = waveDeg, pivot = Offset.Zero)
            }
        }) {
            drawDirectionalLitSprite(
                image = marshalSheet.bitmap,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = if (flipX) -1f else 1f,
                isNight = theme.isNight,
                enableRelight = !isFar,
                highlightStrength = 0.16f,
                shadowStrength = 0.18f,
                srcOffset = IntOffset(frameIdx * marshalSheet.frameWidth, 0),
                srcSize = IntSize(marshalSheet.frameWidth, marshalSheet.frameHeight)
            )
        }
    } else {
        drawRect(Color(0xFFFF6D00).copy(alpha = fogAlpha), Offset(x + flyX - 12f * s, y - flyLiftY - 150f * s), Size(24f * s, 150f * s))
    }
}

/**
 * Draws an HD rear-chase traffic vehicle (sedan, sports car, box truck, or police cruiser)
 * with realistic automotive proportions relative to motorcycles, dynamic paint tinting,
 * grounded asphalt contact shadow, puddle mist, and tail/emergency light blooms.
 */
fun DrawScope.drawDetailedTrafficCar(
    car: TrafficVehicle,
    x: Float,
    y: Float,
    scale: Float,
    isNight: Boolean,
    fogFactor: Float = 0f,
    fogColor: Color = Color(0xFF9EB4CE),
    sprites: WorldSpriteBundle? = null,
    inPuddleSpray: Float = 0f,
    animTime: Float = 0f,
    distanceAlpha: Float = 1f,
    vanishingX: Float = x,
    horizonY: Float = 0f,
    roadCurve: Float = 0f,
    lookaheadCurve: Float = roadCurve,
    relativeCameraX: Float = 0f,
    carTurnSheet: SpriteSheetStrip? = null,
    isSymmetricTurnSheet: Boolean = true,
    laneAngleDeg: Float = 0f,
    perspectiveElevationT: Float = 1f
) {
    if (distanceAlpha <= 0.02f || scale < 0.016f) return
    val s = scale.coerceIn(0.014f, 3.2f)
    val isFarDistant = s < 0.30f

    if (sprites != null) {
        // Calibrated real-world automotive proportions relative to 0.86x crouched rider (142.8f = ~1.4m):
        // Every car fills a realistic 65-75% of its lane width and is unmistakably larger than a motorcycle:
        // Sports Car ~1.26x, Sedan/Police/Taxi ~1.37x-1.42x, Pickup/SUV ~1.65x-1.70x, Minibus ~1.92x, Box Truck ~2.40x
        val bmp: ImageBitmap
        val baseHeight: Float
        if (car.isOncoming) {
            when (car.type) {
                CarType.SEDAN -> { bmp = sprites.carSedanFront; baseHeight = 196f }
                CarType.SPORTS_CAR -> { bmp = sprites.carSportsFront; baseHeight = 182f }
                CarType.SUV -> { bmp = sprites.carSuvFront; baseHeight = 242f }
                CarType.PICKUP -> { bmp = sprites.carPickupFront; baseHeight = 236f }
                CarType.MINIBUS -> { bmp = sprites.carMinibusFront; baseHeight = 272f }
                CarType.TAXI -> { bmp = sprites.carTaxiFront; baseHeight = 202f }
                CarType.TRUCK -> { bmp = sprites.carTruckFront; baseHeight = 340f }
                CarType.POLICE_CRUISER -> { bmp = sprites.carPoliceFront; baseHeight = 198f }
            }
        } else {
            when (car.type) {
                CarType.SEDAN -> { bmp = sprites.carSedan; baseHeight = 198f }
                CarType.SPORTS_CAR -> { bmp = sprites.carSports; baseHeight = 180f }
                CarType.SUV -> { bmp = sprites.carSuv; baseHeight = 244f }
                CarType.PICKUP -> { bmp = sprites.carPickup; baseHeight = 238f }
                CarType.MINIBUS -> { bmp = sprites.carMinibus; baseHeight = 276f }
                CarType.TAXI -> { bmp = sprites.carTaxi; baseHeight = 202f }
                CarType.TRUCK -> { bmp = sprites.carTruck; baseHeight = 344f }
                CarType.POLICE_CRUISER -> { bmp = sprites.carPolice; baseHeight = 198f }
            }
        }

        // Resolve Tier 3 Near (17.57°) reference sheet + fillRatio, then pick ONE solid pitch tier:
        // Tier 0 Far (4.2°, 48°) -> Tier 1 MidFar (8.8°, 40°) -> Tier 2 MidNear (13.2°, 35°) -> Tier 3 Near (17.57°, 30°).
        val nearTurnSheet: SpriteSheetStrip?
        val activeTurnSheet: SpriteSheetStrip?
        val effectiveSymmetric: Boolean
        val fillRatio: Float
        if (carTurnSheet != null) {
            nearTurnSheet = carTurnSheet
            activeTurnSheet = carTurnSheet
            effectiveSymmetric = isSymmetricTurnSheet
            fillRatio = when (car.type) {
                CarType.SEDAN, CarType.SPORTS_CAR, CarType.TAXI, CarType.POLICE_CRUISER -> 248f / 288f
                CarType.SUV -> if (carTurnSheet.hasBakedShadow) 120f / 168f else 256f / 288f
                CarType.PICKUP -> 256f / 288f
                CarType.MINIBUS -> 288f / 320f
                CarType.TRUCK -> 324f / 360f
            }
        } else {
            val resolvedNearSheet: SpriteSheetStrip
            when (car.type) {
                CarType.SEDAN -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carSedanFrontSheet else sprites.carSedanRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 105f / 168f else 101f / 168f
                }
                CarType.SPORTS_CAR -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carSportsFrontSheet else sprites.carSportsRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 106f / 168f else 92f / 168f
                }
                CarType.SUV -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carSuvFrontSheet else sprites.carSuvRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 127f / 168f else 120f / 168f
                }
                CarType.PICKUP -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carPickupFrontSheet else sprites.carPickupRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 119f / 168f else 120f / 168f
                }
                CarType.MINIBUS -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carMinibusFrontSheet else sprites.carMinibusRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 136f / 168f else 128f / 168f
                }
                CarType.TAXI -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carTaxiFrontSheet else sprites.carTaxiRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 109f / 168f else 103f / 168f
                }
                CarType.TRUCK -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carTruckFrontSheet else sprites.carTruckRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 131f / 168f else 118f / 168f
                }
                CarType.POLICE_CRUISER -> {
                    resolvedNearSheet = if (car.isOncoming) sprites.carPoliceFrontSheet else sprites.carPoliceRearSheet
                    effectiveSymmetric = true
                    fillRatio = if (car.isOncoming) 127f / 168f else 106f / 168f
                }
            }
            nearTurnSheet = resolvedNearSheet
            activeTurnSheet = selectCarPitchTierSheet(
                sprites = sprites,
                carType = car.type,
                isOncoming = car.isOncoming,
                perspectiveElevationT = perspectiveElevationT,
                nearSheet = resolvedNearSheet
            )
        }

        // Drive car turn angle directly from the projected screen-space lane tangent + lane-change steerYaw.
        // Clamp cleanly to the active tier's maxAngleDeg + 4° headroom (Far 52°, MidFar 44°, MidNear 39°, Near 34°).
        val absSpeed = abs(car.speed)
        val effectiveCurve = if (car.isCrashed) 0f else lookaheadCurve
        val steerAngleDeg = (if (car.isOncoming) -car.steerYaw else car.steerYaw) * 14f
        val maxYawDeg = if (activeTurnSheet != null && activeTurnSheet.rowCount > 1) {
            activeTurnSheet.maxAngleDeg + 4f
        } else {
            38f
        }
        val rawAngleDeg = if (car.isCrashed) {
            0f
        } else if (absSpeed < 8f) {
            laneAngleDeg.coerceIn(-maxYawDeg, maxYawDeg)
        } else {
            (laneAngleDeg + steerAngleDeg).coerceIn(-maxYawDeg, maxYawDeg)
        }
        val rawTurnVis = rawAngleDeg / 30f
        car.visualTurnYaw += (rawTurnVis - car.visualTurnYaw) * 0.36f
        val maxTurnVis = maxYawDeg / 30f
        val turnVis = car.visualTurnYaw.coerceIn(-maxTurnVis, maxTurnVis)
        val smoothedAngleDeg = turnVis * 30f
        val turnFrame = resolveCarTurnSheetFrame(
            sheet = activeTurnSheet,
            turnVis = turnVis,
            isSymmetric3Frame = effectiveSymmetric,
            smoothedAngleDeg = smoothedAngleDeg,
            wheelPhase = car.wheelPhase
        )
        val useSheet = turnFrame.useSheet && activeTurnSheet != null
        val hasBakedShadow = useSheet && activeTurnSheet != null && activeTurnSheet.hasBakedShadow

        val spriteImage: ImageBitmap
        val spriteSrcOffset: IntOffset
        val spriteSrcSize: IntSize
        val effectiveFill: Float
        if (useSheet && activeTurnSheet != null) {
            spriteImage = activeTurnSheet.bitmap
            spriteSrcOffset = IntOffset(
                turnFrame.frameIndex * activeTurnSheet.frameWidth,
                turnFrame.rowIndex * activeTurnSheet.frameHeight
            )
            spriteSrcSize = IntSize(activeTurnSheet.frameWidth, activeTurnSheet.frameHeight)
            effectiveFill = fillRatio
        } else {
            spriteImage = bmp
            spriteSrcOffset = IntOffset.Zero
            spriteSrcSize = IntSize(bmp.width, bmp.height)
            effectiveFill = 1f
        }

        // ---- Pitch-invariant opaque width pinning across all 4 solid tiers (zero allocation) ----
        // Track width is invariant to camera pitch, while higher pitch angles include more projected roof depth.
        // Pin straight-on (frame 0) opaque WIDTH of the active tier to the Near (17.57°) reference sheet so
        // horizontal car width stays 100% continuous with ZERO size jump when switching tiers.
        val refTargetH = (baseHeight / effectiveFill) * s
        val refSheet = nearTurnSheet ?: activeTurnSheet
        val refAspect = if (useSheet && refSheet != null && refSheet.frameHeight > 0) {
            refSheet.frameWidth.toFloat() / refSheet.frameHeight.toFloat()
        } else {
            spriteSrcSize.width.toFloat() / spriteSrcSize.height.toFloat()
        }
        val refTargetW = refTargetH * refAspect

        val targetH: Float
        val targetW: Float
        val tierHeightRatio: Float
        if (useSheet && activeTurnSheet != null && nearTurnSheet != null && activeTurnSheet !== nearTurnSheet) {
            val nearWN = nearTurnSheet.frameOpaqueWidthNorm
            val nearHN = nearTurnSheet.frameOpaqueHeightNorm
            val activeWN = activeTurnSheet.frameOpaqueWidthNorm
            val activeHN = activeTurnSheet.frameOpaqueHeightNorm
            val nearW0 = if (nearWN != null && nearWN.isNotEmpty() && nearWN[0] > 0.02f) nearWN[0] else 0.42f
            val nearH0 = if (nearHN != null && nearHN.isNotEmpty() && nearHN[0] > 0.02f) nearHN[0] else effectiveFill
            val activeW0 = if (activeWN != null && activeWN.isNotEmpty() && activeWN[0] > 0.02f) activeWN[0] else nearW0
            val activeH0 = if (activeHN != null && activeHN.isNotEmpty() && activeHN[0] > 0.02f) activeHN[0] else nearH0
            val activeAspect = activeTurnSheet.frameWidth.toFloat() / activeTurnSheet.frameHeight.toFloat()
            val nearOpaqueW = refTargetW * nearW0
            val nearOpaqueH = refTargetH * nearH0
            val widthMatchedH = (nearOpaqueW / activeW0) / activeAspect
            tierHeightRatio = if (nearOpaqueH > 0.01f) {
                ((widthMatchedH * activeH0) / nearOpaqueH).coerceIn(0.62f, 1.08f)
            } else {
                0.90f
            }
            targetH = (tierHeightRatio * nearOpaqueH) / activeH0
            targetW = targetH * activeAspect
        } else {
            tierHeightRatio = 1f
            targetH = refTargetH
            targetW = refTargetW
        }
        if (targetH < 2.5f) return

        val absTurn = abs(turnVis)
        val sideSign = if (turnVis >= 0f) 1f else -1f
        val yawRad = absTurn * 0.44f
        val faceScaleX = if (useSheet) 1f else cos(yawRad).coerceIn(0.84f, 1f)
        val faceW = targetW * faceScaleX
        val dstW = faceW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)

        // Light/detail anchor height matches the active pitch tier's physical body height
        val bodyH = baseHeight * s * tierHeightRatio
        val groundYLocal = 0f
        val bottomMarginNorm = if (useSheet && activeTurnSheet != null) {
            val margins = activeTurnSheet.frameBottomMarginNorm
            if (margins != null && turnFrame.frameIndex in margins.indices) {
                margins[turnFrame.frameIndex]
            } else {
                4f / spriteSrcSize.height.toFloat()
            }
        } else {
            0f
        }
        val groundPinOffsetY = if (useSheet) targetH * bottomMarginNorm else 0f
        val angleTier = if (!useSheet) {
            0
        } else if (activeTurnSheet != null && activeTurnSheet.rowCount > 1) {
            val frac = if (activeTurnSheet.frameCount > 1) {
                turnFrame.frameIndex.toFloat() / (activeTurnSheet.frameCount - 1).toFloat()
            } else {
                0f
            }
            when {
                frac >= 0.7f -> 2
                frac >= 0.25f -> 1
                else -> 0
            }
        } else if (effectiveSymmetric) {
            turnFrame.frameIndex.coerceIn(0, 2)
        } else {
            when (turnFrame.frameIndex) {
                2 -> 0
                1, 3 -> 1
                else -> 2
            }
        }
        val isStraightSheetFrame = useSheet && angleTier == 0

        val sideLengthRatio = when (car.type) {
            CarType.TRUCK -> 0.72f
            CarType.MINIBUS -> 0.62f
            CarType.PICKUP -> 0.58f
            CarType.SUV -> 0.52f
            CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> 0.50f
            CarType.SPORTS_CAR -> 0.48f
        }
        val sideProjW = if (useSheet) 0f else targetW * sideLengthRatio * sin(yawRad)
        val faceCenterOffsetX = if (!useSheet && absTurn > 0.04f) -sideSign * sideProjW * 0.34f else 0f

        val nearFaceCenterX: Float
        val nearFaceW: Float
        val shadowSpanW: Float
        if (useSheet) {
            val dirSign = sideSign
            val centerNorm: Float
            val spanNorm: Float
            val shadowSpanNorm: Float
            if (car.isOncoming) {
                when (car.type) {
                    CarType.SEDAN -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.520f; shadowSpanNorm = 0.56f }
                        1 -> { centerNorm = 0f; spanNorm = 0.525f; shadowSpanNorm = 0.58f }
                        else -> { centerNorm = -0.215f * dirSign; spanNorm = 0.450f; shadowSpanNorm = 0.88f }
                    }
                    CarType.SPORTS_CAR -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.598f; shadowSpanNorm = 0.64f }
                        1 -> { centerNorm = -0.055f * dirSign; spanNorm = 0.560f; shadowSpanNorm = 0.70f }
                        else -> { centerNorm = -0.215f * dirSign; spanNorm = 0.480f; shadowSpanNorm = 0.90f }
                    }
                    CarType.SUV -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.592f; shadowSpanNorm = 0.62f }
                        1 -> { centerNorm = -0.065f * dirSign; spanNorm = 0.540f; shadowSpanNorm = 0.68f }
                        else -> { centerNorm = -0.265f * dirSign; spanNorm = 0.450f; shadowSpanNorm = 0.92f }
                    }
                    CarType.PICKUP -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.517f; shadowSpanNorm = 0.56f }
                        1 -> { centerNorm = -0.155f * dirSign; spanNorm = 0.430f; shadowSpanNorm = 0.78f }
                        else -> { centerNorm = -0.245f * dirSign; spanNorm = 0.410f; shadowSpanNorm = 0.94f }
                    }
                    CarType.MINIBUS -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.491f; shadowSpanNorm = 0.53f }
                        1 -> { centerNorm = -0.045f * dirSign; spanNorm = 0.445f; shadowSpanNorm = 0.56f }
                        else -> { centerNorm = -0.290f * dirSign; spanNorm = 0.360f; shadowSpanNorm = 0.94f }
                    }
                    CarType.TAXI -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.535f; shadowSpanNorm = 0.58f }
                        1 -> { centerNorm = 0f; spanNorm = 0.555f; shadowSpanNorm = 0.60f }
                        else -> { centerNorm = -0.250f * dirSign; spanNorm = 0.450f; shadowSpanNorm = 0.94f }
                    }
                    CarType.TRUCK -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.450f; shadowSpanNorm = 0.48f }
                        1 -> { centerNorm = -0.150f * dirSign; spanNorm = 0.410f; shadowSpanNorm = 0.64f }
                        else -> { centerNorm = -0.235f * dirSign; spanNorm = 0.370f; shadowSpanNorm = 0.78f }
                    }
                    CarType.POLICE_CRUISER -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.540f; shadowSpanNorm = 0.58f }
                        1 -> { centerNorm = -0.155f * dirSign; spanNorm = 0.490f; shadowSpanNorm = 0.80f }
                        else -> { centerNorm = -0.250f * dirSign; spanNorm = 0.455f; shadowSpanNorm = 0.94f }
                    }
                }
            } else {
                when (car.type) {
                    CarType.SEDAN -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.500f; shadowSpanNorm = 0.54f }
                        1 -> { centerNorm = 0f; spanNorm = 0.520f; shadowSpanNorm = 0.58f }
                        else -> { centerNorm = -0.250f * dirSign; spanNorm = 0.460f; shadowSpanNorm = 0.92f }
                    }
                    CarType.SPORTS_CAR -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.659f; shadowSpanNorm = 0.68f }
                        1 -> { centerNorm = -0.064f * dirSign; spanNorm = 0.610f; shadowSpanNorm = 0.76f }
                        else -> { centerNorm = -0.260f * dirSign; spanNorm = 0.520f; shadowSpanNorm = 0.94f }
                    }
                    CarType.SUV -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.516f; shadowSpanNorm = 0.56f }
                        1 -> { centerNorm = -0.070f * dirSign; spanNorm = 0.495f; shadowSpanNorm = 0.65f }
                        else -> { centerNorm = -0.292f * dirSign; spanNorm = 0.400f; shadowSpanNorm = 0.92f }
                    }
                    CarType.PICKUP -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.430f; shadowSpanNorm = 0.47f }
                        1 -> { centerNorm = -0.165f * dirSign; spanNorm = 0.430f; shadowSpanNorm = 0.80f }
                        else -> { centerNorm = -0.265f * dirSign; spanNorm = 0.390f; shadowSpanNorm = 0.94f }
                    }
                    CarType.MINIBUS -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.424f; shadowSpanNorm = 0.46f }
                        1 -> { centerNorm = -0.065f * dirSign; spanNorm = 0.420f; shadowSpanNorm = 0.56f }
                        else -> { centerNorm = -0.282f * dirSign; spanNorm = 0.380f; shadowSpanNorm = 0.93f }
                    }
                    CarType.TAXI -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.555f; shadowSpanNorm = 0.60f }
                        1 -> { centerNorm = 0f; spanNorm = 0.560f; shadowSpanNorm = 0.60f }
                        else -> { centerNorm = -0.245f * dirSign; spanNorm = 0.455f; shadowSpanNorm = 0.94f }
                    }
                    CarType.TRUCK -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.414f; shadowSpanNorm = 0.45f }
                        1 -> { centerNorm = -0.149f * dirSign; spanNorm = 0.390f; shadowSpanNorm = 0.74f }
                        else -> { centerNorm = -0.283f * dirSign; spanNorm = 0.340f; shadowSpanNorm = 0.92f }
                    }
                    CarType.POLICE_CRUISER -> when (angleTier) {
                        0 -> { centerNorm = 0f; spanNorm = 0.532f; shadowSpanNorm = 0.57f }
                        1 -> { centerNorm = -0.068f * dirSign; spanNorm = 0.540f; shadowSpanNorm = 0.68f }
                        else -> { centerNorm = -0.260f * dirSign; spanNorm = 0.420f; shadowSpanNorm = 0.94f }
                    }
                }
            }
            nearFaceCenterX = centerNorm * refTargetW
            nearFaceW = spanNorm * refTargetW
            shadowSpanW = refTargetW * shadowSpanNorm
        } else {
            nearFaceCenterX = faceCenterOffsetX
            nearFaceW = faceW
            shadowSpanW = targetW + sideProjW * 0.68f
        }

        val suspAmp = when (car.type) {
            CarType.SPORTS_CAR -> 0.012f
            CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> 0.022f
            CarType.SUV, CarType.PICKUP -> 0.032f
            CarType.MINIBUS, CarType.TRUCK -> 0.038f
        }
        // Planted chassis on smooth asphalt: no constant sine-wave bobbing while cruising flat.
        // Only apply subtle reactive pitch/bounce on puddles, hard braking, or crash impacts.
        val puddleBounce = if (!isFarDistant && !car.isCrashed && inPuddleSpray > 0f) {
            sin(car.suspensionPhase) * suspAmp * inPuddleSpray.coerceIn(0f, 1f) * 0.55f
        } else {
            0f
        }
        val brakeBounce = if (!isFarDistant && !car.isCrashed && car.brakeSmokeTimer > 0f) {
            -0.016f * (car.brakeSmokeTimer / 0.32f).coerceIn(0f, 1f)
        } else {
            0f
        }
        val crashBounce = if (!isFarDistant && car.isCrashed && car.crashImpactTimer > 0f) {
            val env = (car.crashImpactTimer / 1.25f).coerceIn(0f, 1f)
            sin(animTime * 42f + car.id * 1.9f) * 0.022f * env
        } else {
            0f
        }
        val rawSuspBobNorm = puddleBounce + brakeBounce + crashBounce
        val suspensionBobNorm = if (hasBakedShadow) rawSuspBobNorm * 0.50f else rawSuspBobNorm
        val chassisScaleY = (1f + suspensionBobNorm - car.brakeDive * 0.042f).coerceIn(0.92f, 1.045f)

        val roadSpeedFactor = if (!isFarDistant && !car.isCrashed && absSpeed > 25f) {
            (absSpeed / 110f).coerceIn(0f, 1f) * ((absSpeed - 25f) / 15f).coerceIn(0f, 1f)
        } else {
            0f
        }
        val roadJitterX = if (roadSpeedFactor > 0f) {
            sin(animTime * 54f + car.id * 2.7f) * 0.35f * s * roadSpeedFactor
        } else {
            0f
        }

        val impactEnv = if (car.isCrashed && car.crashImpactTimer > 0f) {
            (car.crashImpactTimer / 1.25f).coerceIn(0f, 1f)
        } else {
            0f
        }
        val crashShakeX = if (impactEnv > 0f && !isFarDistant) {
            sin(animTime * 76f + car.id * 1.3f) * 6.8f * impactEnv * s
        } else {
            0f
        }
        val crashShakeY = if (impactEnv > 0f && !isFarDistant) {
            sin(animTime * 94f + car.id * 2.1f) * 4.0f * impactEnv * s
        } else {
            0f
        }
        val crashTiltDeg = if (car.isCrashed) {
            car.crashRollSign * (2.2f + sin(animTime * 56f + car.id) * 4.5f * impactEnv)
        } else {
            0f
        }
        val bodyRoll = if (car.isCrashed || hasBakedShadow) 0f else car.bodyRollDeg
        val renderX = x + crashShakeX + roadJitterX
        val renderY = y + crashShakeY
        val fogAlpha = ((1f - fogFactor * 0.30f) * distanceAlpha).coerceIn(0f, 1f)
        if (fogAlpha <= 0.02f) return

        val shadowCenterX = x + crashShakeX
        val shadowBaseY = renderY
        val hasBottomBand = useSheet && activeTurnSheet != null &&
            activeTurnSheet.frameBottomLeftNorm != null &&
            activeTurnSheet.frameBottomRightNorm != null &&
            turnFrame.frameIndex in activeTurnSheet.frameBottomLeftNorm.indices
        val sheetBottomLeftX: Float
        val sheetBottomRightX: Float
        if (hasBottomBand && activeTurnSheet != null) {
            val rawL = activeTurnSheet.frameBottomLeftNorm!![turnFrame.frameIndex]
            val rawR = activeTurnSheet.frameBottomRightNorm!![turnFrame.frameIndex]
            if (turnFrame.flipX) {
                sheetBottomLeftX = -rawR * targetW
                sheetBottomRightX = -rawL * targetW
            } else {
                sheetBottomLeftX = rawL * targetW
                sheetBottomRightX = rawR * targetW
            }
        } else {
            sheetBottomLeftX = nearFaceCenterX - nearFaceW * 0.48f
            sheetBottomRightX = nearFaceCenterX + nearFaceW * 0.48f
        }

        if (useSheet && angleTier > 0) {
            resolveCarShadowFootprint(
                type = car.type,
                isOncoming = car.isOncoming,
                angleTier = angleTier,
                dirSign = sideSign,
                targetW = targetW,
                targetH = targetH,
                chassisScaleY = chassisScaleY,
                out = sharedCarShadowFootprint
            )
        }

        // 1. Grounded 3D perspective footprint + per-wheel contact occlusion shadows (zero-alloc)
        if (!hasBakedShadow) {
            drawTrafficCarShadow(
                car = car,
                x = shadowCenterX,
                y = shadowBaseY,
                s = s,
                useSheet = useSheet,
                angleTier = angleTier,
                dirSign = sideSign,
                targetW = targetW,
                nearFaceCenterX = nearFaceCenterX,
                nearFaceW = nearFaceW,
                shadowSpanW = shadowSpanW,
                hasBottomBand = hasBottomBand,
                sheetBottomLeftX = sheetBottomLeftX,
                sheetBottomRightX = sheetBottomRightX,
                footprint = sharedCarShadowFootprint,
                isFarDistant = isFarDistant,
                fogAlpha = fogAlpha
            )
        }

        // 1.5 Subtle live tire-contact road dust & air-turbulence shimmer on moving cars
        if (!isFarDistant && !car.isCrashed && absSpeed > 25f) {
            drawCarRoadMotionWake(
                car = car,
                x = shadowCenterX,
                y = shadowBaseY,
                s = s,
                useSheet = useSheet,
                angleTier = angleTier,
                nearFaceCenterX = nearFaceCenterX,
                nearFaceW = nearFaceW,
                footprint = sharedCarShadowFootprint,
                absSpeed = absSpeed,
                animTime = animTime,
                fogFactor = fogFactor,
                fogColor = fogColor,
                fogAlpha = fogAlpha
            )
        }

        // 2. Wet puddle tire splash fanning up from wheels (animated 4-frame img_sheet_water_splash)
        val effectiveSplash = maxOf(inPuddleSpray, car.inPuddleSpray).coerceIn(0f, 1f)
        if (!isFarDistant && effectiveSplash > 0.05f) {
            val splashSheet = sprites?.waterSplashSheet
            if (splashSheet != null && splashSheet.frameWidth > 0 && splashSheet.frameHeight > 0) {
                val framePhase = ((animTime * 11f + car.id * 0.7f) % splashSheet.frameCount + splashSheet.frameCount) % splashSheet.frameCount
                val splashFrame = framePhase.toInt().coerceIn(0, splashSheet.frameCount - 1)
                val splashH = (76f + 22f * effectiveSplash) * s
                val splashW = splashH * (splashSheet.frameWidth.toFloat() / splashSheet.frameHeight.toFloat())
                val dstW = splashW.roundToInt().coerceAtLeast(1)
                val dstH = splashH.roundToInt().coerceAtLeast(1)
                val splashAlpha = (effectiveSplash * 0.88f * fogAlpha).coerceIn(0f, 0.90f)
                for (sideIdx in 0..1) {
                    val side = if (sideIdx == 0) -1f else 1f
                    val wx = x + nearFaceCenterX + side * nearFaceW * 0.36f
                    val wy = y + 6f * s
                    withTransform({
                        translate(left = wx, top = wy)
                        if (side < 0f) {
                            scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                        }
                    }) {
                        drawImage(
                            image = splashSheet.bitmap,
                            srcOffset = IntOffset(splashFrame * splashSheet.frameWidth, 0),
                            srcSize = IntSize(splashSheet.frameWidth, splashSheet.frameHeight),
                            dstOffset = IntOffset(-(dstW / 2), -dstH),
                            dstSize = IntSize(dstW, dstH),
                            alpha = splashAlpha
                        )
                    }
                }
            } else {
                val mistAlpha = (effectiveSplash * 0.48f * fogAlpha).coerceIn(0f, 0.50f)
                for (sideIdx in 0..1) {
                    val side = if (sideIdx == 0) -1f else 1f
                    val wx = x + nearFaceCenterX + side * nearFaceW * 0.34f
                    for (k in 0..2) {
                        val drift = ((animTime * 4f + k * 0.33f + car.id) % 1f)
                        drawCircle(
                            color = Color(0xFFE3F2FD).copy(alpha = mistAlpha * (1f - drift)),
                            radius = (4.5f + drift * 7.5f) * s,
                            center = Offset(wx + side * drift * 10f * s, y - (4f + drift * 18f) * s)
                        )
                    }
                }
            }
        }

        // 2.5 Hard-braking tire friction smoke wisps behind tires
        if (!isFarDistant && car.brakeSmokeTimer > 0f && absSpeed > 12f) {
            drawCarBrakeSmokeWisps(
                car = car,
                baseX = x + nearFaceCenterX,
                groundY = y,
                faceW = nearFaceW,
                s = s,
                absSpeed = absSpeed,
                animTime = animTime,
                fogAlpha = fogAlpha
            )
        }

        // 3. Vehicle paint tint + atmospheric horizon haze + 3D Horizon Vanishing-Point Transform
        val basePaintTint = if (hasBakedShadow) {
            Color.White
        } else {
            when (car.type) {
                CarType.SEDAN, CarType.SPORTS_CAR, CarType.SUV, CarType.PICKUP, CarType.MINIBUS ->
                    lerpColor(Color.White, Color(car.color), 0.70f)
                CarType.TRUCK, CarType.POLICE_CRUISER, CarType.TAXI -> Color.White
            }
        }
        val finalTint = lerpColor(basePaintTint, fogColor, (fogFactor * 0.52f).coerceIn(0f, 0.62f))
        val colorFilter = if (basePaintTint == Color.White && fogFactor <= 0.04f) {
            null
        } else {
            ColorFilter.tint(finalTint, BlendMode.Modulate)
        }

        val perspMatrix = if (!hasBakedShadow && horizonY > 0f && renderY > horizonY + 8f) {
            buildHorizonPerspectiveMatrix(
                screenX = renderX + nearFaceCenterX,
                groundY = renderY,
                vanishingX = vanishingX,
                horizonY = horizonY,
                spriteW = if (useSheet) shadowSpanW else faceW,
                spriteH = bodyH,
                depthFactor = if (useSheet) 0.06f else if (car.isOncoming) 0.16f else 0.15f,
                curveTangent = if (useSheet) effectiveCurve * 0.45f else effectiveCurve,
                yawHint = 0f,
                topTaper = if (useSheet) 0.97f else if (car.type == CarType.TRUCK || car.type == CarType.MINIBUS) 0.95f else 0.92f,
                rollShearDeg = bodyRoll
            )
        } else null

        withTransform({
            translate(left = renderX, top = renderY)
            if (perspMatrix != null) {
                transform(perspMatrix)
            }
            if (chassisScaleY != 1f) {
                scale(scaleX = 1f, scaleY = chassisScaleY, pivot = Offset.Zero)
            }
            if (crashTiltDeg != 0f) {
                rotate(degrees = crashTiltDeg, pivot = Offset.Zero)
            }
        }) {
            // 3.5 Extruded 3D side body panel, windows, trim & steered wheel for single-sprite vehicles
            if (!useSheet && sideProjW > 2.2f * s) {
                drawTrafficSideFlank3D(
                    car = car,
                    s = s,
                    faceCenterX = faceCenterOffsetX,
                    faceW = faceW,
                    targetH = targetH,
                    sideSign = sideSign,
                    sideProjW = sideProjW,
                    absTurn = absTurn,
                    lookaheadCurve = effectiveCurve,
                    fogFactor = fogFactor,
                    fogColor = fogColor,
                    fogAlpha = fogAlpha,
                    isNight = isNight,
                    isFarDistant = isFarDistant
                )
            }

            // 3.55 True 2.5D Wet-Asphalt Planar Reflection for traffic cars on Neon Tokyo midnight highway
            if (isNight && !isFarDistant && s >= 0.16f) {
                val reflAlpha = (0.20f * fogAlpha).coerceIn(0f, 0.22f)
                if (reflAlpha > 0.02f) {
                    withTransform({
                        translate(left = faceCenterOffsetX, top = groundPinOffsetY)
                        scale(scaleX = if (turnFrame.flipX) -1f else 1f, scaleY = -0.32f, pivot = Offset.Zero)
                    }) {
                        drawImage(
                            image = spriteImage,
                            srcOffset = spriteSrcOffset,
                            srcSize = spriteSrcSize,
                            dstOffset = IntOffset(-(dstW / 2), -dstH),
                            dstSize = IntSize(dstW, dstH),
                            alpha = reflAlpha,
                            colorFilter = ColorFilter.tint(Color(0xFF90C4E8), BlendMode.Modulate),
                            filterQuality = FilterQuality.Medium
                        )
                    }
                    // Inverted wet-asphalt headlight (oncoming) or taillight (same-direction) shimmer pool
                    val carGlowCol = if (car.isOncoming) Color(0xFFFFF59D) else Color(0xFFFF1744)
                    val carGlowA = (if (car.isOncoming) 0.30f else 0.28f) * fogAlpha
                    val poolW = dstW * 0.85f
                    val poolH = (dstH * 0.26f).coerceAtLeast(8f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(carGlowCol.copy(alpha = carGlowA), Color.Transparent),
                            center = Offset(faceCenterOffsetX, groundPinOffsetY + poolH * 0.55f),
                            radius = (poolW * 0.55f).coerceAtLeast(1f)
                        ),
                        topLeft = Offset(faceCenterOffsetX - poolW * 0.5f, groundPinOffsetY + 2f * s),
                        size = Size(poolW, poolH),
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // 3.6 Single crisp solid sprite draw for the active pitch tier (zero alpha cross-fade), ground-pinned to roadY
            val spriteSunSign = if (turnFrame.flipX) -1f else 1f
            if (faceCenterOffsetX != 0f || turnFrame.flipX || groundPinOffsetY != 0f) {
                withTransform({
                    if (faceCenterOffsetX != 0f || groundPinOffsetY != 0f) {
                        translate(left = faceCenterOffsetX, top = groundPinOffsetY)
                    }
                    if (turnFrame.flipX) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = spriteImage,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = fogAlpha,
                        colorFilter = colorFilter,
                        sunLocalSign = spriteSunSign,
                        isNight = isNight,
                        enableRelight = !isFarDistant && !hasBakedShadow,
                        highlightStrength = 0.14f,
                        shadowStrength = 0.18f,
                        srcOffset = spriteSrcOffset,
                        srcSize = spriteSrcSize
                    )
                }
            } else {
                drawDirectionalLitSprite(
                    image = spriteImage,
                    dstW = dstW,
                    dstH = dstH,
                    alpha = fogAlpha,
                    colorFilter = colorFilter,
                    sunLocalSign = 1f,
                    isNight = isNight,
                    enableRelight = !isFarDistant && !hasBakedShadow,
                    highlightStrength = 0.14f,
                    shadowStrength = 0.18f,
                    srcOffset = spriteSrcOffset,
                    srcSize = spriteSrcSize
                )
            }

            // 3.7 Animated spinning tire treads on near tires + spinning alloy spokes on 3/4 sheet side wheels
            if (!isFarDistant && absSpeed >= 2f && !hasBakedShadow) {
                val treadAlphaMul = when {
                    !useSheet || isStraightSheetFrame -> 1f
                    angleTier == 1 -> 0.58f
                    else -> 0f
                }
                if (treadAlphaMul > 0.02f) {
                    drawCarSpinningTiresOverlay(
                        car = car,
                        faceCenterX = nearFaceCenterX,
                        faceW = nearFaceW,
                        bodyH = bodyH,
                        groundYLocal = groundYLocal,
                        s = s,
                        absSpeed = absSpeed,
                        fogFactor = fogFactor,
                        fogColor = fogColor,
                        fogAlpha = fogAlpha * treadAlphaMul,
                        useAngledTier1Tires = useSheet && angleTier == 1,
                        footprint = sharedCarShadowFootprint
                    )
                }
                if (useSheet && (angleTier == 2 || (angleTier == 1 && (car.type == CarType.TRUCK || car.type == CarType.SUV || car.type == CarType.PICKUP || (car.type == CarType.POLICE_CRUISER && car.isOncoming))))) {
                    drawSheetSideWheelsSpinOverlay(
                        car = car,
                        angleTier = angleTier,
                        dirSign = sideSign,
                        targetW = targetW,
                        targetH = targetH,
                        groundPinOffsetY = groundPinOffsetY,
                        s = s,
                        absSpeed = absSpeed,
                        fogFactor = fogFactor,
                        fogColor = fogColor,
                        fogAlpha = fogAlpha
                    )
                }
            }

            // 3.8 Heavy truck details: animated mudflap sway + faint diesel exhaust wisps
            if (!isFarDistant && car.type == CarType.TRUCK) {
                val mudflapAlphaMul = when {
                    !useSheet || isStraightSheetFrame -> 1f
                    angleTier == 1 -> 0.58f
                    else -> 0f
                }
                drawTruckHeavyDetails(
                    car = car,
                    faceCenterX = nearFaceCenterX,
                    faceW = nearFaceW,
                    bodyH = bodyH,
                    groundYLocal = groundYLocal,
                    s = s,
                    absSpeed = absSpeed,
                    animTime = animTime,
                    fogFactor = fogFactor,
                    fogColor = fogColor,
                    fogAlpha = fogAlpha,
                    mudflapAlphaMul = mudflapAlphaMul
                )
            }

            // 4. Headlights for oncoming vehicles vs red taillights & brake lamps for forward traffic
            if (car.isOncoming) {
                val headXRatio: Float
                val headYRatio: Float
                val headRadius: Float
                when (car.type) {
                    CarType.SEDAN -> { headXRatio = 0.33f; headYRatio = 0.35f; headRadius = 34f * s }
                    CarType.SPORTS_CAR -> { headXRatio = 0.35f; headYRatio = 0.39f; headRadius = 34f * s }
                    CarType.SUV -> { headXRatio = 0.29f; headYRatio = 0.45f; headRadius = 34f * s }
                    CarType.PICKUP -> {
                        headXRatio = 0.37f
                        headYRatio = if (useSheet && angleTier > 0) 0.47f else 0.43f
                        headRadius = 36f * s
                    }
                    CarType.MINIBUS -> { headXRatio = 0.32f; headYRatio = 0.36f; headRadius = 32f * s }
                    CarType.TAXI -> {
                        headXRatio = 0.31f
                        headYRatio = if (useSheet && angleTier == 2) 0.35f else 0.32f
                        headRadius = 34f * s
                    }
                    CarType.TRUCK -> { headXRatio = 0.39f; headYRatio = 0.30f; headRadius = 32f * s }
                    CarType.POLICE_CRUISER -> {
                        headXRatio = 0.35f
                        headYRatio = if (useSheet && angleTier > 0) 0.38f else 0.35f
                        headRadius = 34f * s
                    }
                }
                val headY = groundYLocal - bodyH * headYRatio
                val leftLampX = nearFaceCenterX - nearFaceW * headXRatio
                val rightLampX = nearFaceCenterX + nearFaceW * headXRatio
                val headAlpha = (if (isNight) 0.90f else 0.62f) * fogAlpha

                if (isFarDistant) {
                    val beamCol = Color(0xFFFFFDE7).copy(alpha = headAlpha * 0.92f)
                    val dotR = (headRadius * 0.34f).coerceAtLeast(1.8f)
                    drawCircle(beamCol, dotR, Offset(leftLampX, headY))
                    drawCircle(beamCol, dotR, Offset(rightLampX, headY))
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFDE7).copy(alpha = headAlpha),
                                Color(0xFFFFF59D).copy(alpha = headAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(leftLampX, headY),
                            radius = headRadius
                        ),
                        radius = headRadius,
                        center = Offset(leftLampX, headY)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFDE7).copy(alpha = headAlpha),
                                Color(0xFFFFF59D).copy(alpha = headAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = Offset(rightLampX, headY),
                            radius = headRadius
                        ),
                        radius = headRadius,
                        center = Offset(rightLampX, headY)
                    )
                    val coreW = 14f * s
                    val coreH = 8f * s
                    drawOval(
                        color = Color(0xFFFFFFFF).copy(alpha = (0.88f * fogAlpha).coerceIn(0f, 1f)),
                        topLeft = Offset(leftLampX - coreW * 0.5f, headY - coreH * 0.5f),
                        size = Size(coreW, coreH)
                    )
                    drawOval(
                        color = Color(0xFFFFFFFF).copy(alpha = (0.88f * fogAlpha).coerceIn(0f, 1f)),
                        topLeft = Offset(rightLampX - coreW * 0.5f, headY - coreH * 0.5f),
                        size = Size(coreW, coreH)
                    )
                }
            } else {
                val isBraking = car.isCrashed || car.brakeStopTimer > 0f || car.isTrafficBraking
                val tailAlpha = (if (isNight || isBraking) 0.78f else 0.26f) * fogAlpha
                val tailXRatio: Float
                val tailYRatio: Float
                val tailRadius: Float
                when (car.type) {
                    CarType.SEDAN -> {
                        tailXRatio = 0.35f
                        tailYRatio = if (useSheet && angleTier > 0) 0.41f else 0.34f
                        tailRadius = 20f * s
                    }
                    CarType.SPORTS_CAR -> {
                        tailXRatio = if (useSheet) 0.31f else 0.33f
                        tailYRatio = if (useSheet && angleTier > 0) 0.46f else 0.43f
                        tailRadius = 22f * s
                    }
                    CarType.SUV -> {
                        tailXRatio = if (useSheet) 0.33f else 0.35f
                        tailYRatio = if (hasBakedShadow) 0.44f else if (useSheet) 0.58f else 0.56f
                        tailRadius = 21f * s
                    }
                    CarType.PICKUP -> {
                        tailXRatio = 0.41f
                        tailYRatio = if (useSheet && angleTier > 0) 0.52f else 0.44f
                        tailRadius = 20f * s
                    }
                    CarType.MINIBUS -> { tailXRatio = 0.37f; tailYRatio = 0.38f; tailRadius = 20f * s }
                    CarType.TAXI -> {
                        tailXRatio = 0.36f
                        tailYRatio = if (useSheet && angleTier == 2) 0.37f else 0.35f
                        tailRadius = 21f * s
                    }
                    CarType.TRUCK -> {
                        tailXRatio = 0.31f
                        tailYRatio = if (useSheet) 0.20f else 0.17f
                        tailRadius = 20f * s
                    }
                    CarType.POLICE_CRUISER -> {
                        tailXRatio = 0.35f
                        tailYRatio = if (useSheet && angleTier > 0) 0.42f else 0.36f
                        tailRadius = 20f * s
                    }
                }
                val baseTailY = groundYLocal - bodyH * tailYRatio
                val tiltLift = if (useSheet && angleTier == 2 && (car.type == CarType.SEDAN || car.type == CarType.SPORTS_CAR)) {
                    bodyH * 0.028f * sideSign
                } else {
                    0f
                }
                val leftTailY = baseTailY - tiltLift
                val rightTailY = baseTailY + tiltLift
                val leftTailX = nearFaceCenterX - nearFaceW * tailXRatio
                val rightTailX = nearFaceCenterX + nearFaceW * tailXRatio
                if (isFarDistant) {
                    if (isNight || isBraking || fogAlpha > 0.35f) {
                        val dotCol = Color(0xFFFF1744).copy(alpha = tailAlpha * 0.85f)
                        drawCircle(dotCol, (tailRadius * 0.48f).coerceAtLeast(1f), Offset(leftTailX, leftTailY))
                        drawCircle(dotCol, (tailRadius * 0.48f).coerceAtLeast(1f), Offset(rightTailX, rightTailY))
                    }
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF1744).copy(alpha = tailAlpha), Color.Transparent),
                            center = Offset(leftTailX, leftTailY),
                            radius = tailRadius
                        ),
                        radius = tailRadius,
                        center = Offset(leftTailX, leftTailY)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF1744).copy(alpha = tailAlpha), Color.Transparent),
                            center = Offset(rightTailX, rightTailY),
                            radius = tailRadius
                        ),
                        radius = tailRadius,
                        center = Offset(rightTailX, rightTailY)
                    )
                    if (isBraking) {
                        val coreW = 11f * s
                        val coreH = 5.5f * s
                        val coreCol = Color(0xFFFF8A80).copy(alpha = (0.85f * fogAlpha).coerceIn(0f, 1f))
                        drawOval(coreCol, Offset(leftTailX - coreW * 0.5f, leftTailY - coreH * 0.5f), Size(coreW, coreH))
                        drawOval(coreCol, Offset(rightTailX - coreW * 0.5f, rightTailY - coreH * 0.5f), Size(coreW, coreH))
                    }
                }
            }

            // 4.5 Emergency blinking amber hazard lights or directional overtake turn signal
            if (car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir != 0) {
                val hazardBlink = ((System.currentTimeMillis() / 220) % 2L) == 0L
                if (hazardBlink) {
                    val showLeft = car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir < 0
                    val showRight = car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir > 0
                    val hazYRatio = when (car.type) {
                        CarType.SEDAN -> if (useSheet && angleTier > 0) 0.39f else 0.32f
                        CarType.SPORTS_CAR -> if (useSheet && angleTier > 0) 0.43f else 0.37f
                        CarType.SUV -> if (useSheet) 0.56f else 0.54f
                        CarType.PICKUP -> if (useSheet && angleTier > 0) 0.49f else 0.42f
                        CarType.MINIBUS -> 0.36f
                        CarType.TAXI -> if (useSheet && angleTier == 2) 0.35f else 0.33f
                        CarType.TRUCK -> 0.33f
                        CarType.POLICE_CRUISER -> if (useSheet && angleTier > 0) 0.39f else 0.33f
                    }
                    val hazY = groundYLocal - bodyH * hazYRatio
                    val hazXOff = nearFaceW * 0.45f
                    val hazR = 26f * s
                    val hazAlpha = 0.86f * fogAlpha
                    if (isFarDistant) {
                        if (showLeft) {
                            drawCircle(Color(0xFFFFAB00).copy(alpha = hazAlpha), (hazR * 0.4f).coerceAtLeast(2f), Offset(nearFaceCenterX - hazXOff, hazY))
                        }
                        if (showRight) {
                            drawCircle(Color(0xFFFFAB00).copy(alpha = hazAlpha), (hazR * 0.4f).coerceAtLeast(2f), Offset(nearFaceCenterX + hazXOff, hazY))
                        }
                    } else {
                        if (showLeft) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFAB00).copy(alpha = hazAlpha), Color(0xFFFF6D00).copy(alpha = hazAlpha * 0.4f), Color.Transparent),
                                    center = Offset(nearFaceCenterX - hazXOff, hazY),
                                    radius = hazR
                                ),
                                radius = hazR,
                                center = Offset(nearFaceCenterX - hazXOff, hazY)
                            )
                            drawOval(
                                color = Color(0xFFFFE57F).copy(alpha = hazAlpha),
                                topLeft = Offset(nearFaceCenterX - hazXOff - 5f * s, hazY - 4f * s),
                                size = Size(10f * s, 8f * s)
                            )
                        }
                        if (showRight) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFAB00).copy(alpha = hazAlpha), Color(0xFFFF6D00).copy(alpha = hazAlpha * 0.4f), Color.Transparent),
                                    center = Offset(nearFaceCenterX + hazXOff, hazY),
                                    radius = hazR
                                ),
                                radius = hazR,
                                center = Offset(nearFaceCenterX + hazXOff, hazY)
                            )
                            drawOval(
                                color = Color(0xFFFFE57F).copy(alpha = hazAlpha),
                                topLeft = Offset(nearFaceCenterX + hazXOff - 5f * s, hazY - 4f * s),
                                size = Size(10f * s, 8f * s)
                            )
                        }
                    }
                }
            }

            // 4.6 Metallic collision sparks & impact flash at the contact corner/bumper
            if (car.isCrashed && car.crashImpactTimer > 0.12f && !isFarDistant) {
                val sparkOriginX = nearFaceCenterX + car.crashSparkSide * nearFaceW * 0.28f
                val sparkOriginY = groundYLocal - bodyH * 0.24f
                val sparkAge = (1f - (car.crashImpactTimer / 1.25f)).coerceIn(0f, 1f)
                if (car.crashImpactTimer > 0.72f) {
                    val flashAlpha = (((car.crashImpactTimer - 0.72f) / 0.53f) * 0.85f * fogAlpha).coerceIn(0f, 0.90f)
                    val flashR = 36f * s * (1f + (1f - flashAlpha) * 0.35f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8E1).copy(alpha = flashAlpha),
                                Color(0xFFFF8F00).copy(alpha = flashAlpha * 0.52f),
                                Color.Transparent
                            ),
                            center = Offset(sparkOriginX, sparkOriginY),
                            radius = flashR
                        ),
                        radius = flashR,
                        center = Offset(sparkOriginX, sparkOriginY)
                    )
                }
                val burstCycle = (sparkAge * 2.4f) % 1f
                val sparkFade = ((1f - sparkAge) * (1f - burstCycle * 0.55f) * fogAlpha).coerceIn(0f, 1f)
                val travel = (10f + burstCycle * 46f) * s
                val gravityDrop = burstCycle * burstCycle * 26f * s
                val streakLen = (6f + (1f - burstCycle) * 11f) * s
                val strokeW = (2.4f * s).coerceAtLeast(1.2f)
                for (spIdx in crashSparkDirX.indices) {
                    val spd = crashSparkSpeed[spIdx]
                    val dx = crashSparkDirX[spIdx] * spd
                    val dy = crashSparkDirY[spIdx] * spd
                    val tipX = sparkOriginX + dx * travel
                    val tipY = sparkOriginY + dy * travel + gravityDrop
                    val tailX = tipX - dx * streakLen
                    val tailY = tipY - dy * streakLen
                    drawLine(
                        color = (if (spIdx % 2 == 0) Color(0xFFFFF9C4) else Color(0xFFFF9100)).copy(alpha = sparkFade),
                        start = Offset(tailX, tailY),
                        end = Offset(tipX, tipY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 4.7 Crashed / impacted car hood smoke & steam billows (zero allocation)
            if ((car.isCrashed || car.crashImpactTimer > 0f || car.hazardTimer > 2.0f) && !isFarDistant) {
                val hoodX = nearFaceCenterX + car.crashSparkSide * nearFaceW * 0.14f
                val hoodY = groundYLocal - bodyH * 0.56f
                val tSec = (System.currentTimeMillis() % 100000L) * 0.001f + car.id * 0.73f
                val smokeIntensity = when {
                    car.isCrashed -> 1.0f
                    car.crashImpactTimer > 0f -> (0.55f + car.crashImpactTimer * 0.35f).coerceIn(0.55f, 1.0f)
                    else -> ((car.hazardTimer - 2.0f) / 4.5f).coerceIn(0.28f, 0.72f)
                }
                val smokeBaseColor = if (car.isCrashed) Color(0xFF2B2F36) else Color(0xFFB8C0C8)
                for (pIdx in 0 until 4) {
                    val phase = (tSec * (if (car.isCrashed) 0.95f else 0.72f) + pIdx * 0.25f) % 1f
                    val rise = phase * bodyH * 0.95f
                    val driftX = sin(tSec * 2.1f + pIdx * 1.9f) * 10f * s * phase + phase * 14f * s
                    val puffR = (9f + phase * 22f) * s * (0.75f + 0.25f * smokeIntensity)
                    val puffAlpha = ((1f - phase) * sin(phase * Math.PI.toFloat()) * 0.62f * smokeIntensity * fogAlpha).coerceIn(0f, 0.58f)
                    if (puffAlpha > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    smokeBaseColor.copy(alpha = puffAlpha),
                                    smokeBaseColor.copy(alpha = puffAlpha * 0.35f),
                                    Color.Transparent
                                ),
                                center = Offset(hoodX + driftX, hoodY - rise),
                                radius = puffR
                            ),
                            radius = puffR,
                            center = Offset(hoodX + driftX, hoodY - rise)
                        )
                    }
                }
            }

            if (!isFarDistant && car.type == CarType.TRUCK && (isNight || fogFactor < 0.6f)) {
                val topY = groundYLocal - bodyH * 0.89f
                val markerAlpha = (if (isNight) 0.55f else 0.28f) * fogAlpha
                for (mIdx in truckMarkerOffsets.indices) {
                    val mx = nearFaceCenterX + nearFaceW * truckMarkerOffsets[mIdx]
                    val col = if (truckMarkerOffsets[mIdx] == 0f) Color(0xFFFF3D00) else Color(0xFFFFAB00)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = markerAlpha), Color.Transparent),
                            center = Offset(mx, topY),
                            radius = 10f * s
                        ),
                        radius = 10f * s,
                        center = Offset(mx, topY)
                    )
                }
            } else if (!isFarDistant && car.type == CarType.TAXI) {
                val roofX = if (useSheet && angleTier == 2) {
                    (if (car.isOncoming) 0.05f else 0.03f) * sideSign * targetW
                } else {
                    nearFaceCenterX
                }
                val roofY = groundYLocal - bodyH * 0.91f
                val roofAlpha = (if (isNight) 0.65f else 0.32f) * fogAlpha
                val glowR = 20f * s
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFEE58).copy(alpha = roofAlpha), Color.Transparent),
                        center = Offset(roofX, roofY),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(roofX, roofY)
                )
            } else if (car.type == CarType.POLICE_CRUISER) {
                val blink = (System.currentTimeMillis() / 160) % 2 == 0L
                val leftCol = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
                val rightCol = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
                val barY = groundYLocal - bodyH * 0.94f
                val barAlpha = (if (isNight) 0.62f else 0.38f) * fogAlpha
                val barCenterX: Float
                val barHalfSpan: Float
                if (useSheet && angleTier > 0) {
                    val cNorm = if (car.isOncoming) {
                        if (angleTier == 1) 0.06f else 0.09f
                    } else {
                        if (angleTier == 1) 0.03f else 0.05f
                    }
                    val sNorm = if (car.isOncoming) 0.075f else if (angleTier == 1) 0.080f else 0.070f
                    barCenterX = cNorm * sideSign * targetW
                    barHalfSpan = sNorm * targetW
                } else {
                    barCenterX = nearFaceCenterX
                    barHalfSpan = nearFaceW * 0.14f
                }
                val leftBarX = barCenterX - barHalfSpan
                val rightBarX = barCenterX + barHalfSpan
                if (isFarDistant) {
                    drawCircle(leftCol.copy(alpha = barAlpha * 0.75f), 14f * s, Offset(leftBarX, barY))
                    drawCircle(rightCol.copy(alpha = barAlpha * 0.75f), 14f * s, Offset(rightBarX, barY))
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(leftCol.copy(alpha = barAlpha), Color.Transparent),
                            center = Offset(leftBarX, barY),
                            radius = 24f * s
                        ),
                        radius = 24f * s,
                        center = Offset(leftBarX, barY)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(rightCol.copy(alpha = barAlpha), Color.Transparent),
                            center = Offset(rightBarX, barY),
                            radius = 24f * s
                        ),
                        radius = 24f * s,
                        center = Offset(rightBarX, barY)
                    )
                }
            }
        }
        return
    }

    // Fallback vector rendering if sprite bundle is absent
    val isTruck = car.type == CarType.TRUCK || car.type == CarType.MINIBUS
    val isSports = car.type == CarType.SPORTS_CAR
    val carW = (if (isTruck) 92f else if (isSports) 84f else 80f) * s
    val carH = (if (isTruck) 72f else if (isSports) 40f else 48f) * s

    drawOval(
        color = Color(0x8A000000),
        topLeft = Offset(x - carW * 0.56f, y - 10f * s),
        size = Size(carW * 1.12f, 20f * s)
    )

    val tireW = (if (isTruck) 20f else 17f) * s
    val tireH = 26f * s
    drawRoundRect(Color(0xFF15171A), Offset(x - carW * 0.46f, y - tireH), Size(tireW, tireH), CornerRadius(4f * s, 4f * s))
    drawRoundRect(Color(0xFF15171A), Offset(x + carW * 0.46f - tireW, y - tireH), Size(tireW, tireH), CornerRadius(4f * s, 4f * s))

    val baseColor = Color(car.color)
    val shadedColor = Color(
        red = (baseColor.red * 0.55f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.55f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.55f).coerceIn(0f, 1f),
        alpha = 1f
    )
    val litColor = Color(
        red = (baseColor.red * 1.25f).coerceIn(0f, 1f),
        green = (baseColor.green * 1.25f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 1.25f).coerceIn(0f, 1f),
        alpha = 1f
    )

    if (isTruck) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFECEFF1), Color(0xFFB0BEC5), Color(0xFF78909C)),
                startY = y - carH * 1.25f,
                endY = y - 16f * s
            ),
            topLeft = Offset(x - carW * 0.46f, y - carH * 1.22f),
            size = Size(carW * 0.92f, carH * 1.04f),
            cornerRadius = CornerRadius(6f * s, 6f * s)
        )
        drawLine(Color(0xFF546E7A), Offset(x, y - carH * 1.18f), Offset(x, y - 22f * s), strokeWidth = 2f * s)
        drawRect(Color(0xFF263238), Offset(x - carW * 0.48f, y - 22f * s), Size(carW * 0.96f, 10f * s))
    } else {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(litColor, baseColor, shadedColor),
                startY = y - carH * 0.92f,
                endY = y - 12f * s
            ),
            topLeft = Offset(x - carW * 0.47f, y - carH * 0.9f),
            size = Size(carW * 0.94f, carH * 0.72f),
            cornerRadius = CornerRadius(10f * s, 10f * s)
        )

        val cabinTopY = y - carH * (if (isSports) 1.24f else 1.34f)
        val cabinBaseY = y - carH * 0.84f
        val cabinPath = Path().apply {
            moveTo(x - carW * 0.4f, cabinBaseY)
            lineTo(x - carW * 0.29f, cabinTopY)
            lineTo(x + carW * 0.29f, cabinTopY)
            lineTo(x + carW * 0.4f, cabinBaseY)
            close()
        }
        drawPath(cabinPath, baseColor)

        val glassPath = Path().apply {
            moveTo(x - carW * 0.34f, cabinBaseY - 2f * s)
            lineTo(x - carW * 0.25f, cabinTopY + 5f * s)
            lineTo(x + carW * 0.25f, cabinTopY + 5f * s)
            lineTo(x + carW * 0.34f, cabinBaseY - 2f * s)
            close()
        }
        drawPath(
            path = glassPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF607D8B), Color(0xFF1C2730)),
                startY = cabinTopY,
                endY = cabinBaseY
            )
        )

        if (isSports) {
            drawRect(shadedColor, Offset(x - carW * 0.44f, y - carH * 0.96f), Size(carW * 0.88f, 5f * s))
        }
        drawRoundRect(Color(0xFF1F2329), Offset(x - carW * 0.47f, y - 24f * s), Size(carW * 0.94f, 10f * s), CornerRadius(3f * s, 3f * s))
    }

    val lightY = y - (if (isTruck) 32f else carH * 0.66f) * (if (isTruck) s else 1f)
    val lightW = 19f * s
    val lightH = 9f * s
    val lampPrimary = if (car.isOncoming) Color(0xFFFFFDE7) else Color(0xFFFF1744)
    val lampCore = if (car.isOncoming) Color.White else Color(0xFFFF8A80)
    val lampGlow = if (car.isOncoming) Color(0x66FFF59D) else Color(0x44FF1744)
    if (isNight || car.isOncoming) {
        drawCircle(lampGlow, 24f * s, Offset(x - carW * 0.34f, lightY + lightH * 0.5f))
        drawCircle(lampGlow, 24f * s, Offset(x + carW * 0.34f, lightY + lightH * 0.5f))
    }
    drawRoundRect(lampPrimary, Offset(x - carW * 0.43f, lightY), Size(lightW, lightH), CornerRadius(3f * s, 3f * s))
    drawRoundRect(lampCore, Offset(x - carW * 0.40f, lightY + 2f * s), Size(lightW * 0.5f, lightH * 0.4f), CornerRadius(2f * s, 2f * s))
    drawRoundRect(lampPrimary, Offset(x + carW * 0.43f - lightW, lightY), Size(lightW, lightH), CornerRadius(3f * s, 3f * s))
    drawRoundRect(lampCore, Offset(x + carW * 0.40f - lightW * 0.6f, lightY + 2f * s), Size(lightW * 0.5f, lightH * 0.4f), CornerRadius(2f * s, 2f * s))

    drawRoundRect(Color(0xFFF5F5F5), Offset(x - 13f * s, y - 34f * s), Size(26f * s, 9f * s), CornerRadius(2f * s, 2f * s))
    drawRect(Color(0xFF1E88E5), Offset(x - 11f * s, y - 32f * s), Size(22f * s, 2f * s))

    if (car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir != 0) {
        val hazardBlink = ((System.currentTimeMillis() / 220) % 2L) == 0L
        if (hazardBlink) {
            val showLeft = car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir < 0
            val showRight = car.isCrashed || car.hazardTimer > 0f || car.turnSignalDir > 0
            if (showLeft) {
                drawCircle(Color(0xFFFFAB00), 6f * s, Offset(x - carW * 0.46f, lightY + lightH * 0.5f))
            }
            if (showRight) {
                drawCircle(Color(0xFFFFAB00), 6f * s, Offset(x + carW * 0.46f, lightY + lightH * 0.5f))
            }
        }
    }
}

private fun resolveCarShadowFootprint(
    type: CarType,
    isOncoming: Boolean,
    angleTier: Int,
    dirSign: Float,
    targetW: Float,
    targetH: Float,
    chassisScaleY: Float,
    out: CarShadowFootprint
) {
    val nearOuterXNorm: Float
    val nearOuterLiftNorm: Float
    val nearInnerXNorm: Float
    val farXNorm: Float
    val farLiftNorm: Float
    val tireHalfWRatio: Float

    when (type) {
        CarType.SEDAN -> {
            tireHalfWRatio = 0.048f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.213f; nearOuterLiftNorm = 0.000f
                    nearInnerXNorm = 0.215f; farXNorm = 0.232f; farLiftNorm = 0.014f
                } else {
                    nearOuterXNorm = -0.216f; nearOuterLiftNorm = 0.000f
                    nearInnerXNorm = 0.229f; farXNorm = 0.242f; farLiftNorm = 0.014f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.327f; nearOuterLiftNorm = 0.073f
                    nearInnerXNorm = 0.029f; farXNorm = 0.385f; farLiftNorm = 0.235f
                } else {
                    nearOuterXNorm = -0.308f; nearOuterLiftNorm = 0.076f
                    nearInnerXNorm = 0.062f; farXNorm = 0.395f; farLiftNorm = 0.240f
                }
            }
        }
        CarType.SPORTS_CAR -> {
            tireHalfWRatio = 0.050f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.244f; nearOuterLiftNorm = 0.017f
                    nearInnerXNorm = 0.243f; farXNorm = 0.258f; farLiftNorm = 0.018f
                } else {
                    nearOuterXNorm = -0.277f; nearOuterLiftNorm = 0.035f
                    nearInnerXNorm = 0.258f; farXNorm = 0.270f; farLiftNorm = 0.022f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.250f; nearOuterLiftNorm = 0.028f
                    nearInnerXNorm = 0.080f; farXNorm = 0.382f; farLiftNorm = 0.219f
                } else {
                    nearOuterXNorm = -0.271f; nearOuterLiftNorm = 0.087f
                    nearInnerXNorm = 0.093f; farXNorm = 0.390f; farLiftNorm = 0.247f
                }
            }
        }
        CarType.SUV -> {
            tireHalfWRatio = 0.052f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.244f; nearOuterLiftNorm = 0.010f
                    nearInnerXNorm = 0.193f; farXNorm = 0.272f; farLiftNorm = 0.104f
                } else {
                    nearOuterXNorm = -0.233f; nearOuterLiftNorm = 0.007f
                    nearInnerXNorm = 0.190f; farXNorm = 0.270f; farLiftNorm = 0.083f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.339f; nearOuterLiftNorm = 0.045f
                    nearInnerXNorm = -0.004f; farXNorm = 0.367f; farLiftNorm = 0.090f
                } else {
                    nearOuterXNorm = -0.292f; nearOuterLiftNorm = 0.038f
                    nearInnerXNorm = 0.027f; farXNorm = 0.384f; farLiftNorm = 0.080f
                }
            }
        }
        CarType.PICKUP -> {
            tireHalfWRatio = 0.050f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.276f; nearOuterLiftNorm = 0.028f
                    nearInnerXNorm = 0.094f; farXNorm = 0.324f; farLiftNorm = 0.160f
                } else {
                    nearOuterXNorm = -0.249f; nearOuterLiftNorm = 0.035f
                    nearInnerXNorm = 0.121f; farXNorm = 0.335f; farLiftNorm = 0.163f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.324f; nearOuterLiftNorm = 0.045f
                    nearInnerXNorm = -0.008f; farXNorm = 0.358f; farLiftNorm = 0.149f
                } else {
                    nearOuterXNorm = -0.273f; nearOuterLiftNorm = 0.045f
                    nearInnerXNorm = 0.037f; farXNorm = 0.399f; farLiftNorm = 0.160f
                }
            }
        }
        CarType.MINIBUS -> {
            tireHalfWRatio = 0.050f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.202f; nearOuterLiftNorm = 0.003f
                    nearInnerXNorm = 0.154f; farXNorm = 0.222f; farLiftNorm = 0.046f
                } else {
                    nearOuterXNorm = -0.198f; nearOuterLiftNorm = 0.003f
                    nearInnerXNorm = 0.145f; farXNorm = 0.215f; farLiftNorm = 0.044f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.358f; nearOuterLiftNorm = 0.022f
                    nearInnerXNorm = -0.082f; farXNorm = 0.310f; farLiftNorm = 0.062f
                } else {
                    nearOuterXNorm = -0.251f; nearOuterLiftNorm = 0.016f
                    nearInnerXNorm = 0.009f; farXNorm = 0.384f; farLiftNorm = 0.053f
                }
            }
        }
        CarType.TAXI -> {
            tireHalfWRatio = 0.048f
            if (angleTier == 1) {
                nearOuterXNorm = -0.212f; nearOuterLiftNorm = 0.000f
                nearInnerXNorm = 0.214f; farXNorm = 0.228f; farLiftNorm = 0.012f
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.290f; nearOuterLiftNorm = 0.062f
                    nearInnerXNorm = 0.040f; farXNorm = 0.343f; farLiftNorm = 0.160f
                } else {
                    nearOuterXNorm = -0.252f; nearOuterLiftNorm = 0.038f
                    nearInnerXNorm = 0.099f; farXNorm = 0.378f; farLiftNorm = 0.122f
                }
            }
        }
        CarType.TRUCK -> {
            tireHalfWRatio = 0.052f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.241f; nearOuterLiftNorm = 0.008f
                    nearInnerXNorm = 0.094f; farXNorm = 0.224f; farLiftNorm = 0.000f
                } else {
                    nearOuterXNorm = -0.185f; nearOuterLiftNorm = 0.019f
                    nearInnerXNorm = 0.111f; farXNorm = 0.312f; farLiftNorm = 0.128f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.312f; nearOuterLiftNorm = 0.017f
                    nearInnerXNorm = -0.015f; farXNorm = 0.243f; farLiftNorm = 0.044f
                } else {
                    nearOuterXNorm = -0.234f; nearOuterLiftNorm = 0.036f
                    nearInnerXNorm = 0.044f; farXNorm = 0.411f; farLiftNorm = 0.117f
                }
            }
        }
        CarType.POLICE_CRUISER -> {
            tireHalfWRatio = 0.048f
            if (angleTier == 1) {
                if (isOncoming) {
                    nearOuterXNorm = -0.272f; nearOuterLiftNorm = 0.038f
                    nearInnerXNorm = 0.126f; farXNorm = 0.307f; farLiftNorm = 0.167f
                } else {
                    nearOuterXNorm = -0.230f; nearOuterLiftNorm = 0.024f
                    nearInnerXNorm = 0.208f; farXNorm = 0.236f; farLiftNorm = 0.038f
                }
            } else {
                if (isOncoming) {
                    nearOuterXNorm = -0.311f; nearOuterLiftNorm = 0.059f
                    nearInnerXNorm = 0.053f; farXNorm = 0.366f; farLiftNorm = 0.156f
                } else {
                    nearOuterXNorm = -0.263f; nearOuterLiftNorm = 0.059f
                    nearInnerXNorm = 0.071f; farXNorm = 0.386f; farLiftNorm = 0.139f
                }
            }
        }
    }

    out.nearOuterX = nearOuterXNorm * dirSign * targetW
    out.nearOuterLiftY = nearOuterLiftNorm * targetH * chassisScaleY
    out.nearInnerX = nearInnerXNorm * dirSign * targetW
    out.farX = farXNorm * dirSign * targetW
    out.farLiftY = farLiftNorm * targetH * chassisScaleY
    out.tireHalfW = tireHalfWRatio * targetW
}

private fun DrawScope.drawTrafficCarShadow(
    car: TrafficVehicle,
    x: Float,
    y: Float,
    s: Float,
    useSheet: Boolean,
    angleTier: Int,
    dirSign: Float,
    targetW: Float,
    nearFaceCenterX: Float,
    nearFaceW: Float,
    shadowSpanW: Float,
    hasBottomBand: Boolean,
    sheetBottomLeftX: Float,
    sheetBottomRightX: Float,
    footprint: CarShadowFootprint,
    isFarDistant: Boolean,
    fogAlpha: Float
) {
    if (isFarDistant) {
        if (useSheet && angleTier > 0) {
            val farShiftX = (footprint.farX + footprint.nearOuterX) * 0.22f
            val farShiftY = -footprint.farLiftY * 0.35f
            drawOval(
                color = Color(0x88000000).copy(alpha = 0.60f * fogAlpha),
                topLeft = Offset(x + farShiftX - shadowSpanW * 0.48f, y + farShiftY - 7f * s),
                size = Size(shadowSpanW * 0.96f, (13f * s + footprint.farLiftY * 0.55f))
            )
        } else {
            drawOval(
                color = Color(0x88000000).copy(alpha = 0.60f * fogAlpha),
                topLeft = Offset(x + nearFaceCenterX - nearFaceW * 0.54f, y - 7f * s),
                size = Size(nearFaceW * 1.04f, 14f * s)
            )
        }
        return
    }

    if (!useSheet || angleTier == 0) {
        // Anchor straight-frame shadow directly to the frame's real bottom-band opaque tire span when available
        val baseCenterX: Float
        val baseSpanW: Float
        if (useSheet && hasBottomBand) {
            baseCenterX = (sheetBottomLeftX + sheetBottomRightX) * 0.5f
            baseSpanW = (sheetBottomRightX - sheetBottomLeftX).coerceAtLeast(nearFaceW * 0.72f)
        } else {
            baseCenterX = nearFaceCenterX
            baseSpanW = nearFaceW
        }

        // 1. Soft directional sun-cast shadow falling leftward (-X, upper-right sun)
        val castShiftX = -baseSpanW * 0.11f
        drawOval(
            color = Color(0x3E000000),
            topLeft = Offset(x + baseCenterX + castShiftX - baseSpanW * 0.56f, y - 9.5f * s),
            size = Size(baseSpanW * 1.18f, 19f * s),
            alpha = fogAlpha
        )
        drawOval(
            color = Color(0x78000000),
            topLeft = Offset(x + baseCenterX + castShiftX * 0.65f - baseSpanW * 0.51f, y - 8f * s),
            size = Size(baseSpanW * 1.06f, 14f * s),
            alpha = fogAlpha
        )

        // 2. Deep pitch-black under-chassis core shadow tightly filling the gap between tires
        drawOval(
            color = Color(0xEB000000),
            topLeft = Offset(x + baseCenterX - baseSpanW * 0.48f, y - 7.5f * s),
            size = Size(baseSpanW * 0.96f, 9.8f * s),
            alpha = fogAlpha
        )

        // 3. Crisp rubber-to-asphalt contact shadow ovals centered under tires (hugging upward into tire tread)
        val contactH = (6.8f * s).coerceAtLeast(2.6f)
        val contactTop = y - contactH * 0.68f
        if (!car.isOncoming && (car.type == CarType.TRUCK || car.type == CarType.MINIBUS)) {
            val outerCx: Float
            val innerCx: Float
            val tireW: Float
            if (car.type == CarType.TRUCK) {
                outerCx = 0.418f; innerCx = 0.295f; tireW = baseSpanW * 0.165f
            } else {
                outerCx = 0.431f; innerCx = 0.328f; tireW = baseSpanW * 0.145f
            }
            for (sideIdx in 0..1) {
                val side = if (sideIdx == 0) -1f else 1f
                val ox = x + baseCenterX + side * baseSpanW * outerCx
                val ix = x + baseCenterX + side * baseSpanW * innerCx
                drawOval(
                    color = Color(0xF2000000),
                    topLeft = Offset(ox - tireW * 0.5f, contactTop),
                    size = Size(tireW, contactH),
                    alpha = fogAlpha
                )
                drawOval(
                    color = Color(0xF2000000),
                    topLeft = Offset(ix - tireW * 0.5f, contactTop),
                    size = Size(tireW, contactH),
                    alpha = fogAlpha
                )
            }
        } else {
            val tireW = baseSpanW * (if (car.type == CarType.SUV) 0.23f else 0.20f)
            val leftTx: Float
            val rightTx: Float
            if (useSheet && hasBottomBand) {
                leftTx = x + sheetBottomLeftX + tireW * 0.42f
                rightTx = x + sheetBottomRightX - tireW * 0.42f
            } else {
                leftTx = x + baseCenterX - baseSpanW * 0.40f
                rightTx = x + baseCenterX + baseSpanW * 0.40f
            }
            drawOval(
                color = Color(0xF2000000),
                topLeft = Offset(leftTx - tireW * 0.5f, contactTop),
                size = Size(tireW, contactH),
                alpha = fogAlpha
            )
            drawOval(
                color = Color(0xF2000000),
                topLeft = Offset(rightTx - tireW * 0.5f, contactTop),
                size = Size(tireW, contactH),
                alpha = fogAlpha
            )
        }
        return
    }

    // Angled 3/4 cars (angleTier == 1 or 2): 4-corner perspective footprint + 3 tire contact patches
    val p0x = x + footprint.nearOuterX
    val p0y = y - footprint.nearOuterLiftY
    val p1x = x + footprint.nearInnerX
    val p1y = y
    val p2x = x + footprint.farX
    val p2y = y - footprint.farLiftY
    val p3x = p0x + (p2x - p1x)
    val p3y = p0y - footprint.farLiftY * 0.85f

    val sunShiftX = -targetW * 0.085f
    val sunShiftY = 3.2f * s
    val padX = 4.2f * s
    val padY = 2.8f * s

    // 1. Soft leftward sun-cast perspective parallelogram (outer umbra + mid penumbra)
    scratchCarShadowPath.rewind()
    if (dirSign > 0f) {
        scratchCarShadowPath.moveTo(p0x + sunShiftX - padX, p0y + sunShiftY + padY)
        scratchCarShadowPath.lineTo(p1x + padX * 0.45f, p1y + padY * 1.15f)
        scratchCarShadowPath.lineTo(p2x + padX * 0.55f, p2y + padY * 0.65f)
        scratchCarShadowPath.lineTo(p3x + sunShiftX * 0.65f - padX * 0.4f, p3y + sunShiftY * 0.4f)
    } else {
        scratchCarShadowPath.moveTo(p0x + padX * 0.45f, p0y + padY * 0.85f)
        scratchCarShadowPath.lineTo(p1x + sunShiftX * 0.45f, p1y + padY * 1.15f)
        scratchCarShadowPath.lineTo(p2x + sunShiftX - padX, p2y + sunShiftY * 0.6f)
        scratchCarShadowPath.lineTo(p3x + sunShiftX * 0.65f - padX * 0.4f, p3y + sunShiftY * 0.35f)
    }
    scratchCarShadowPath.close()
    drawPath(path = scratchCarShadowPath, color = Color(0x42000000), alpha = fogAlpha)

    scratchCarShadowPath.rewind()
    if (dirSign > 0f) {
        scratchCarShadowPath.moveTo(p0x + sunShiftX * 0.55f - padX * 0.45f, p0y + sunShiftY * 0.60f + padY * 0.5f)
        scratchCarShadowPath.lineTo(p1x + padX * 0.25f, p1y + padY * 0.70f)
        scratchCarShadowPath.lineTo(p2x + padX * 0.30f, p2y + padY * 0.35f)
        scratchCarShadowPath.lineTo(p3x + sunShiftX * 0.35f, p3y + sunShiftY * 0.20f)
    } else {
        scratchCarShadowPath.moveTo(p0x + padX * 0.25f, p0y + padY * 0.45f)
        scratchCarShadowPath.lineTo(p1x + sunShiftX * 0.25f, p1y + padY * 0.70f)
        scratchCarShadowPath.lineTo(p2x + sunShiftX * 0.55f - padX * 0.45f, p2y + sunShiftY * 0.35f)
        scratchCarShadowPath.lineTo(p3x + sunShiftX * 0.35f, p3y + sunShiftY * 0.20f)
    }
    scratchCarShadowPath.close()
    drawPath(path = scratchCarShadowPath, color = Color(0x76000000), alpha = fogAlpha)

    // 2. Tighter deep dark under-chassis footprint polygon connecting near axle diagonally to far axle
    scratchCarShadowPath.rewind()
    scratchCarShadowPath.moveTo(p0x - dirSign * footprint.tireHalfW * 0.50f, p0y + 1.4f * s)
    scratchCarShadowPath.lineTo(p1x + dirSign * footprint.tireHalfW * 0.55f, p1y + 1.8f * s)
    scratchCarShadowPath.lineTo(p2x + dirSign * footprint.tireHalfW * 0.55f, p2y + 1.2f * s)
    scratchCarShadowPath.lineTo(p3x, p3y - 1.5f * s)
    scratchCarShadowPath.close()
    drawPath(path = scratchCarShadowPath, color = Color(0xE4000000), alpha = fogAlpha)

    // 3. 3 crisp pitch-black tire contact occlusion patches tightly hugging near-outer, near-inner, and far-side wheels
    val tireW = footprint.tireHalfW * 2.15f
    val tireH = (6.6f * s).coerceAtLeast(2.6f)
    drawOval(
        color = Color(0xF2000000),
        topLeft = Offset(p0x - tireW * 0.5f, p0y - tireH * 0.64f),
        size = Size(tireW, tireH),
        alpha = fogAlpha
    )
    drawOval(
        color = Color(0xF2000000),
        topLeft = Offset(p1x - tireW * 0.54f, p1y - tireH * 0.66f),
        size = Size(tireW * 1.08f, tireH * 1.08f),
        alpha = fogAlpha
    )
    drawOval(
        color = Color(0xF2000000),
        topLeft = Offset(p2x - tireW * 0.46f, p2y - tireH * 0.64f),
        size = Size(tireW * 0.92f, tireH * 0.96f),
        alpha = fogAlpha
    )
}

private fun DrawScope.drawCarRoadMotionWake(
    car: TrafficVehicle,
    x: Float,
    y: Float,
    s: Float,
    useSheet: Boolean,
    angleTier: Int,
    nearFaceCenterX: Float,
    nearFaceW: Float,
    footprint: CarShadowFootprint,
    absSpeed: Float,
    animTime: Float,
    fogFactor: Float,
    fogColor: Color,
    fogAlpha: Float
) {
    val speedFactor = (absSpeed / 110f).coerceIn(0f, 1f)
    val fadeIn = ((absSpeed - 25f) / 15f).coerceIn(0f, 1f)
    val wakeEnv = speedFactor * fadeIn * fogAlpha
    if (wakeEnv <= 0.015f) return

    val fogT = (fogFactor * 0.52f).coerceIn(0f, 0.62f)
    val dustCol = lerpColor(Color(0xFFC8CED6), fogColor, fogT)
    val shimmerCol = lerpColor(Color(0xFF9EA7B2), fogColor, fogT)
    val dirFlowY = if (car.isOncoming) 1f else -1f
    val cycleRate = 3.8f + speedFactor * 2.6f

    // Faint under-bumper air-turbulence shimmer streak
    val pulse = 0.5f + 0.5f * sin(animTime * 34f + car.id * 1.9f)
    val shimmerW = nearFaceW * (0.78f + pulse * 0.08f)
    drawOval(
        color = shimmerCol.copy(alpha = (0.08f + pulse * 0.04f) * wakeEnv),
        topLeft = Offset(x + nearFaceCenterX - shimmerW * 0.5f, y - 1.5f * s),
        size = Size(shimmerW, 4.2f * s)
    )

    if (useSheet && angleTier > 0) {
        // Wake wisps behind near-outer, near-inner, and far-side tires
        for (wIdx in 0..2) {
            val wx: Float
            val wy: Float
            val outSign: Float
            when (wIdx) {
                0 -> {
                    wx = x + footprint.nearOuterX
                    wy = y - footprint.nearOuterLiftY
                    outSign = if (footprint.nearOuterX >= 0f) 1f else -1f
                }
                1 -> {
                    wx = x + footprint.nearInnerX
                    wy = y
                    outSign = if (footprint.nearInnerX >= 0f) 1f else -1f
                }
                else -> {
                    wx = x + footprint.farX
                    wy = y - footprint.farLiftY
                    outSign = if (footprint.farX >= 0f) 1f else -1f
                }
            }
            for (k in 0..1) {
                val drift = ((animTime * cycleRate + k * 0.50f + wIdx * 0.27f + car.id * 0.31f) % 1f)
                val px = wx + outSign * (2.2f + drift * 8.5f) * s
                val py = wy + dirFlowY * (1.2f + drift * 5.2f) * s - drift * 2.8f * s
                val w = (5.2f + drift * 7.8f) * s
                val h = (2.2f + drift * 2.8f) * s
                val alpha = 0.16f * wakeEnv * (1f - drift)
                if (alpha > 0.01f) {
                    drawOval(
                        color = dustCol.copy(alpha = alpha),
                        topLeft = Offset(px - w * 0.5f, py - h * 0.5f),
                        size = Size(w, h)
                    )
                }
            }
        }
    } else {
        for (sideIdx in 0..1) {
            val side = if (sideIdx == 0) -1f else 1f
            val wx = x + nearFaceCenterX + side * nearFaceW * 0.41f
            for (k in 0..1) {
                val drift = ((animTime * cycleRate + k * 0.50f + sideIdx * 0.23f + car.id * 0.31f) % 1f)
                val px = wx + side * (2.5f + drift * 9.5f) * s
                val py = y + dirFlowY * (1.4f + drift * 5.8f) * s - drift * 3.0f * s
                val w = (5.8f + drift * 8.4f) * s
                val h = (2.4f + drift * 3.0f) * s
                val alpha = 0.17f * wakeEnv * (1f - drift)
                if (alpha > 0.01f) {
                    drawOval(
                        color = dustCol.copy(alpha = alpha),
                        topLeft = Offset(px - w * 0.5f, py - h * 0.5f),
                        size = Size(w, h)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCarBrakeSmokeWisps(
    car: TrafficVehicle,
    baseX: Float,
    groundY: Float,
    faceW: Float,
    s: Float,
    absSpeed: Float,
    animTime: Float,
    fogAlpha: Float
) {
    val smokeEnv = (car.brakeSmokeTimer / 0.32f).coerceIn(0f, 1f) *
        ((absSpeed - 12f) / 60f).coerceIn(0.28f, 1f)
    val baseAlpha = (0.36f * smokeEnv * fogAlpha).coerceIn(0f, 0.42f)
    if (baseAlpha <= 0.015f) return

    val tireXRatio = when (car.type) {
        CarType.TRUCK -> if (car.isOncoming) 0.384f else 0.358f
        CarType.MINIBUS -> if (car.isOncoming) 0.355f else 0.380f
        CarType.SUV -> if (car.isOncoming) 0.367f else 0.402f
        CarType.TAXI -> 0.381f
        else -> 0.405f
    }

    for (sideIdx in 0..1) {
        val side = if (sideIdx == 0) -1f else 1f
        val wx = baseX + side * faceW * tireXRatio
        for (k in 0..3) {
            val drift = ((animTime * 4.4f + k * 0.25f + car.id * 0.37f + sideIdx * 0.13f) % 1f)
            val puffX = wx + side * (2.5f + drift * 13.5f) * s + sin(animTime * 8.5f + k * 1.9f) * 2.2f * s
            val puffY = groundY - (2.0f + drift * 17.5f) * s
            val puffR = (4.2f + drift * 8.2f) * s
            val puffAlpha = baseAlpha * (1f - drift)
            if (puffAlpha > 0.015f) {
                drawCircle(
                    color = Color(0xFFD5DCE4).copy(alpha = puffAlpha * 0.48f),
                    radius = puffR * 1.32f,
                    center = Offset(puffX, puffY)
                )
                drawCircle(
                    color = Color(0xFFF2F5F8).copy(alpha = puffAlpha * 0.72f),
                    radius = puffR * 0.74f,
                    center = Offset(puffX, puffY)
                )
            }
        }
    }
}

private fun DrawScope.drawCarSpinningTiresOverlay(
    car: TrafficVehicle,
    faceCenterX: Float,
    faceW: Float,
    bodyH: Float,
    groundYLocal: Float = 0f,
    s: Float,
    absSpeed: Float,
    fogFactor: Float,
    fogColor: Color,
    fogAlpha: Float,
    useAngledTier1Tires: Boolean = false,
    footprint: CarShadowFootprint = sharedCarShadowFootprint
) {
    if (absSpeed < 2f || fogAlpha <= 0.01f) return
    val speedRatio = (absSpeed / 100f).coerceIn(0f, 1.4f)
    val treadPhase = (car.wheelPhase * 0.22f) % 1f
    val fogT = (fogFactor * 0.50f).coerceIn(0f, 0.58f)

    if (useAngledTier1Tires) {
        val bandH = bodyH * (if (car.type == CarType.TRUCK || car.type == CarType.MINIBUS) 0.088f else 0.112f)
        val tireHalfW = (footprint.tireHalfW * 0.72f).coerceAtLeast(1.2f)
        val outerBotY = groundYLocal - footprint.nearOuterLiftY - bodyH * 0.004f
        val innerBotY = groundYLocal - bodyH * 0.004f
        drawSingleTireTreadBand(
            cx = footprint.nearOuterX,
            halfW = tireHalfW,
            botY = outerBotY,
            topY = outerBotY - bandH,
            s = s,
            treadPhase = treadPhase,
            speedRatio = speedRatio,
            isOncoming = car.isOncoming,
            fogT = fogT,
            fogColor = fogColor,
            fogAlpha = fogAlpha
        )
        drawSingleTireTreadBand(
            cx = footprint.nearInnerX,
            halfW = tireHalfW * 0.92f,
            botY = innerBotY,
            topY = innerBotY - bandH,
            s = s,
            treadPhase = treadPhase,
            speedRatio = speedRatio,
            isOncoming = car.isOncoming,
            fogT = fogT,
            fogColor = fogColor,
            fogAlpha = fogAlpha * 0.85f
        )
        return
    }

    if (!car.isOncoming && (car.type == CarType.TRUCK || car.type == CarType.MINIBUS)) {
        val outerCx: Float
        val innerCx: Float
        val tireHalfW: Float
        val botYRatio: Float
        val topYRatio: Float
        if (car.type == CarType.TRUCK) {
            outerCx = 0.418f
            innerCx = 0.295f
            tireHalfW = 0.054f
            botYRatio = 0.004f
            topYRatio = 0.062f
        } else {
            outerCx = 0.431f
            innerCx = 0.328f
            tireHalfW = 0.047f
            botYRatio = 0.004f
            topYRatio = 0.120f
        }
        val halfW = faceW * tireHalfW
        val botY = groundYLocal - bodyH * botYRatio
        val topY = groundYLocal - bodyH * topYRatio
        for (sideIdx in 0..1) {
            val side = if (sideIdx == 0) -1f else 1f
            drawSingleTireTreadBand(
                cx = faceCenterX + side * faceW * outerCx,
                halfW = halfW,
                botY = botY,
                topY = topY,
                s = s,
                treadPhase = treadPhase,
                speedRatio = speedRatio,
                isOncoming = false,
                fogT = fogT,
                fogColor = fogColor,
                fogAlpha = fogAlpha
            )
            drawSingleTireTreadBand(
                cx = faceCenterX + side * faceW * innerCx,
                halfW = halfW,
                botY = botY,
                topY = topY,
                s = s,
                treadPhase = (treadPhase + 0.35f) % 1f,
                speedRatio = speedRatio,
                isOncoming = false,
                fogT = fogT,
                fogColor = fogColor,
                fogAlpha = fogAlpha
            )
        }
        return
    }

    val cxRatio: Float
    val halfWRatio: Float
    val botYRatio = 0.004f
    val topYRatio: Float
    if (car.isOncoming) {
        when (car.type) {
            CarType.SEDAN -> { cxRatio = 0.408f; halfWRatio = 0.064f; topYRatio = 0.102f }
            CarType.SPORTS_CAR -> { cxRatio = 0.410f; halfWRatio = 0.068f; topYRatio = 0.075f }
            CarType.SUV -> { cxRatio = 0.367f; halfWRatio = 0.082f; topYRatio = 0.245f }
            CarType.PICKUP -> { cxRatio = 0.401f; halfWRatio = 0.068f; topYRatio = 0.245f }
            CarType.MINIBUS -> { cxRatio = 0.355f; halfWRatio = 0.052f; topYRatio = 0.135f }
            CarType.TAXI -> { cxRatio = 0.382f; halfWRatio = 0.056f; topYRatio = 0.108f }
            CarType.TRUCK -> { cxRatio = 0.384f; halfWRatio = 0.060f; topYRatio = 0.132f }
            CarType.POLICE_CRUISER -> { cxRatio = 0.410f; halfWRatio = 0.064f; topYRatio = 0.112f }
        }
    } else {
        when (car.type) {
            CarType.SEDAN -> { cxRatio = 0.410f; halfWRatio = 0.064f; topYRatio = 0.112f }
            CarType.SPORTS_CAR -> { cxRatio = 0.408f; halfWRatio = 0.072f; topYRatio = 0.130f }
            CarType.SUV -> { cxRatio = 0.402f; halfWRatio = 0.078f; topYRatio = 0.220f }
            CarType.PICKUP -> { cxRatio = 0.400f; halfWRatio = 0.068f; topYRatio = 0.112f }
            CarType.TAXI -> { cxRatio = 0.381f; halfWRatio = 0.056f; topYRatio = 0.155f }
            CarType.POLICE_CRUISER -> { cxRatio = 0.410f; halfWRatio = 0.062f; topYRatio = 0.118f }
            CarType.MINIBUS -> { cxRatio = 0.380f; halfWRatio = 0.095f; topYRatio = 0.120f }
            CarType.TRUCK -> { cxRatio = 0.358f; halfWRatio = 0.105f; topYRatio = 0.062f }
        }
    }

    val halfW = faceW * halfWRatio
    val botY = groundYLocal - bodyH * botYRatio
    val topY = groundYLocal - bodyH * topYRatio
    for (sideIdx in 0..1) {
        val side = if (sideIdx == 0) -1f else 1f
        drawSingleTireTreadBand(
            cx = faceCenterX + side * faceW * cxRatio,
            halfW = halfW,
            botY = botY,
            topY = topY,
            s = s,
            treadPhase = treadPhase,
            speedRatio = speedRatio,
            isOncoming = car.isOncoming,
            fogT = fogT,
            fogColor = fogColor,
            fogAlpha = fogAlpha
        )
    }
}

private fun DrawScope.drawSheetSideWheelsSpinOverlay(
    car: TrafficVehicle,
    angleTier: Int,
    dirSign: Float,
    targetW: Float,
    targetH: Float,
    groundPinOffsetY: Float = 0f,
    s: Float,
    absSpeed: Float,
    fogFactor: Float,
    fogColor: Color,
    fogAlpha: Float
) {
    if (absSpeed < 2f || fogAlpha <= 0.01f) return
    val nearCxNorm: Float
    val nearCyNorm: Float
    val nearRxNorm: Float
    val nearRyNorm: Float
    val farCxNorm: Float
    val farCyNorm: Float
    val farRxNorm: Float
    val farRyNorm: Float

    when (car.type) {
        CarType.SEDAN -> {
            if (angleTier < 2) return
            if (car.isOncoming) {
                nearCxNorm = 0.015f; nearCyNorm = 0.165f; nearRxNorm = 0.034f; nearRyNorm = 0.085f
                farCxNorm = 0.390f; farCyNorm = 0.340f; farRxNorm = 0.024f; farRyNorm = 0.070f
            } else {
                nearCxNorm = 0.052f; nearCyNorm = 0.160f; nearRxNorm = 0.036f; nearRyNorm = 0.088f
                farCxNorm = 0.415f; farCyNorm = 0.340f; farRxNorm = 0.024f; farRyNorm = 0.072f
            }
        }
        CarType.SPORTS_CAR -> {
            if (angleTier < 2) return
            if (car.isOncoming) {
                nearCxNorm = 0.060f; nearCyNorm = 0.170f; nearRxNorm = 0.040f; nearRyNorm = 0.090f
                farCxNorm = 0.390f; farCyNorm = 0.360f; farRxNorm = 0.026f; farRyNorm = 0.078f
            } else {
                nearCxNorm = 0.072f; nearCyNorm = 0.170f; nearRxNorm = 0.042f; nearRyNorm = 0.092f
                farCxNorm = 0.405f; farCyNorm = 0.370f; farRxNorm = 0.028f; farRyNorm = 0.080f
            }
        }
        CarType.SUV -> {
            if (angleTier == 1) {
                if (car.isOncoming) {
                    nearCxNorm = 0.174f; nearCyNorm = 0.185f; nearRxNorm = 0.026f; nearRyNorm = 0.088f
                    farCxNorm = 0.270f; farCyNorm = 0.250f; farRxNorm = 0.016f; farRyNorm = 0.065f
                } else {
                    nearCxNorm = 0.175f; nearCyNorm = 0.185f; nearRxNorm = 0.028f; nearRyNorm = 0.088f
                    farCxNorm = 0.265f; farCyNorm = 0.250f; farRxNorm = 0.016f; farRyNorm = 0.065f
                }
            } else {
                if (car.isOncoming) {
                    nearCxNorm = -0.022f; nearCyNorm = 0.185f; nearRxNorm = 0.044f; nearRyNorm = 0.092f
                    farCxNorm = 0.375f; farCyNorm = 0.270f; farRxNorm = 0.030f; farRyNorm = 0.080f
                } else {
                    nearCxNorm = 0.018f; nearCyNorm = 0.190f; nearRxNorm = 0.042f; nearRyNorm = 0.092f
                    farCxNorm = 0.395f; farCyNorm = 0.250f; farRxNorm = 0.030f; farRyNorm = 0.080f
                }
            }
        }
        CarType.TRUCK -> {
            if (angleTier == 1) {
                if (car.isOncoming) {
                    nearCxNorm = 0.088f; nearCyNorm = 0.145f; nearRxNorm = 0.018f; nearRyNorm = 0.070f
                    farCxNorm = 0.248f; farCyNorm = 0.190f; farRxNorm = 0.016f; farRyNorm = 0.062f
                } else {
                    nearCxNorm = 0.082f; nearCyNorm = 0.145f; nearRxNorm = 0.022f; nearRyNorm = 0.076f
                    farCxNorm = 0.305f; farCyNorm = 0.240f; farRxNorm = 0.014f; farRyNorm = 0.060f
                }
            } else {
                if (car.isOncoming) {
                    nearCxNorm = -0.022f; nearCyNorm = 0.150f; nearRxNorm = 0.024f; nearRyNorm = 0.075f
                    farCxNorm = 0.272f; farCyNorm = 0.200f; farRxNorm = 0.024f; farRyNorm = 0.068f
                } else {
                    nearCxNorm = 0.011f; nearCyNorm = 0.145f; nearRxNorm = 0.032f; nearRyNorm = 0.078f
                    farCxNorm = 0.415f; farCyNorm = 0.230f; farRxNorm = 0.022f; farRyNorm = 0.066f
                }
            }
        }
        CarType.PICKUP -> {
            if (angleTier == 1) {
                if (car.isOncoming) {
                    nearCxNorm = 0.080f; nearCyNorm = 0.175f; nearRxNorm = 0.052f; nearRyNorm = 0.140f
                    farCxNorm = 0.312f; farCyNorm = 0.275f; farRxNorm = 0.032f; farRyNorm = 0.105f
                } else {
                    nearCxNorm = 0.135f; nearCyNorm = 0.175f; nearRxNorm = 0.045f; nearRyNorm = 0.120f
                    farCxNorm = 0.335f; farCyNorm = 0.275f; farRxNorm = 0.028f; farRyNorm = 0.095f
                }
            } else {
                if (car.isOncoming) {
                    nearCxNorm = -0.008f; nearCyNorm = 0.180f; nearRxNorm = 0.058f; nearRyNorm = 0.145f
                    farCxNorm = 0.365f; farCyNorm = 0.295f; farRxNorm = 0.042f; farRyNorm = 0.115f
                } else {
                    nearCxNorm = 0.032f; nearCyNorm = 0.175f; nearRxNorm = 0.055f; nearRyNorm = 0.140f
                    farCxNorm = 0.398f; farCyNorm = 0.290f; farRxNorm = 0.038f; farRyNorm = 0.110f
                }
            }
        }
        CarType.MINIBUS -> {
            if (angleTier < 2) return
            if (car.isOncoming) {
                nearCxNorm = -0.082f; nearCyNorm = 0.145f; nearRxNorm = 0.048f; nearRyNorm = 0.110f
                farCxNorm = 0.335f; farCyNorm = 0.195f; farRxNorm = 0.034f; farRyNorm = 0.095f
            } else {
                nearCxNorm = 0.025f; nearCyNorm = 0.145f; nearRxNorm = 0.044f; nearRyNorm = 0.105f
                farCxNorm = 0.392f; farCyNorm = 0.205f; farRxNorm = 0.032f; farRyNorm = 0.088f
            }
        }
        CarType.TAXI -> {
            if (angleTier < 2) return
            if (car.isOncoming) {
                nearCxNorm = 0.036f; nearCyNorm = 0.165f; nearRxNorm = 0.048f; nearRyNorm = 0.125f
                farCxNorm = 0.346f; farCyNorm = 0.295f; farRxNorm = 0.030f; farRyNorm = 0.100f
            } else {
                nearCxNorm = 0.112f; nearCyNorm = 0.165f; nearRxNorm = 0.044f; nearRyNorm = 0.125f
                farCxNorm = 0.382f; farCyNorm = 0.265f; farRxNorm = 0.030f; farRyNorm = 0.100f
            }
        }
        CarType.POLICE_CRUISER -> {
            if (angleTier == 1) {
                if (!car.isOncoming) return
                nearCxNorm = 0.135f; nearCyNorm = 0.170f; nearRxNorm = 0.032f; nearRyNorm = 0.115f
                farCxNorm = 0.320f; farCyNorm = 0.265f; farRxNorm = 0.022f; farRyNorm = 0.095f
            } else {
                if (car.isOncoming) {
                    nearCxNorm = 0.056f; nearCyNorm = 0.175f; nearRxNorm = 0.048f; nearRyNorm = 0.125f
                    farCxNorm = 0.366f; farCyNorm = 0.290f; farRxNorm = 0.032f; farRyNorm = 0.105f
                } else {
                    nearCxNorm = 0.072f; nearCyNorm = 0.165f; nearRxNorm = 0.048f; nearRyNorm = 0.125f
                    farCxNorm = 0.390f; farCyNorm = 0.285f; farRxNorm = 0.032f; farRyNorm = 0.105f
                }
            }
        }
    }

    val fogT = (fogFactor * 0.50f).coerceIn(0f, 0.58f)
    val rotDir = dirSign * (if (car.isOncoming) -1f else 1f)
    val spinPhase = car.wheelPhase * 1.45f * rotDir
    val spokes = if (car.type == CarType.TRUCK || car.type == CarType.MINIBUS || car.type == CarType.TAXI) 4 else 5

    drawSheetWheelRimSpin(
        cx = nearCxNorm * dirSign * targetW,
        cy = -nearCyNorm * targetH + groundPinOffsetY,
        rx = nearRxNorm * targetW,
        ry = nearRyNorm * targetH,
        s = s,
        absSpeed = absSpeed,
        spinPhase = spinPhase,
        spokes = spokes,
        depthWeight = 1f,
        fogT = fogT,
        fogColor = fogColor,
        fogAlpha = fogAlpha
    )
    drawSheetWheelRimSpin(
        cx = farCxNorm * dirSign * targetW,
        cy = -farCyNorm * targetH + groundPinOffsetY,
        rx = farRxNorm * targetW,
        ry = farRyNorm * targetH,
        s = s,
        absSpeed = absSpeed,
        spinPhase = spinPhase + 0.9f,
        spokes = spokes,
        depthWeight = 0.80f,
        fogT = fogT,
        fogColor = fogColor,
        fogAlpha = fogAlpha
    )
}

private fun DrawScope.drawSheetWheelRimSpin(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    s: Float,
    absSpeed: Float,
    spinPhase: Float,
    spokes: Int,
    depthWeight: Float,
    fogT: Float,
    fogColor: Color,
    fogAlpha: Float
) {
    if (rx < 1.2f || ry < 1.2f) return
    val rimRx = rx * 0.56f
    val rimRy = ry * 0.56f
    val hubRx = rx * 0.17f
    val hubRy = ry * 0.17f
    val speedNorm = (absSpeed / 125f).coerceIn(0f, 1f)
    val rimMotionT = ((absSpeed - 28f) / 72f).coerceIn(0f, 1f)

    val alloyBrightCol = lerpColor(Color(0xFFF2F7FC), fogColor, fogT)
    val alloyDimCol = lerpColor(Color(0xFF9AA5B4), fogColor, fogT)
    val darkCol = lerpColor(Color(0xFF101319), fogColor, fogT)

    // High-contrast alternating bright/dark spinning spokes so even black steel police rims show rolling motion
    val spokeAlpha = (0.62f - speedNorm * 0.16f).coerceIn(0.34f, 0.62f) * fogAlpha * depthWeight
    val spokeStep = 6.2831855f / spokes
    val darkW = (rx * 0.25f).coerceAtLeast(1.2f * s).coerceAtLeast(1.1f)
    val brightW = (rx * 0.15f).coerceAtLeast(0.9f * s).coerceAtLeast(0.8f)
    for (i in 0 until spokes) {
        val ang = spinPhase + i * spokeStep
        val dx = kotlin.math.cos(ang)
        val dy = kotlin.math.sin(ang)
        val isBrightSpoke = (i and 1) == 0
        drawLine(
            color = darkCol.copy(alpha = spokeAlpha * (if (isBrightSpoke) 0.78f else 0.92f)),
            start = Offset(cx + dx * hubRx, cy + dy * hubRy),
            end = Offset(cx + dx * rimRx * 0.98f, cy + dy * rimRy * 0.98f),
            strokeWidth = darkW
        )
        drawLine(
            color = (if (isBrightSpoke) alloyBrightCol else alloyDimCol).copy(
                alpha = spokeAlpha * (if (isBrightSpoke) 1.0f else 0.58f)
            ),
            start = Offset(cx + dx * hubRx, cy + dy * hubRy),
            end = Offset(cx + dx * rimRx * 0.94f, cy + dy * rimRy * 0.94f),
            strokeWidth = brightW
        )
    }

    // Center hub cap + crisp rotating off-center specular glint
    drawOval(
        color = alloyBrightCol.copy(alpha = 0.36f * fogAlpha * depthWeight),
        topLeft = Offset(cx - hubRx, cy - hubRy),
        size = Size(hubRx * 2f, hubRy * 2f)
    )
    val glintR = (rx * 0.085f).coerceAtLeast(0.9f)
    drawCircle(
        color = alloyBrightCol.copy(alpha = 0.62f * fogAlpha * depthWeight),
        radius = glintR,
        center = Offset(
            cx + kotlin.math.cos(spinPhase) * hubRx * 0.65f,
            cy + kotlin.math.sin(spinPhase) * hubRy * 0.65f
        )
    )

    // Visible rim motion ring + rotating tire sidewall glint arcs (> 28 km/h)
    if (rimMotionT > 0.02f) {
        val ringAlpha = (0.14f + rimMotionT * 0.34f) * fogAlpha * depthWeight
        val ringW = (rx * 0.16f).coerceAtLeast(0.9f)
        val ringRx = rimRx * 0.80f
        val ringRy = rimRy * 0.80f
        val step = 0.7853982f // PI / 4 (8-segment zero-alloc blur ring)
        var prevX = cx + ringRx
        var prevY = cy
        for (k in 1..8) {
            val a = k * step
            val nx = cx + kotlin.math.cos(a) * ringRx
            val ny = cy + kotlin.math.sin(a) * ringRy
            drawLine(
                color = alloyBrightCol.copy(alpha = ringAlpha),
                start = Offset(prevX, prevY),
                end = Offset(nx, ny),
                strokeWidth = ringW
            )
            prevX = nx
            prevY = ny
        }

        // Dual opposing tire-sidewall rotating motion streaks
        val streakAlpha = (0.16f + rimMotionT * 0.30f) * fogAlpha * depthWeight
        val treadRx = rx * 0.84f
        val treadRy = ry * 0.84f
        for (arcIdx in 0..1) {
            val a0 = spinPhase * 1.35f + arcIdx * 3.1415927f
            val a1 = a0 + 0.62f
            drawLine(
                color = alloyBrightCol.copy(alpha = streakAlpha),
                start = Offset(cx + kotlin.math.cos(a0) * treadRx, cy + kotlin.math.sin(a0) * treadRy),
                end = Offset(cx + kotlin.math.cos(a1) * treadRx, cy + kotlin.math.sin(a1) * treadRy),
                strokeWidth = (rx * 0.13f).coerceAtLeast(0.8f)
            )
        }
    }
}

private fun DrawScope.drawSingleTireTreadBand(
    cx: Float,
    halfW: Float,
    botY: Float,
    topY: Float,
    s: Float,
    treadPhase: Float,
    speedRatio: Float,
    isOncoming: Boolean,
    fogT: Float,
    fogColor: Color,
    fogAlpha: Float
) {
    val tireH = botY - topY
    if (halfW < 1.1f || tireH < 1.4f) return
    val effectivePhase = if (isOncoming) treadPhase else ((1f - treadPhase) % 1f + 1f) % 1f

    clipRect(left = cx - halfW, top = topY, right = cx + halfW, bottom = botY) {
        if (speedRatio > 0.25f) {
            val blurAlpha = ((speedRatio - 0.25f) * 0.44f * fogAlpha).coerceIn(0f, 0.38f)
            val blurCol = lerpColor(Color(0xFF282D35), fogColor, fogT).copy(alpha = blurAlpha)
            drawRect(
                color = blurCol,
                topLeft = Offset(cx - halfW * 0.56f, topY),
                size = Size(halfW * 1.12f, tireH)
            )
        }

        val bandCount = if (tireH > 16f * s) 4 else 3
        val step = tireH / (bandCount - 1).toFloat()
        val grooveAlpha = ((0.82f - speedRatio * 0.20f) * fogAlpha).coerceIn(0.32f, 0.82f)
        val sheenAlpha = ((0.26f + speedRatio * 0.22f) * fogAlpha).coerceIn(0.14f, 0.48f)
        val grooveStroke = (1.45f * s + speedRatio * 0.70f * s).coerceIn(0.9f, 3.6f)
        val sheenStroke = (1.20f * s + speedRatio * 0.50f * s).coerceIn(0.75f, 2.8f)

        val grooveCol = lerpColor(Color(0xFF050608), fogColor, fogT * 0.45f).copy(alpha = grooveAlpha)
        val sipeCol = grooveCol.copy(alpha = grooveAlpha * 0.72f)
        val blockBaseCol = lerpColor(Color(0xFFE0E7F0), fogColor, fogT)

        for (i in -1 until bandCount) {
            val cy = topY + (i + effectivePhase) * step
            val normY = ((cy - topY) / tireH).coerceIn(0f, 1f)
            val sheenBell = (0.38f + 0.62f * sin(normY * Math.PI.toFloat())).coerceIn(0f, 1f)
            val isEvenRib = (i and 1) == 0
            val ribContrast = if (isEvenRib) 1.0f else 0.58f
            val sheenCol = blockBaseCol.copy(alpha = sheenAlpha * sheenBell * ribContrast)

            drawLine(
                color = sheenCol,
                start = Offset(cx - halfW * 0.74f, cy - 1.3f * s),
                end = Offset(cx + halfW * 0.74f, cy - 1.3f * s),
                strokeWidth = sheenStroke,
                cap = StrokeCap.Round
            )

            // Subtle asymmetric tread shoulder lug block alternating left/right for unmistakable rolling read
            val blockSide = if (isEvenRib) -1f else 1f
            val blockW = halfW * 0.52f
            val blockH = (step * 0.34f).coerceAtLeast(1.2f)
            drawRect(
                color = blockBaseCol.copy(alpha = sheenAlpha * 0.78f * sheenBell),
                topLeft = Offset(cx + blockSide * halfW * 0.44f - blockW * 0.5f, cy - blockH * 0.65f),
                size = Size(blockW, blockH)
            )

            val bow = (1.45f * s) * (0.4f + normY * 0.8f)
            drawLine(
                color = grooveCol,
                start = Offset(cx - halfW * 0.84f, cy),
                end = Offset(cx, cy + bow),
                strokeWidth = grooveStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = grooveCol,
                start = Offset(cx, cy + bow),
                end = Offset(cx + halfW * 0.84f, cy),
                strokeWidth = grooveStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = sipeCol,
                start = Offset(cx, cy - step * 0.22f),
                end = Offset(cx, cy + step * 0.34f),
                strokeWidth = (1.05f * s).coerceAtLeast(0.65f),
                cap = StrokeCap.Round
            )
        }

        if (speedRatio > 0.45f) {
            val streakAlpha = ((speedRatio - 0.45f) * 0.56f * fogAlpha).coerceIn(0f, 0.42f)
            val shimmerShift = ((effectivePhase * 2f) % 1f) * (tireH * 0.35f)
            val streakCol = lerpColor(Color(0xFFE2E9F2), fogColor, fogT).copy(alpha = streakAlpha)
            val streakW = (1.1f * s).coerceAtLeast(0.75f)
            for (lIdx in carTireBlurLanes.indices) {
                val lx = cx + halfW * carTireBlurLanes[lIdx]
                drawLine(
                    color = streakCol,
                    start = Offset(lx, topY + shimmerShift * 0.4f),
                    end = Offset(lx, botY - 1.0f * s),
                    strokeWidth = streakW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawTruckHeavyDetails(
    car: TrafficVehicle,
    faceCenterX: Float,
    faceW: Float,
    bodyH: Float,
    groundYLocal: Float = 0f,
    s: Float,
    absSpeed: Float,
    animTime: Float,
    fogFactor: Float,
    fogColor: Color,
    fogAlpha: Float,
    mudflapAlphaMul: Float = 1f
) {
    val sp = (absSpeed / 90f).coerceIn(0f, 1.25f)
    val fogT = (fogFactor * 0.50f).coerceIn(0f, 0.58f)

    // 1. Rear mudflap sway fluttering with road speed & body roll
    if (!car.isOncoming && absSpeed >= 4f && mudflapAlphaMul > 0.02f) {
        val flapW = faceW * 0.214f
        val flapH = bodyH * 0.022f
        val trimH = bodyH * 0.011f
        val flapBaseY = groundYLocal - bodyH * 0.072f
        val rollSwayX = -car.bodyRollDeg * 0.32f * s
        val flapBodyCol = lerpColor(Color(0xFF171B22), fogColor, fogT).copy(alpha = 0.82f * fogAlpha * mudflapAlphaMul)
        val flapTrimCol = lerpColor(Color(0xFFD5E1EC), fogColor, fogT).copy(alpha = 0.85f * fogAlpha * mudflapAlphaMul)

        for (sideIdx in 0..1) {
            val side = if (sideIdx == 0) -1f else 1f
            val flutter = sin(animTime * (14f + sp * 9f) + car.id * 1.3f + sideIdx * 0.85f) *
                (0.9f + sp * 2.0f) * s
            val liftY = -abs(flutter) * 0.32f
            val fx = faceCenterX + side * faceW * 0.357f + rollSwayX + flutter
            val fy = flapBaseY + liftY
            drawRect(
                color = flapBodyCol,
                topLeft = Offset(fx - flapW * 0.5f, fy - flapH),
                size = Size(flapW, flapH)
            )
            drawRect(
                color = flapTrimCol,
                topLeft = Offset(fx - flapW * 0.46f, fy - trimH),
                size = Size(flapW * 0.92f, trimH)
            )
        }
    }

    // 2. Faint diesel exhaust soot puffs when cruising or accelerating
    if (absSpeed > 15f && !car.isCrashed) {
        val throttleFactor = if (car.isTrafficBraking || car.brakeStopTimer > 0f) 0.35f else 1.0f
        val exhaustAlpha = (0.20f * throttleFactor * fogAlpha).coerceIn(0f, 0.24f)
        if (exhaustAlpha > 0.015f) {
            val exX = faceCenterX - faceW * (if (car.isOncoming) 0.40f else 0.24f)
            val exY = groundYLocal - bodyH * (if (car.isOncoming) 0.14f else 0.10f)
            val puffRate = 2.6f + sp * 1.8f
            val sootColOuter = lerpColor(Color(0xFF424850), fogColor, fogT)
            val sootColInner = lerpColor(Color(0xFF5D6570), fogColor, fogT)

            for (k in 0..2) {
                val drift = ((animTime * puffRate + k * 0.33f + car.id * 0.29f) % 1f)
                val px = exX - drift * (10f + sp * 6f) * s + sin(animTime * 5f + k * 2.1f) * 2.2f * s
                val py = exY - drift * (18f + sp * 10f) * s
                val r = (3.4f + drift * 7.2f) * s
                val alpha = exhaustAlpha * (1f - drift)
                if (alpha > 0.01f) {
                    drawCircle(
                        color = sootColOuter.copy(alpha = alpha * 0.65f),
                        radius = r * 1.25f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = sootColInner.copy(alpha = alpha),
                        radius = r * 0.72f,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTrafficSideFlank3D(
    car: TrafficVehicle,
    s: Float,
    faceCenterX: Float,
    faceW: Float,
    targetH: Float,
    sideSign: Float,
    sideProjW: Float,
    absTurn: Float,
    lookaheadCurve: Float,
    fogFactor: Float,
    fogColor: Color,
    fogAlpha: Float,
    isNight: Boolean,
    isFarDistant: Boolean
) {
    val nearX = faceCenterX + sideSign * faceW * 0.43f
    val farX = nearX + sideSign * sideProjW
    val farScale = (1f - 0.16f * absTurn).coerceIn(0.80f, 0.96f)
    val farGroundY = -targetH * 0.095f * absTurn

    fun uFromT(t: Float): Float = if (car.isOncoming) 1f - t else t
    fun pxT(t: Float): Float {
        val u = uFromT(t)
        return nearX + (farX - nearX) * u
    }
    fun pyT(t: Float, hRatio: Float): Float {
        val u = uFromT(t)
        return farGroundY * u - targetH * hRatio * (1f - (1f - farScale) * u)
    }

    val rawBody = when (car.type) {
        CarType.TRUCK -> Color(0xFFE0E5EA)
        CarType.TAXI -> Color(0xFFF6C21A)
        CarType.POLICE_CRUISER -> Color(0xFF1A1E24)
        CarType.SEDAN, CarType.SPORTS_CAR, CarType.SUV, CarType.PICKUP, CarType.MINIBUS -> Color(car.color)
    }
    val litRaw = if (sideSign > 0f) {
        lerpColor(rawBody, Color.White, 0.10f)
    } else {
        Color(
            red = (rawBody.red * 0.68f).coerceIn(0f, 1f),
            green = (rawBody.green * 0.68f).coerceIn(0f, 1f),
            blue = (rawBody.blue * 0.68f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val nightRaw = if (isNight) lerpColor(litRaw, Color(0xFF1A2230), 0.34f) else litRaw
    val fogT = (fogFactor * 0.52f).coerceIn(0f, 0.62f)
    val bodyColor = lerpColor(nightRaw, fogColor, fogT).copy(alpha = fogAlpha)
    val sillColor = lerpColor(
        if (isNight) Color(0xFF181C22) else Color(0xFF282E36),
        fogColor,
        fogT
    ).copy(alpha = fogAlpha)
    val glassBase = if (isNight) Color(0xFF243447) else Color(0xFF19242E)
    val glassColor = lerpColor(glassBase, fogColor, fogT * 0.85f).copy(alpha = (0.94f * fogAlpha).coerceIn(0f, 1f))
    val trimHighlight = lerpColor(Color.White, fogColor, fogT).copy(alpha = 0.22f * fogAlpha)

    // 1. Main extruded side body silhouette (t = 0 is rear, t = 1 is front)
    scratchCarSidePath.reset()
    when (car.type) {
        CarType.TRUCK -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.22f))
            scratchCarSidePath.lineTo(pxT(0.00f), pyT(0.00f, 0.94f))
            scratchCarSidePath.lineTo(pxT(0.76f), pyT(0.76f, 0.94f))
            scratchCarSidePath.lineTo(pxT(0.76f), pyT(0.76f, 0.84f))
            scratchCarSidePath.lineTo(pxT(0.90f), pyT(0.90f, 0.83f))
            scratchCarSidePath.lineTo(pxT(0.98f), pyT(0.98f, 0.56f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.14f))
            scratchCarSidePath.lineTo(pxT(0.76f), pyT(0.76f, 0.14f))
            scratchCarSidePath.lineTo(pxT(0.76f), pyT(0.76f, 0.22f))
            scratchCarSidePath.close()
        }
        CarType.MINIBUS -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.14f))
            scratchCarSidePath.lineTo(pxT(0.02f), pyT(0.02f, 0.92f))
            scratchCarSidePath.lineTo(pxT(0.86f), pyT(0.86f, 0.93f))
            scratchCarSidePath.lineTo(pxT(0.98f), pyT(0.98f, 0.58f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.14f))
            scratchCarSidePath.close()
        }
        CarType.SUV -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.17f))
            scratchCarSidePath.lineTo(pxT(0.03f), pyT(0.03f, 0.86f))
            scratchCarSidePath.lineTo(pxT(0.72f), pyT(0.72f, 0.88f))
            scratchCarSidePath.lineTo(pxT(0.84f), pyT(0.84f, 0.56f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.52f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.17f))
            scratchCarSidePath.close()
        }
        CarType.PICKUP -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.17f))
            scratchCarSidePath.lineTo(pxT(0.00f), pyT(0.00f, 0.54f))
            scratchCarSidePath.lineTo(pxT(0.47f), pyT(0.47f, 0.54f))
            scratchCarSidePath.lineTo(pxT(0.50f), pyT(0.50f, 0.88f))
            scratchCarSidePath.lineTo(pxT(0.74f), pyT(0.74f, 0.88f))
            scratchCarSidePath.lineTo(pxT(0.84f), pyT(0.84f, 0.56f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.52f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.17f))
            scratchCarSidePath.close()
        }
        CarType.SPORTS_CAR -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.13f))
            scratchCarSidePath.lineTo(pxT(0.02f), pyT(0.02f, 0.54f))
            scratchCarSidePath.lineTo(pxT(0.22f), pyT(0.22f, 0.56f))
            scratchCarSidePath.lineTo(pxT(0.42f), pyT(0.42f, 0.84f))
            scratchCarSidePath.lineTo(pxT(0.64f), pyT(0.64f, 0.84f))
            scratchCarSidePath.lineTo(pxT(0.82f), pyT(0.82f, 0.48f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.38f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.13f))
            scratchCarSidePath.close()
        }
        CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> {
            scratchCarSidePath.moveTo(pxT(0.00f), pyT(0.00f, 0.14f))
            scratchCarSidePath.lineTo(pxT(0.01f), pyT(0.01f, 0.56f))
            scratchCarSidePath.lineTo(pxT(0.18f), pyT(0.18f, 0.58f))
            scratchCarSidePath.lineTo(pxT(0.30f), pyT(0.30f, 0.89f))
            scratchCarSidePath.lineTo(pxT(0.66f), pyT(0.66f, 0.89f))
            scratchCarSidePath.lineTo(pxT(0.80f), pyT(0.80f, 0.54f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.48f))
            scratchCarSidePath.lineTo(pxT(1.00f), pyT(1.00f, 0.14f))
            scratchCarSidePath.close()
        }
    }
    drawPath(scratchCarSidePath, bodyColor)

    // 2. Lower chassis rail / rocker sill trim & Police white patrol door
    scratchCarTrimPath.reset()
    when (car.type) {
        CarType.TRUCK -> {
            scratchCarTrimPath.moveTo(pxT(0.02f), pyT(0.02f, 0.13f))
            scratchCarTrimPath.lineTo(pxT(0.02f), pyT(0.02f, 0.22f))
            scratchCarTrimPath.lineTo(pxT(0.76f), pyT(0.76f, 0.22f))
            scratchCarTrimPath.lineTo(pxT(0.76f), pyT(0.76f, 0.13f))
            scratchCarTrimPath.close()
            drawPath(scratchCarTrimPath, sillColor)
        }
        CarType.POLICE_CRUISER -> {
            scratchCarTrimPath.moveTo(pxT(0.28f), pyT(0.28f, 0.16f))
            scratchCarTrimPath.lineTo(pxT(0.28f), pyT(0.28f, 0.56f))
            scratchCarTrimPath.lineTo(pxT(0.68f), pyT(0.68f, 0.56f))
            scratchCarTrimPath.lineTo(pxT(0.68f), pyT(0.68f, 0.16f))
            scratchCarTrimPath.close()
            val doorCol = lerpColor(Color(0xFFF3F6FA), fogColor, fogT).copy(alpha = fogAlpha)
            drawPath(scratchCarTrimPath, doorCol)
        }
        else -> {
            val sillTop = if (car.type == CarType.SUV || car.type == CarType.PICKUP) 0.26f else 0.22f
            val sillBot = if (car.type == CarType.SPORTS_CAR) 0.13f else 0.15f
            scratchCarTrimPath.moveTo(pxT(0.02f), pyT(0.02f, sillBot))
            scratchCarTrimPath.lineTo(pxT(0.02f), pyT(0.02f, sillTop))
            scratchCarTrimPath.lineTo(pxT(0.98f), pyT(0.98f, sillTop))
            scratchCarTrimPath.lineTo(pxT(0.98f), pyT(0.98f, sillBot))
            scratchCarTrimPath.close()
            drawPath(scratchCarTrimPath, sillColor)
        }
    }

    // 3. Side cabin windows + type-specific accent details (roof rack, taxi stripe, intake vent)
    scratchCarGlassPath.reset()
    when (car.type) {
        CarType.TRUCK -> {
            scratchCarGlassPath.moveTo(pxT(0.79f), pyT(0.79f, 0.56f))
            scratchCarGlassPath.lineTo(pxT(0.79f), pyT(0.79f, 0.80f))
            scratchCarGlassPath.lineTo(pxT(0.89f), pyT(0.89f, 0.80f))
            scratchCarGlassPath.lineTo(pxT(0.95f), pyT(0.95f, 0.58f))
            scratchCarGlassPath.close()
        }
        CarType.MINIBUS -> {
            scratchCarGlassPath.moveTo(pxT(0.09f), pyT(0.09f, 0.52f))
            scratchCarGlassPath.lineTo(pxT(0.09f), pyT(0.09f, 0.80f))
            scratchCarGlassPath.lineTo(pxT(0.84f), pyT(0.84f, 0.80f))
            scratchCarGlassPath.lineTo(pxT(0.92f), pyT(0.92f, 0.56f))
            scratchCarGlassPath.close()
        }
        CarType.SUV -> {
            scratchCarGlassPath.moveTo(pxT(0.11f), pyT(0.11f, 0.54f))
            scratchCarGlassPath.lineTo(pxT(0.13f), pyT(0.13f, 0.81f))
            scratchCarGlassPath.lineTo(pxT(0.69f), pyT(0.69f, 0.81f))
            scratchCarGlassPath.lineTo(pxT(0.78f), pyT(0.78f, 0.56f))
            scratchCarGlassPath.close()
        }
        CarType.PICKUP -> {
            scratchCarGlassPath.moveTo(pxT(0.53f), pyT(0.53f, 0.56f))
            scratchCarGlassPath.lineTo(pxT(0.53f), pyT(0.53f, 0.81f))
            scratchCarGlassPath.lineTo(pxT(0.71f), pyT(0.71f, 0.81f))
            scratchCarGlassPath.lineTo(pxT(0.79f), pyT(0.79f, 0.57f))
            scratchCarGlassPath.close()
        }
        CarType.SPORTS_CAR -> {
            scratchCarGlassPath.moveTo(pxT(0.28f), pyT(0.28f, 0.53f))
            scratchCarGlassPath.lineTo(pxT(0.44f), pyT(0.44f, 0.77f))
            scratchCarGlassPath.lineTo(pxT(0.63f), pyT(0.63f, 0.77f))
            scratchCarGlassPath.lineTo(pxT(0.76f), pyT(0.76f, 0.52f))
            scratchCarGlassPath.close()
        }
        CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> {
            scratchCarGlassPath.moveTo(pxT(0.23f), pyT(0.23f, 0.55f))
            scratchCarGlassPath.lineTo(pxT(0.32f), pyT(0.32f, 0.82f))
            scratchCarGlassPath.lineTo(pxT(0.64f), pyT(0.64f, 0.82f))
            scratchCarGlassPath.lineTo(pxT(0.75f), pyT(0.75f, 0.55f))
            scratchCarGlassPath.close()
        }
    }
    drawPath(scratchCarGlassPath, glassColor)

    if (!isFarDistant && sideProjW > 5f * s) {
        // Subtle window pillar & specular shoulder highlight
        drawLine(
            color = trimHighlight,
            start = Offset(pxT(0.05f), pyT(0.05f, 0.52f)),
            end = Offset(pxT(0.90f), pyT(0.90f, 0.52f)),
            strokeWidth = (1.6f * s).coerceAtLeast(1f)
        )
        when (car.type) {
            CarType.SUV -> {
                scratchCarTrimPath.reset()
                scratchCarTrimPath.moveTo(pxT(0.10f), pyT(0.10f, 0.87f))
                scratchCarTrimPath.lineTo(pxT(0.10f), pyT(0.10f, 0.93f))
                scratchCarTrimPath.lineTo(pxT(0.68f), pyT(0.68f, 0.93f))
                scratchCarTrimPath.lineTo(pxT(0.68f), pyT(0.68f, 0.88f))
                scratchCarTrimPath.close()
                drawPath(scratchCarTrimPath, sillColor)
            }
            CarType.TAXI -> {
                val checkerDark = lerpColor(Color(0xFF1A1A1A), fogColor, fogT).copy(alpha = fogAlpha)
                val checkerLight = lerpColor(Color(0xFFF5F5F5), fogColor, fogT).copy(alpha = fogAlpha)
                for (cIdx in 0..4) {
                    val t0 = 0.22f + cIdx * 0.11f
                    val t1 = t0 + 0.09f
                    scratchCarTrimPath.reset()
                    scratchCarTrimPath.moveTo(pxT(t0), pyT(t0, 0.44f))
                    scratchCarTrimPath.lineTo(pxT(t0), pyT(t0, 0.50f))
                    scratchCarTrimPath.lineTo(pxT(t1), pyT(t1, 0.50f))
                    scratchCarTrimPath.lineTo(pxT(t1), pyT(t1, 0.44f))
                    scratchCarTrimPath.close()
                    drawPath(scratchCarTrimPath, if (cIdx % 2 == 0) checkerDark else checkerLight)
                }
            }
            CarType.POLICE_CRUISER -> {
                val barCol = lerpColor(Color(0xFF2979FF), fogColor, fogT).copy(alpha = fogAlpha)
                scratchCarTrimPath.reset()
                scratchCarTrimPath.moveTo(pxT(0.43f), pyT(0.43f, 0.89f))
                scratchCarTrimPath.lineTo(pxT(0.43f), pyT(0.43f, 0.95f))
                scratchCarTrimPath.lineTo(pxT(0.55f), pyT(0.55f, 0.95f))
                scratchCarTrimPath.lineTo(pxT(0.55f), pyT(0.55f, 0.89f))
                scratchCarTrimPath.close()
                drawPath(scratchCarTrimPath, barCol)
            }
            CarType.TRUCK -> {
                val markerCol = Color(0xFFFFAB00).copy(alpha = 0.85f * fogAlpha)
                drawCircle(markerCol, (2.2f * s).coerceAtLeast(1.2f), Offset(pxT(0.16f), pyT(0.16f, 0.25f)))
                drawCircle(markerCol, (2.2f * s).coerceAtLeast(1.2f), Offset(pxT(0.46f), pyT(0.46f, 0.25f)))
            }
            CarType.SPORTS_CAR -> {
                scratchCarTrimPath.reset()
                scratchCarTrimPath.moveTo(pxT(0.26f), pyT(0.26f, 0.26f))
                scratchCarTrimPath.lineTo(pxT(0.28f), pyT(0.28f, 0.42f))
                scratchCarTrimPath.lineTo(pxT(0.42f), pyT(0.42f, 0.40f))
                scratchCarTrimPath.lineTo(pxT(0.40f), pyT(0.40f, 0.26f))
                scratchCarTrimPath.close()
                drawPath(scratchCarTrimPath, sillColor)
            }
            else -> Unit
        }
    }

    // 4. Side wheels with rotating wheelPhase spokes, high-speed spin blur rings (>75 km/h),
    // and realistic upright horizontal steering foreshortening/offset (no 2D Z-seesaw tilt)
    val tireColor = lerpColor(Color(0xFF141619), fogColor, fogT).copy(alpha = fogAlpha)
    val rimColor = lerpColor(Color(0xFF9AA3AD), fogColor, fogT).copy(alpha = 0.88f * fogAlpha)
    val wheelSteerInput = if (car.isCrashed) 0f else (car.steerYaw + lookaheadCurve * 0.16f).coerceIn(-1f, 1f)
    val rotDir = sideSign * (if (car.isOncoming) -1f else 1f)
    val spinRad = car.wheelPhase * 0.55f * rotDir
    val absCarSpeed = abs(car.speed)
    val spinBlurRatio = ((absCarSpeed - 75f) / 45f).coerceIn(0f, 1f)
    val spokeCount = when (car.type) {
        CarType.TRUCK, CarType.MINIBUS, CarType.TAXI -> 4
        else -> 5
    }
    val spokeStepRad = (2f * Math.PI.toFloat()) / spokeCount.toFloat()
    val hubBackColor = lerpColor(Color(0xFF20252C), fogColor, fogT).copy(alpha = fogAlpha)
    val spokeColor = lerpColor(Color(0xFFD8E0E8), fogColor, fogT)
        .copy(alpha = ((0.88f - spinBlurRatio * 0.45f) * fogAlpha).coerceIn(0f, 1f))
    val hubCapColor = lerpColor(Color(0xFFE5ECF2), fogColor, fogT).copy(alpha = 0.92f * fogAlpha)
    val blurRingColor = lerpColor(Color(0xFFC4CED8), fogColor, fogT)
        .copy(alpha = (0.48f * spinBlurRatio * fogAlpha).coerceIn(0f, 0.50f))
    val treadCrescentCol = lerpColor(Color(0xFF0A0C0E), fogColor, fogT).copy(alpha = 0.72f * fogAlpha)

    for (wIdx in 0..1) {
        val isFrontWheel = wIdx == 1
        val tWheel = if (isFrontWheel) 0.81f else 0.19f
        val uWheel = uFromT(tWheel)
        val scaleAtU = 1f - (1f - farScale) * uWheel
        val baseWheelW = (sideProjW * 0.22f).coerceIn(2.6f * s, targetH * 0.22f) * scaleAtU
        val wheelH = targetH * (if (car.type == CarType.TRUCK || car.type == CarType.SUV || car.type == CarType.PICKUP) 0.23f else 0.20f) * scaleAtU
        val steerAmt = if (isFrontWheel && !isFarDistant) wheelSteerInput else 0f
        val wheelW = baseWheelW * (1f + abs(steerAmt) * 0.26f)
        val steerShiftX = steerAmt * (baseWheelW * 0.24f)
        val wx = pxT(tWheel) + steerShiftX
        val groundY = farGroundY * uWheel
        val topY = groundY - wheelH
        val cy = groundY - wheelH * 0.5f

        drawOval(
            color = tireColor,
            topLeft = Offset(wx - wheelW * 0.5f, topY),
            size = Size(wheelW, wheelH)
        )
        if (!isFarDistant && abs(steerAmt) > 0.14f && wheelW > 4f * s) {
            val treadSide = if (steerAmt > 0f) 1f else -1f
            val treadW = wheelW * 0.24f
            drawOval(
                color = treadCrescentCol,
                topLeft = Offset(wx + treadSide * wheelW * 0.26f - treadW * 0.5f, topY + wheelH * 0.08f),
                size = Size(treadW, wheelH * 0.84f)
            )
        }
        if (!isFarDistant && wheelW > 4.2f * s) {
            val rimW = wheelW * 0.56f
            val rimH = wheelH * 0.54f
            drawOval(
                color = rimColor,
                topLeft = Offset(wx - rimW * 0.5f, cy - rimH * 0.5f),
                size = Size(rimW, rimH)
            )
            if (wheelW > 5.5f * s) {
                val innerW = rimW * 0.78f
                val innerH = rimH * 0.78f
                drawOval(
                    color = hubBackColor,
                    topLeft = Offset(wx - innerW * 0.5f, cy - innerH * 0.5f),
                    size = Size(innerW, innerH)
                )
                if (spinBlurRatio > 0.05f) {
                    val blurOuterW = rimW * 0.90f
                    val blurOuterH = rimH * 0.90f
                    val blurInnerW = rimW * 0.52f
                    val blurInnerH = rimH * 0.52f
                    drawOval(
                        color = blurRingColor,
                        topLeft = Offset(wx - blurOuterW * 0.5f, cy - blurOuterH * 0.5f),
                        size = Size(blurOuterW, blurOuterH)
                    )
                    drawOval(
                        color = hubBackColor,
                        topLeft = Offset(wx - blurInnerW * 0.5f, cy - blurInnerH * 0.5f),
                        size = Size(blurInnerW, blurInnerH)
                    )
                }
                val rx = innerW * 0.46f
                val ry = innerH * 0.46f
                val spokeW = (wheelW * 0.095f).coerceIn(0.8f, 2.2f * s)
                for (spIdx in 0 until spokeCount) {
                    val ang = spinRad + spIdx * spokeStepRad
                    drawLine(
                        color = spokeColor,
                        start = Offset(wx, cy),
                        end = Offset(wx + cos(ang) * rx, cy + sin(ang) * ry),
                        strokeWidth = spokeW,
                        cap = StrokeCap.Round
                    )
                }
                drawOval(
                    color = hubCapColor,
                    topLeft = Offset(wx - rimW * 0.14f, cy - rimH * 0.14f),
                    size = Size(rimW * 0.28f, rimH * 0.28f)
                )
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
