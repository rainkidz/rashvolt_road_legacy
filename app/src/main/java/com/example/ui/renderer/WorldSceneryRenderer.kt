package com.example.ui.renderer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import android.graphics.Matrix as AndroidMatrix
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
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
private val palmFrondAngles = floatArrayOf(-1.05f, -0.7f, -0.35f, 0.35f, 0.7f, 1.05f)
private val truckMarkerOffsets = floatArrayOf(-0.11f, 0f, 0.11f)
private val crashSparkDirX = floatArrayOf(-0.95f, -0.78f, -0.48f, -0.15f, 0.22f, 0.56f, 0.84f, 0.98f)
private val crashSparkDirY = floatArrayOf(-0.22f, -0.62f, -0.88f, -0.98f, -0.96f, -0.82f, -0.52f, -0.18f)
private val crashSparkSpeed = floatArrayOf(1.05f, 1.32f, 0.94f, 1.40f, 1.18f, 1.28f, 0.92f, 1.12f)
private val sharedAndroidPerspMatrix = AndroidMatrix()
private val sharedAndroidSrcPts = FloatArray(8)
private val sharedAndroidDstPts = FloatArray(8)
private val sharedAndroidMatrixValues = FloatArray(9)
private val sharedComposePerspMatrix = ComposeMatrix()

/**
 * Builds a zero-allocation 2D projective warp matrix anchored at local ground contact (0, 0)
 * so vehicle bodies converge along 3D perspective rays toward/from the horizon vanishing point
 * and bank into road curvature rather than appearing flat/orthographic.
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
    topTaper: Float = 0.93f
): ComposeMatrix? {
    if (spriteW < 4f || spriteH < 4f) return null
    val dy = (groundY - horizonY).coerceAtLeast(24f)
    val dx = vanishingX - screenX
    val raySlope = (dx / dy).coerceIn(-1.25f, 1.25f)

    val curveShift = (curveTangent * spriteH * 0.045f) + (yawHint * spriteH * 0.055f)
    val rawTopShiftX = raySlope * spriteH * depthFactor + curveShift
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
    srcSize: IntSize = IntSize(image.width, image.height)
) {
    if (!enableRelight || dstW < 8 || dstH < 8) {
        drawImage(
            image = image,
            srcOffset = srcOffset,
            srcSize = srcSize,
            dstOffset = IntOffset(-(dstW / 2), -dstH),
            dstSize = IntSize(dstW, dstH),
            alpha = alpha,
            colorFilter = colorFilter
        )
        return
    }

    val w = dstW.toFloat()
    val h = dstH.toFloat()
    val sunTint = if (isNight) Color(0xFFB8D8FF) else Color(0xFFFFF1C9)
    val shadeTint = if (isNight) Color(0xFF040814) else Color(0xFF0C1422)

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
            colorFilter = colorFilter
        )
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to sunTint.copy(alpha = highlightStrength),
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
            dstSize = IntSize(destWidth, destHeight)
        )
    }

    val sunCenterX = width * 0.80f
    val sunCenterY = horizonY * 0.23f
    if (!theme.isNight) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x42FFFDE7),
                    Color(0x1EFFE082),
                    Color(0x06FFF8E1),
                    Color.Transparent
                ),
                center = Offset(sunCenterX, sunCenterY),
                radius = width * 0.48f
            ),
            topLeft = Offset.Zero,
            size = Size(width, horizonY + 20f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xAAFFFFFF), Color(0x44FFF59D), Color.Transparent),
                center = Offset(sunCenterX, sunCenterY),
                radius = horizonY * 0.22f
            ),
            radius = horizonY * 0.22f,
            center = Offset(sunCenterX, sunCenterY)
        )
    } else {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x1ACFE4FF),
                    Color(0x0890CAF9),
                    Color.Transparent
                ),
                center = Offset(sunCenterX, sunCenterY),
                radius = width * 0.42f
            ),
            topLeft = Offset.Zero,
            size = Size(width, horizonY + 20f)
        )
    }

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(theme.fogColor).copy(alpha = 0.42f),
                Color(theme.groundColor).copy(alpha = 0.85f)
            ),
            startY = horizonY - 30f,
            endY = horizonY + 16f
        ),
        topLeft = Offset(0f, horizonY - 30f),
        size = Size(width, 46f)
    )
}

/**
 * Draws roadside scenery using generated HD transparent PNGs for Alpine Pine Trees & Granite Boulders
 * plus layered sunlit props with distance atmospheric fog blending.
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
    animTime: Float = 0f
) {
    if (fogFactor > 0.94f || baseScale < 0.028f) return
    val s = (baseScale * prop.scaleVar).coerceIn(0.024f, 4.2f)
    val distFade = if (fogFactor > 0.72f) ((1f - fogFactor) / 0.28f).coerceIn(0f, 1f) else 1f
    val fogAlpha = ((1f - fogFactor * 0.45f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    when (prop.type) {
        SceneryType.PINE_TREE_TALL -> drawHdPineTree(x, y, s, tall = true, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.PINE_TREE_SHORT -> drawHdPineTree(x, y, s * 0.88f, tall = false, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.ALPINE_BOULDER -> drawHdBoulder(x, y, s, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = false, sprites = sprites)
        SceneryType.GRASS_TUFT -> drawGrassTuft(x, y, s, withFlowers = false, seed = prop.shadeSeed, alpha = fogAlpha)
        SceneryType.WILDFLOWERS -> drawGrassTuft(x, y, s, withFlowers = true, seed = prop.shadeSeed, alpha = fogAlpha)
        SceneryType.WOODEN_POST -> drawWoodenRoadPost(x, y, s, alpha = fogAlpha)
        SceneryType.PALM_TREE -> drawDetailedPalm(x, y, s, seed = prop.shadeSeed, alpha = fogAlpha)
        SceneryType.COASTAL_CYPRESS -> drawHdPineTree(x, y, s * 1.08f, tall = false, fogFactor = fogFactor, distFade = distFade, theme = theme, sprites = sprites)
        SceneryType.CACTUS -> drawDetailedCactus(x, y, s, alpha = fogAlpha)
        SceneryType.DESERT_MESA_ROCK -> drawHdBoulder(x, y, s * 1.85f, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = true, sprites = sprites)
        SceneryType.ROCK_BOULDER -> drawHdBoulder(x, y, s * 1.12f, fogFactor = fogFactor, distFade = distFade, theme = theme, desertTint = theme == TrackTheme.DESERT_CANYON, sprites = sprites)
        SceneryType.NEON_GANTRY -> drawNeonGantry(x, y, baseScale, roadHalfW = roadHalfW, seed = prop.shadeSeed)
        SceneryType.BILLBOARD_RASH -> drawDetailedBillboard(x, y, s, isNitro = false, isNight = theme.isNight)
        SceneryType.BILLBOARD_NITRO -> drawDetailedBillboard(x, y, s, isNitro = true, isNight = theme.isNight)
        SceneryType.STREET_LAMP -> drawDetailedStreetLamp(x, y, s, isNight = theme.isNight)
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
            roadCurve = roadCurve
        )
        SceneryType.SPECTATOR_CROWD -> drawSpectatorCrowd(
            prop = prop,
            x = x,
            y = y,
            s = s,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            raceStarted = raceStarted,
            goBannerTimer = goBannerTimer,
            animTime = animTime
        )
        SceneryType.START_MARSHAL -> drawStartFlagMarshal(
            x = x,
            y = y,
            s = s,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            raceStarted = raceStarted,
            countdownStage = countdownStage,
            goBannerTimer = goBannerTimer,
            animTime = animTime
        )
        SceneryType.FINISH_MARSHAL -> drawFinishFlagMarshal(
            x = x,
            y = y,
            s = s,
            fogFactor = fogFactor,
            distFade = distFade,
            theme = theme,
            sprites = sprites,
            animTime = animTime
        )
    }
}

private fun DrawScope.drawHdPineTree(
    x: Float,
    y: Float,
    s: Float,
    tall: Boolean,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?
) {
    // Mature mountain pine ~7.7m tall (2.8x box truck height, ~5.3x rider) vs ~5.1m short conifer
    val totalH = (if (tall) 880f else 580f) * s
    val aspect = if (sprites != null) sprites.pineTree.width.toFloat() / sprites.pineTree.height.toFloat() else 0.58f
    val totalW = totalH * aspect

    // Soft cast shadow on grass falling leftward from upper-right sun
    if (s >= 0.08f) {
        drawOval(
            color = Color(0x660B140B).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.55f)),
            topLeft = Offset(x - totalW * 0.64f, y - 10f * s),
            size = Size(totalW * 1.02f, 22f * s)
        )
    }

    if (sprites != null) {
        val dstW = totalW.roundToInt().coerceAtLeast(1)
        val dstH = totalH.roundToInt().coerceAtLeast(1)
        val filter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.52f).coerceIn(0f, 0.55f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null
        drawImage(
            image = sprites.pineTree,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(sprites.pineTree.width, sprites.pineTree.height),
            dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 2f * s).roundToInt()),
            dstSize = IntSize(dstW, dstH),
            alpha = distFade,
            colorFilter = filter
        )
    } else {
        drawRect(Color(0xFF3E2723).copy(alpha = distFade), Offset(x - 6f * s, y - totalH * 0.25f), Size(12f * s, totalH * 0.25f))
        drawOval(Color(0xFF234722).copy(alpha = distFade), Offset(x - totalW * 0.4f, y - totalH), Size(totalW * 0.8f, totalH * 0.82f))
    }
}

private fun DrawScope.drawHdBoulder(
    x: Float,
    y: Float,
    s: Float,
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
        drawOval(
            color = Color(0x77101210).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.6f)),
            topLeft = Offset(x - w * 0.68f, y - 6f * s),
            size = Size(w * 1.12f, 14f * s)
        )
    }

    if (sprites != null) {
        val dstW = w.roundToInt().coerceAtLeast(1)
        val dstH = h.roundToInt().coerceAtLeast(1)
        val filter = if (desertTint || fogFactor > 0.05f) {
            val baseTint = if (desertTint) Color(0xFFD6895B) else Color.White
            val tintCol = lerpColor(baseTint, Color(theme.fogColor), (fogFactor * 0.48f).coerceIn(0f, 0.5f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null
        drawImage(
            image = sprites.alpineBoulder,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(sprites.alpineBoulder.width, sprites.alpineBoulder.height),
            dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + 3f * s).roundToInt()),
            dstSize = IntSize(dstW, dstH),
            alpha = distFade,
            colorFilter = filter
        )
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

private fun DrawScope.drawWoodenRoadPost(x: Float, y: Float, s: Float, alpha: Float) {
    // Highway delineator post ~0.95m tall
    val w = 15f * s
    val h = 108f * s
    drawOval(
        color = Color(0x55000000).copy(alpha = 0.45f * alpha),
        topLeft = Offset(x - 28f * s, y - 4f * s),
        size = Size(32f * s, 9f * s)
    )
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

private fun DrawScope.drawDetailedPalm(x: Float, y: Float, s: Float, seed: Int, alpha: Float) {
    // Towering coastal palm ~7.2m crown height (~2.6x box truck height)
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

private fun DrawScope.drawDetailedCactus(x: Float, y: Float, s: Float, alpha: Float) {
    // Giant saguaro desert cactus ~3.8m tall (~2.6x rider height, taller than SUVs/vans)
    val cW = 54f * s
    val cH = 430f * s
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

private fun DrawScope.drawNeonGantry(x: Float, y: Float, s: Float, roadHalfW: Float, seed: Int) {
    // Pillars anchored right outside the gravel shoulder (±1.44 * roadHalfW) matching engine colliders
    val halfSpan = (roadHalfW * 1.44f).coerceAtLeast(180f * s)
    val postW = 24f * s
    val postH = 440f * s
    val beamH = 48f * s

    drawRect(Color(0xFF263238), Offset(x - halfSpan - postW * 0.5f, y - postH), Size(postW, postH))
    drawRect(Color(0xFF263238), Offset(x + halfSpan - postW * 0.5f, y - postH), Size(postW, postH))
    drawRect(Color(0xFF1C262B), Offset(x - halfSpan - postW * 0.5f, y - postH), Size(halfSpan * 2f + postW, beamH))

    val accent = if (seed % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF007F)
    drawRect(accent.copy(alpha = 0.25f), Offset(x - halfSpan * 0.65f, y - postH - 18f * s), Size(halfSpan * 1.3f, beamH + 30f * s))
    drawRect(Color(0xFF0B1420), Offset(x - halfSpan * 0.55f, y - postH - 9f * s), Size(halfSpan * 1.1f, beamH + 14f * s))
    drawRect(accent, Offset(x - halfSpan * 0.55f, y - postH - 9f * s), Size(halfSpan * 1.1f, 6f * s))
    drawRect(accent, Offset(x - halfSpan * 0.55f, y - postH + beamH), Size(halfSpan * 1.1f, 6f * s))
}

private fun DrawScope.drawDetailedBillboard(x: Float, y: Float, s: Float, isNitro: Boolean, isNight: Boolean) {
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

private fun DrawScope.drawDetailedStreetLamp(x: Float, y: Float, s: Float, isNight: Boolean) {
    // Highway streetlight ~4.3m tall (~3.0x rider)
    val lW = 14f * s
    val lH = 490f * s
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
    roadCurve: Float = 0f
) {
    val isNight = theme.isNight
    val fogAlpha = ((1f - fogFactor * 0.42f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return
    val blink = (System.currentTimeMillis() / 160) % 2 == 0L
    val leftGlow = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
    val rightGlow = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
    val isFar = s < 0.28f

    if (sprites != null) {
        val bmp = sprites.carPolice
        // Match audited CarType.POLICE_CRUISER height (172f)
        val targetH = 172f * s
        val aspect = bmp.width.toFloat() / bmp.height.toFloat()
        val targetW = targetH * aspect
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)

        // Grounded asphalt/gravel contact shadow falling uniformly leftward (upper-right sun)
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

        val fogFilter = if (fogFactor > 0.05f) {
            val fogTint = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.55f))
            ColorFilter.tint(fogTint, BlendMode.Modulate)
        } else null
        val perspMatrix = if (horizonY > 0f && y > horizonY + 8f) {
            buildHorizonPerspectiveMatrix(
                screenX = x,
                groundY = y,
                vanishingX = vanishingX,
                horizonY = horizonY,
                spriteW = targetW,
                spriteH = targetH,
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
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = 1f,
                isNight = isNight,
                enableRelight = !isFar,
                highlightStrength = 0.14f,
                shadowStrength = 0.18f
            )

            // Taillight standby glow + synchronized flashing emergency roof lightbar bloom
            if (!isFar) {
                val tailAlpha = (if (isNight) 0.52f else 0.24f) * fogAlpha
                val tailY = -targetH * 0.36f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF2A2A).copy(alpha = tailAlpha), Color.Transparent),
                        center = Offset(-targetW * 0.35f, tailY),
                        radius = 16f * s
                    ),
                    radius = 16f * s,
                    center = Offset(-targetW * 0.35f, tailY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFF2A2A).copy(alpha = tailAlpha), Color.Transparent),
                        center = Offset(targetW * 0.35f, tailY),
                        radius = 16f * s
                    ),
                    radius = 16f * s,
                    center = Offset(targetW * 0.35f, tailY)
                )
            }

            val barY = -targetH * 0.94f
            val barAlpha = (if (isNight) 0.58f else 0.36f) * fogAlpha
            if (isFar) {
                drawCircle(leftGlow.copy(alpha = barAlpha * 0.7f), 14f * s, Offset(-targetW * 0.14f, barY))
                drawCircle(rightGlow.copy(alpha = barAlpha * 0.7f), 14f * s, Offset(targetW * 0.14f, barY))
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(leftGlow.copy(alpha = barAlpha), Color.Transparent),
                        center = Offset(-targetW * 0.14f, barY),
                        radius = 22f * s
                    ),
                    radius = 22f * s,
                    center = Offset(-targetW * 0.14f, barY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(rightGlow.copy(alpha = barAlpha), Color.Transparent),
                        center = Offset(targetW * 0.14f, barY),
                        radius = 22f * s
                    ),
                    radius = 22f * s,
                    center = Offset(targetW * 0.14f, barY)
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
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    raceStarted: Boolean,
    goBannerTimer: Float,
    animTime: Float
) {
    val fogAlpha = ((1f - fogFactor * 0.42f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    // Staggered cheering cadence across stands; kicks into high gear on GO! and near Finish
    val excitement = if (raceStarted) {
        if (goBannerTimer > 0f) 1.48f else 1.24f
    } else {
        0.94f
    }
    val poseCycle = ((animTime * 3.1f * excitement + prop.shadeSeed * 0.67f) % 4f + 4f) % 4f
    val poseStep = poseCycle.toInt().coerceIn(0, 3)

    val bmp = when {
        sprites == null -> null
        poseStep == 0 -> sprites.spectatorClap
        poseStep == 2 -> sprites.spectatorJump
        else -> sprites.spectatorCrowd
    }
    // Width-anchored sizing keeps the steel barricade rock-steady across clap/cheer/jump poses
    val targetW = 238f * s
    val aspect = if (bmp != null) bmp.width.toFloat() / bmp.height.toFloat() else 1.32f
    val targetH = targetW / aspect
    val isFar = s < 0.25f

    // Cast ground shadow falling leftward from the single upper-right sun
    if (s >= 0.06f) {
        drawOval(
            color = Color(0x660B100A).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.52f)),
            topLeft = Offset(x - targetW * 0.64f, y - 7f * s),
            size = Size(targetW * 1.06f, 16f * s)
        )
    }

    if (bmp != null) {
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val fogFilter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.46f).coerceIn(0f, 0.52f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null

        // Crowd sprite naturally angles slightly left; flip on left shoulder so fans always face the track
        val flipX = prop.offsetX < 0f
        val beatFrac = poseCycle - poseStep
        val jumpArc = if (poseStep == 2) {
            kotlin.math.sin(beatFrac * Math.PI.toFloat()).coerceAtLeast(0f)
        } else 0f
        val cheerPulse = kotlin.math.abs(sin(animTime * 7.2f * excitement + prop.shadeSeed * 0.85f))
        val stretchY = if (isFar) 1f else 1f + cheerPulse * 0.028f + jumpArc * 0.045f
        val swayDeg = if (isFar) 0f else sin(animTime * 4.4f * excitement + prop.shadeSeed * 1.1f) * 1.65f
        val clapLeanX = if (isFar || poseStep != 0) 0f else sin(beatFrac * Math.PI.toFloat()) * 1.8f * s

        withTransform({
            translate(left = x + (if (flipX) clapLeanX else -clapLeanX), top = y - jumpArc * 2.5f * s)
            if (flipX || stretchY != 1f) {
                scale(scaleX = if (flipX) -1f else 1f, scaleY = stretchY, pivot = Offset.Zero)
            }
            if (swayDeg != 0f) {
                rotate(degrees = swayDeg, pivot = Offset.Zero)
            }
        }) {
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = if (flipX) -1f else 1f,
                isNight = theme.isNight,
                enableRelight = !isFar,
                highlightStrength = 0.14f,
                shadowStrength = 0.18f
            )
        }
    } else {
        drawRect(Color(0xFF90A4AE).copy(alpha = fogAlpha), Offset(x - targetW * 0.46f, y - targetH * 0.55f), Size(targetW * 0.92f, targetH * 0.55f))
    }
}

private fun DrawScope.drawStartFlagMarshal(
    x: Float,
    y: Float,
    s: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    raceStarted: Boolean,
    countdownStage: Int,
    goBannerTimer: Float,
    animTime: Float
) {
    val fogAlpha = ((1f - fogFactor * 0.40f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    // 4-frame full flag swing progression: Ready (3-2) -> Coiled Prep (1) -> Mid-Swing (GO!) -> Full Low Wave & Rebound
    val frameType = when {
        !raceStarted && countdownStage >= 2 -> 0 // ready
        !raceStarted -> 1 // prep (countdown 1)
        goBannerTimer > 0.69f -> 2 // fast mid-swing across chest
        goBannerTimer > 0.43f -> 3 // full low downward whip
        goBannerTimer > 0.23f -> 2 // energetic celebratory rebound wave
        else -> 3 // follow-through low wave
    }

    val bmp = when {
        sprites == null -> null
        frameType == 0 -> sprites.startMarshalReady
        frameType == 1 -> sprites.startMarshalPrep
        frameType == 2 -> sprites.startMarshalMid
        else -> sprites.startMarshalGo
    }
    val targetH = when (frameType) {
        0 -> 236f * s
        1 -> 232f * s
        2 -> 214f * s
        else -> 192f * s
    }
    val defaultAspect = when (frameType) {
        0 -> 0.40f
        1 -> 0.55f
        2 -> 0.77f
        else -> 0.76f
    }
    val aspect = if (bmp != null) bmp.width.toFloat() / bmp.height.toFloat() else defaultAspect
    val targetW = targetH * aspect
    val isFar = s < 0.22f

    // Keep marshal's boots anchored cleanly on the left shoulder as pole & flag extend right during mid/go swing
    val bootAnchorBiasX = when (frameType) {
        0 -> 0f
        1 -> targetW * 0.05f
        2 -> targetW * 0.20f
        else -> targetW * 0.08f
    }

    // Cast ground shadow falling leftward from the single upper-right sun
    if (s >= 0.06f) {
        drawOval(
            color = Color(0x700B100A).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.56f)),
            topLeft = Offset(x - targetW * 0.62f, y - 7f * s),
            size = Size(targetW * 0.96f, 15f * s)
        )
    }

    if (bmp != null) {
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val fogFilter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.50f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null

        val waveDeg = when {
            !raceStarted && countdownStage >= 2 -> sin(animTime * 3.8f) * 2.0f
            !raceStarted -> -2.2f + sin(animTime * 11f) * 1.4f
            goBannerTimer > 0.69f -> {
                val u = ((0.85f - goBannerTimer) / 0.16f).coerceIn(0f, 1f)
                -5f + u * 11f
            }
            goBannerTimer > 0.43f -> {
                val u = ((0.69f - goBannerTimer) / 0.26f).coerceIn(0f, 1f)
                sin(u * Math.PI.toFloat()) * 8.5f
            }
            goBannerTimer > 0.23f -> {
                val u = ((0.43f - goBannerTimer) / 0.20f).coerceIn(0f, 1f)
                -sin(u * Math.PI.toFloat()) * 6.5f
            }
            goBannerTimer > 0f -> {
                val u = ((0.23f - goBannerTimer) / 0.23f).coerceIn(0f, 1f)
                sin(u * Math.PI.toFloat()) * 5.0f
            }
            else -> sin(animTime * 5.2f) * 2.2f
        }
        val lungeScaleY = when {
            !raceStarted && countdownStage <= 1 -> 0.99f + sin(animTime * 9f) * 0.012f
            raceStarted && goBannerTimer > 0f -> 1f + kotlin.math.abs(sin(goBannerTimer * 18f)) * 0.030f
            else -> 1f + sin(animTime * 4.5f) * 0.012f
        }

        withTransform({
            translate(left = x + bootAnchorBiasX, top = y)
            if (lungeScaleY != 1f) {
                scale(scaleX = 1f, scaleY = lungeScaleY, pivot = Offset.Zero)
            }
            if (waveDeg != 0f) {
                rotate(degrees = waveDeg, pivot = Offset.Zero)
            }
        }) {
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = 1f,
                isNight = theme.isNight,
                enableRelight = !isFar,
                highlightStrength = 0.16f,
                shadowStrength = 0.18f
            )
        }
    } else {
        drawRect(Color(0xFFFF6D00).copy(alpha = fogAlpha), Offset(x - 12f * s, y - targetH * 0.7f), Size(24f * s, targetH * 0.7f))
    }
}

private fun DrawScope.drawFinishFlagMarshal(
    x: Float,
    y: Float,
    s: Float,
    fogFactor: Float,
    distFade: Float,
    theme: TrackTheme,
    sprites: WorldSpriteBundle?,
    animTime: Float
) {
    val fogAlpha = ((1f - fogFactor * 0.40f) * distFade).coerceIn(0f, 1f)
    if (fogAlpha <= 0.02f) return

    // Continuous lively checkered-flag wave alternating mid-swing and low-sweep poses
    val wavePhase = (animTime * 3.8f) % 2f
    val useMidPose = wavePhase < 1.0f
    val bmp = when {
        sprites == null -> null
        useMidPose -> sprites.startMarshalMid
        else -> sprites.startMarshalGo
    }
    val targetH = if (useMidPose) 218f * s else 196f * s
    val defaultAspect = if (useMidPose) 0.77f else 0.76f
    val aspect = if (bmp != null) bmp.width.toFloat() / bmp.height.toFloat() else defaultAspect
    val targetW = targetH * aspect
    val isFar = s < 0.22f
    val bootAnchorBiasX = if (useMidPose) targetW * 0.19f else targetW * 0.08f

    if (s >= 0.06f) {
        drawOval(
            color = Color(0x700B100A).copy(alpha = ((1f - fogFactor * 0.6f) * distFade).coerceIn(0f, 0.56f)),
            topLeft = Offset(x - targetW * 0.62f, y - 7f * s),
            size = Size(targetW * 0.96f, 15f * s)
        )
    }

    if (bmp != null) {
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val fogFilter = if (fogFactor > 0.05f) {
            val tintCol = lerpColor(Color.White, Color(theme.fogColor), (fogFactor * 0.44f).coerceIn(0f, 0.50f))
            ColorFilter.tint(tintCol, BlendMode.Modulate)
        } else null

        val waveDeg = sin(animTime * 8.4f) * 8.2f
        val lungeScaleY = 1f + abs(sin(animTime * 8.4f)) * 0.032f

        withTransform({
            translate(left = x + bootAnchorBiasX, top = y)
            scale(scaleX = 1f, scaleY = lungeScaleY, pivot = Offset.Zero)
            rotate(degrees = waveDeg, pivot = Offset.Zero)
        }) {
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = fogAlpha,
                colorFilter = fogFilter,
                sunLocalSign = 1f,
                isNight = theme.isNight,
                enableRelight = !isFar,
                highlightStrength = 0.16f,
                shadowStrength = 0.18f
            )
        }
    } else {
        drawRect(Color(0xFFFF6D00).copy(alpha = fogAlpha), Offset(x - 12f * s, y - targetH * 0.7f), Size(24f * s, targetH * 0.7f))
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
    roadCurve: Float = 0f
) {
    if (distanceAlpha <= 0.02f || scale < 0.016f) return
    val s = scale.coerceIn(0.014f, 3.2f)
    val isFarDistant = s < 0.30f

    if (sprites != null) {
        // Audited automotive proportions relative to unchanged 166f motorcycle+rider (~1.45m) and current road width
        val (bmp, baseHeight) = if (car.isOncoming) {
            when (car.type) {
                CarType.SEDAN -> sprites.carSedanFront to 172f
                CarType.SPORTS_CAR -> sprites.carSportsFront to 148f
                CarType.SUV -> sprites.carSuvFront to 208f
                CarType.PICKUP -> sprites.carPickupFront to 202f
                CarType.MINIBUS -> sprites.carMinibusFront to 262f
                CarType.TAXI -> sprites.carTaxiFront to 184f
                CarType.TRUCK -> sprites.carTruckFront to 306f
                CarType.POLICE_CRUISER -> sprites.carPoliceFront to 170f
            }
        } else {
            when (car.type) {
                CarType.SEDAN -> sprites.carSedan to 176f
                CarType.SPORTS_CAR -> sprites.carSports to 144f
                CarType.SUV -> sprites.carSuv to 212f
                CarType.PICKUP -> sprites.carPickup to 206f
                CarType.MINIBUS -> sprites.carMinibus to 268f
                CarType.TAXI -> sprites.carTaxi to 182f
                CarType.TRUCK -> sprites.carTruck to 314f
                CarType.POLICE_CRUISER -> sprites.carPolice to 172f
            }
        }
        val targetH = baseHeight * s
        if (targetH < 2.5f) return
        val aspect = bmp.width.toFloat() / bmp.height.toFloat()
        val targetW = targetH * aspect

        // Combined 3D turning yaw from lane changes/overtakes + road curvature (aligned so oncoming cars turn with the bend)
        val signedRoadCurve = if (car.isOncoming) -roadCurve else roadCurve
        val curveYaw = if (car.isCrashed) 0f else signedRoadCurve * 0.16f
        val laneYawContrib = if (car.isOncoming) -car.steerYaw else car.steerYaw
        val turnVis = (laneYawContrib + curveYaw).coerceIn(-1.12f, 1.12f)
        val absTurn = abs(turnVis)
        val sideSign = if (turnVis >= 0f) 1f else -1f
        val yawRad = absTurn * 0.44f
        val faceScaleX = cos(yawRad).coerceIn(0.84f, 1f)
        val faceW = targetW * faceScaleX
        val dstW = faceW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)

        val sideLengthRatio = when (car.type) {
            CarType.TRUCK -> 0.72f
            CarType.MINIBUS -> 0.62f
            CarType.PICKUP -> 0.58f
            CarType.SUV -> 0.52f
            CarType.SEDAN, CarType.TAXI, CarType.POLICE_CRUISER -> 0.50f
            CarType.SPORTS_CAR -> 0.48f
        }
        val sideProjW = targetW * sideLengthRatio * sin(yawRad)
        val faceCenterOffsetX = if (absTurn > 0.04f) -sideSign * sideProjW * 0.34f else 0f

        val suspensionBobY = if (isFarDistant || car.isCrashed) 0f else kotlin.math.sin(animTime * 11f + car.id * 1.7f) * 0.65f * s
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
        val turnRollDeg = if (car.isCrashed) {
            0f
        } else {
            (-car.steerYaw * 2.4f - roadCurve * 0.35f).coerceIn(-3.2f, 3.2f)
        }
        val totalBodyTiltDeg = crashTiltDeg + turnRollDeg
        val diveY = car.brakeDive * 5.2f * s
        val renderX = x + crashShakeX
        val renderY = y + suspensionBobY + diveY + crashShakeY
        val fogAlpha = ((1f - fogFactor * 0.30f) * distanceAlpha).coerceIn(0f, 1f)
        if (fogAlpha <= 0.02f) return

        // Uniform leftward cast shadow from the single upper-right sun, stretched when body turns
        val shadowShiftX = -targetW * 0.11f + sideSign * sideProjW * 0.14f
        val shadowSpanW = targetW + sideProjW * 0.68f

        // 1. Grounded chassis & dual tire contact shadows (solid oval when distant)
        if (isFarDistant) {
            drawOval(
                color = Color(0x88000000).copy(alpha = 0.56f * fogAlpha),
                topLeft = Offset(x + shadowShiftX - shadowSpanW * 0.48f, y - 7f * s),
                size = Size(shadowSpanW * 1.02f, 14f * s)
            )
        } else {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xC8000000), Color(0x62000000), Color.Transparent),
                    center = Offset(x + shadowShiftX, y + 1.5f * s),
                    radius = shadowSpanW * 0.60f
                ),
                topLeft = Offset(x + shadowShiftX - shadowSpanW * 0.56f, y - 10f * s),
                size = Size(shadowSpanW * 1.14f, 22f * s),
                alpha = fogAlpha
            )
            drawOval(
                color = Color(0x96000000).copy(alpha = 0.60f * fogAlpha),
                topLeft = Offset(x + faceCenterOffsetX - faceW * 0.44f, y - 5f * s),
                size = Size(faceW * 0.24f, 10f * s)
            )
            drawOval(
                color = Color(0x96000000).copy(alpha = 0.60f * fogAlpha),
                topLeft = Offset(x + faceCenterOffsetX + faceW * 0.20f, y - 5f * s),
                size = Size(faceW * 0.24f, 10f * s)
            )
        }

        // 2. Wet puddle tire mist behind wheels when splashing through puddles
        if (!isFarDistant && inPuddleSpray > 0.05f) {
            val mistAlpha = (inPuddleSpray * 0.48f * fogAlpha).coerceIn(0f, 0.50f)
            for (sideIdx in 0..1) {
                val side = if (sideIdx == 0) -1f else 1f
                val wx = x + faceCenterOffsetX + side * faceW * 0.34f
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

        // 3. Vehicle paint tint + atmospheric horizon haze + 3D Horizon Vanishing-Point Transform
        val basePaintTint = when (car.type) {
            CarType.SEDAN, CarType.SPORTS_CAR, CarType.SUV, CarType.PICKUP, CarType.MINIBUS ->
                lerpColor(Color.White, Color(car.color), 0.70f)
            CarType.TRUCK, CarType.POLICE_CRUISER, CarType.TAXI -> Color.White
        }
        val finalTint = lerpColor(basePaintTint, fogColor, (fogFactor * 0.52f).coerceIn(0f, 0.62f))
        val colorFilter = if (basePaintTint == Color.White && fogFactor <= 0.04f) {
            null
        } else {
            ColorFilter.tint(finalTint, BlendMode.Modulate)
        }

        val perspMatrix = if (horizonY > 0f && renderY > horizonY + 8f) {
            buildHorizonPerspectiveMatrix(
                screenX = renderX + faceCenterOffsetX,
                groundY = renderY,
                vanishingX = vanishingX,
                horizonY = horizonY,
                spriteW = faceW,
                spriteH = targetH,
                depthFactor = if (car.isOncoming) 0.16f else 0.15f,
                curveTangent = signedRoadCurve,
                yawHint = 0f,
                topTaper = if (car.type == CarType.TRUCK || car.type == CarType.MINIBUS) 0.95f else 0.92f
            )
        } else null

        withTransform({
            translate(left = renderX, top = renderY)
            if (perspMatrix != null) {
                transform(perspMatrix)
            }
            if (totalBodyTiltDeg != 0f) {
                rotate(degrees = totalBodyTiltDeg, pivot = Offset.Zero)
            }
        }) {
            // 3.5 Extruded 3D side body panel, windows, trim & steered wheel when turning or cornering
            if (sideProjW > 2.2f * s) {
                drawTrafficSideFlank3D(
                    car = car,
                    s = s,
                    faceCenterX = faceCenterOffsetX,
                    faceW = faceW,
                    targetH = targetH,
                    sideSign = sideSign,
                    sideProjW = sideProjW,
                    absTurn = absTurn,
                    roadCurve = roadCurve,
                    fogFactor = fogFactor,
                    fogColor = fogColor,
                    fogAlpha = fogAlpha,
                    isNight = isNight,
                    isFarDistant = isFarDistant
                )
            }

            if (faceCenterOffsetX != 0f) {
                withTransform({
                    translate(left = faceCenterOffsetX, top = 0f)
                }) {
                    drawDirectionalLitSprite(
                        image = bmp,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = fogAlpha,
                        colorFilter = colorFilter,
                        sunLocalSign = 1f,
                        isNight = isNight,
                        enableRelight = !isFarDistant,
                        highlightStrength = 0.14f,
                        shadowStrength = 0.18f
                    )
                }
            } else {
                drawDirectionalLitSprite(
                    image = bmp,
                    dstW = dstW,
                    dstH = dstH,
                    alpha = fogAlpha,
                    colorFilter = colorFilter,
                    sunLocalSign = 1f,
                    isNight = isNight,
                    enableRelight = !isFarDistant,
                    highlightStrength = 0.14f,
                    shadowStrength = 0.18f
                )
            }

            // 4. Headlights for oncoming vehicles vs red taillights & brake lamps for forward traffic
            if (car.isOncoming) {
                val (headXRatio, headYRatio, headRadius) = when (car.type) {
                    CarType.SEDAN -> Triple(0.33f, 0.35f, 34f * s)
                    CarType.SPORTS_CAR -> Triple(0.35f, 0.39f, 34f * s)
                    CarType.SUV -> Triple(0.29f, 0.45f, 34f * s)
                    CarType.PICKUP -> Triple(0.37f, 0.43f, 36f * s)
                    CarType.MINIBUS -> Triple(0.32f, 0.36f, 32f * s)
                    CarType.TAXI -> Triple(0.31f, 0.32f, 34f * s)
                    CarType.TRUCK -> Triple(0.39f, 0.30f, 32f * s)
                    CarType.POLICE_CRUISER -> Triple(0.35f, 0.35f, 34f * s)
                }
                val headY = -targetH * headYRatio
                val leftLampX = faceCenterOffsetX - faceW * headXRatio
                val rightLampX = faceCenterOffsetX + faceW * headXRatio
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
                val (tailXRatio, tailYRatio, tailRadius) = when (car.type) {
                    CarType.SEDAN -> Triple(0.35f, 0.34f, 20f * s)
                    CarType.SPORTS_CAR -> Triple(0.33f, 0.43f, 22f * s)
                    CarType.SUV -> Triple(0.35f, 0.56f, 21f * s)
                    CarType.PICKUP -> Triple(0.41f, 0.44f, 20f * s)
                    CarType.MINIBUS -> Triple(0.37f, 0.38f, 20f * s)
                    CarType.TAXI -> Triple(0.36f, 0.35f, 21f * s)
                    CarType.TRUCK -> Triple(0.31f, 0.17f, 20f * s)
                    CarType.POLICE_CRUISER -> Triple(0.35f, 0.36f, 20f * s)
                }
                val tailY = -targetH * tailYRatio
                val leftTailX = faceCenterOffsetX - faceW * tailXRatio
                val rightTailX = faceCenterOffsetX + faceW * tailXRatio
                if (isFarDistant) {
                    if (isNight || isBraking || fogAlpha > 0.35f) {
                        val dotCol = Color(0xFFFF1744).copy(alpha = tailAlpha * 0.85f)
                        drawCircle(dotCol, (tailRadius * 0.48f).coerceAtLeast(1f), Offset(leftTailX, tailY))
                        drawCircle(dotCol, (tailRadius * 0.48f).coerceAtLeast(1f), Offset(rightTailX, tailY))
                    }
                } else {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF1744).copy(alpha = tailAlpha), Color.Transparent),
                            center = Offset(leftTailX, tailY),
                            radius = tailRadius
                        ),
                        radius = tailRadius,
                        center = Offset(leftTailX, tailY)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFF1744).copy(alpha = tailAlpha), Color.Transparent),
                            center = Offset(rightTailX, tailY),
                            radius = tailRadius
                        ),
                        radius = tailRadius,
                        center = Offset(rightTailX, tailY)
                    )
                    if (isBraking) {
                        val coreW = 11f * s
                        val coreH = 5.5f * s
                        val coreCol = Color(0xFFFF8A80).copy(alpha = (0.85f * fogAlpha).coerceIn(0f, 1f))
                        drawOval(coreCol, Offset(leftTailX - coreW * 0.5f, tailY - coreH * 0.5f), Size(coreW, coreH))
                        drawOval(coreCol, Offset(rightTailX - coreW * 0.5f, tailY - coreH * 0.5f), Size(coreW, coreH))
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
                        CarType.SEDAN -> 0.32f
                        CarType.SPORTS_CAR -> 0.37f
                        CarType.SUV -> 0.54f
                        CarType.PICKUP -> 0.42f
                        CarType.MINIBUS -> 0.36f
                        CarType.TAXI -> 0.33f
                        CarType.TRUCK -> 0.33f
                        CarType.POLICE_CRUISER -> 0.33f
                    }
                    val hazY = -targetH * hazYRatio
                    val hazXOff = faceW * 0.45f
                    val hazR = 26f * s
                    val hazAlpha = 0.86f * fogAlpha
                    if (isFarDistant) {
                        if (showLeft) {
                            drawCircle(Color(0xFFFFAB00).copy(alpha = hazAlpha), (hazR * 0.4f).coerceAtLeast(2f), Offset(faceCenterOffsetX - hazXOff, hazY))
                        }
                        if (showRight) {
                            drawCircle(Color(0xFFFFAB00).copy(alpha = hazAlpha), (hazR * 0.4f).coerceAtLeast(2f), Offset(faceCenterOffsetX + hazXOff, hazY))
                        }
                    } else {
                        if (showLeft) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFAB00).copy(alpha = hazAlpha), Color(0xFFFF6D00).copy(alpha = hazAlpha * 0.4f), Color.Transparent),
                                    center = Offset(faceCenterOffsetX - hazXOff, hazY),
                                    radius = hazR
                                ),
                                radius = hazR,
                                center = Offset(faceCenterOffsetX - hazXOff, hazY)
                            )
                            drawOval(
                                color = Color(0xFFFFE57F).copy(alpha = hazAlpha),
                                topLeft = Offset(faceCenterOffsetX - hazXOff - 5f * s, hazY - 4f * s),
                                size = Size(10f * s, 8f * s)
                            )
                        }
                        if (showRight) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFAB00).copy(alpha = hazAlpha), Color(0xFFFF6D00).copy(alpha = hazAlpha * 0.4f), Color.Transparent),
                                    center = Offset(faceCenterOffsetX + hazXOff, hazY),
                                    radius = hazR
                                ),
                                radius = hazR,
                                center = Offset(faceCenterOffsetX + hazXOff, hazY)
                            )
                            drawOval(
                                color = Color(0xFFFFE57F).copy(alpha = hazAlpha),
                                topLeft = Offset(faceCenterOffsetX + hazXOff - 5f * s, hazY - 4f * s),
                                size = Size(10f * s, 8f * s)
                            )
                        }
                    }
                }
            }

            // 4.6 Metallic collision sparks & impact flash at the contact corner/bumper
            if (car.isCrashed && car.crashImpactTimer > 0.12f && !isFarDistant) {
                val sparkOriginX = faceCenterOffsetX + car.crashSparkSide * faceW * 0.28f
                val sparkOriginY = -targetH * 0.24f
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

            if (!isFarDistant && car.type == CarType.TRUCK && (isNight || fogFactor < 0.6f)) {
                val topY = -targetH * 0.89f
                val markerAlpha = (if (isNight) 0.55f else 0.28f) * fogAlpha
                for (mIdx in truckMarkerOffsets.indices) {
                    val mx = faceCenterOffsetX + faceW * truckMarkerOffsets[mIdx]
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
                val roofY = -targetH * 0.91f
                val roofAlpha = (if (isNight) 0.65f else 0.32f) * fogAlpha
                val glowR = 20f * s
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFEE58).copy(alpha = roofAlpha), Color.Transparent),
                        center = Offset(faceCenterOffsetX, roofY),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(faceCenterOffsetX, roofY)
                )
            } else if (car.type == CarType.POLICE_CRUISER) {
                val blink = (System.currentTimeMillis() / 160) % 2 == 0L
                val leftCol = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
                val rightCol = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
                val barY = -targetH * 0.94f
                val barAlpha = (if (isNight) 0.62f else 0.38f) * fogAlpha
                val leftBarX = faceCenterOffsetX - faceW * 0.14f
                val rightBarX = faceCenterOffsetX + faceW * 0.14f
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

private fun DrawScope.drawTrafficSideFlank3D(
    car: TrafficVehicle,
    s: Float,
    faceCenterX: Float,
    faceW: Float,
    targetH: Float,
    sideSign: Float,
    sideProjW: Float,
    absTurn: Float,
    roadCurve: Float,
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

    // 4. Side wheels (front tire steers dynamically into lane changes & road curves)
    val tireColor = lerpColor(Color(0xFF141619), fogColor, fogT).copy(alpha = fogAlpha)
    val rimColor = lerpColor(Color(0xFF9AA3AD), fogColor, fogT).copy(alpha = 0.88f * fogAlpha)
    val wheelSteerInput = car.steerYaw + (if (car.isCrashed) 0f else roadCurve * 0.16f)
    val tireSteerDeg = ((if (car.isOncoming) -wheelSteerInput else wheelSteerInput) * 15f).coerceIn(-18f, 18f)
    for (wIdx in 0..1) {
        val isFrontWheel = wIdx == 1
        val tWheel = if (isFrontWheel) 0.81f else 0.19f
        val uWheel = uFromT(tWheel)
        val scaleAtU = 1f - (1f - farScale) * uWheel
        val wheelW = (sideProjW * 0.22f).coerceIn(2.6f * s, targetH * 0.22f) * scaleAtU
        val wheelH = targetH * (if (car.type == CarType.TRUCK || car.type == CarType.SUV || car.type == CarType.PICKUP) 0.23f else 0.20f) * scaleAtU
        val wx = pxT(tWheel)
        val groundY = farGroundY * uWheel
        val topY = groundY - wheelH
        val steerPivotAngle = if (isFrontWheel && !isFarDistant && abs(tireSteerDeg) > 0.8f) tireSteerDeg else 0f

        if (steerPivotAngle != 0f) {
            withTransform({
                rotate(degrees = steerPivotAngle, pivot = Offset(wx, groundY - wheelH * 0.5f))
            }) {
                drawOval(
                    color = tireColor,
                    topLeft = Offset(wx - wheelW * 0.5f, topY),
                    size = Size(wheelW, wheelH)
                )
                if (wheelW > 5f * s) {
                    drawOval(
                        color = rimColor,
                        topLeft = Offset(wx - wheelW * 0.27f, groundY - wheelH * 0.76f),
                        size = Size(wheelW * 0.54f, wheelH * 0.52f)
                    )
                }
            }
        } else {
            drawOval(
                color = tireColor,
                topLeft = Offset(wx - wheelW * 0.5f, topY),
                size = Size(wheelW, wheelH)
            )
            if (!isFarDistant && wheelW > 5f * s) {
                drawOval(
                    color = rimColor,
                    topLeft = Offset(wx - wheelW * 0.27f, groundY - wheelH * 0.76f),
                    size = Size(wheelW * 0.54f, wheelH * 0.52f)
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
