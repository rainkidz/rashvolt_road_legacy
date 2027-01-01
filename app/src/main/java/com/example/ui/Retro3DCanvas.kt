package com.example.ui

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Matrix as ComposeMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.engine.TrackGenerator
import com.example.game.RoadRashGameEngine
import com.example.model.Biker
import com.example.model.CombatAction
import com.example.model.CrossingObstacleType
import com.example.model.RoadSegment
import com.example.model.SceneryType
import com.example.model.TrackTheme
import com.example.model.TrafficVehicle
import com.example.ui.renderer.PlayfieldPostProcessShader
import com.example.ui.renderer.WorldParticlePool
import com.example.ui.renderer.WorldSpriteBundle
import com.example.ui.renderer.drawDetailedBikerSprite
import com.example.ui.renderer.drawDetailedSceneryProp
import com.example.ui.renderer.drawDetailedTrafficCar
import com.example.ui.renderer.drawPhotorealisticBackdrop
import com.example.ui.renderer.drawVolumetricLightingPass
import com.example.ui.renderer.rememberWorldSpriteBundle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private class MutableScreenPoint(
    var x: Float = 0f,
    var y: Float = 0f,
    var w: Float = 0f,
    var scale: Float = 0f,
    var curveOffset: Float = 0f,
    var elev: Float = 0f,
    var valid: Boolean = false
)

private class MutableRoadActor(
    var z: Float = 0f,
    var car: TrafficVehicle? = null,
    var biker: Biker? = null,
    var crossing: com.example.model.CrossingObstacle? = null
)

private val ACTOR_DEPTH_COMPARATOR = Comparator<MutableRoadActor> { a, b ->
    b.z.compareTo(a.z)
}

/** Shared backdrop provided once by ActiveRaceScreen so canvas + dashboard mirrors don't decode it twice. */
val LocalTrackBackdrop = androidx.compose.runtime.staticCompositionLocalOf<ImageBitmap?> { null }

@Composable
fun rememberTrackBackdrop(theme: TrackTheme): ImageBitmap {
    val shared = LocalTrackBackdrop.current
    if (shared != null) return shared
    val resId = when (theme) {
        TrackTheme.ALPINE_VALLEY -> R.drawable.img_bg_alpine_valley
        TrackTheme.PACIFIC_COAST -> R.drawable.img_bg_pacific_coast
        TrackTheme.DESERT_CANYON -> R.drawable.img_bg_desert_canyon
        TrackTheme.NEON_TOKYO -> R.drawable.img_bg_neon_tokyo
    }
    return ImageBitmap.imageResource(id = resId)
}

@Composable
fun Retro3DCanvas(
    crossingObstacles: List<com.example.model.CrossingObstacle> = emptyList(),
    gameEngine: RoadRashGameEngine,
    frameTickState: State<Float>,
    crtFilterEnabled: Boolean,
    dashboardBottomPx: Float,
    isLandscape: Boolean,
    sprites: com.example.ui.renderer.WorldSpriteBundle? = rememberWorldSpriteBundle(),
    modifier: Modifier = Modifier
) {
    val backdrop = rememberTrackBackdrop(gameEngine.theme)
    val asphaltShader = remember(sprites?.asphaltTexture) {
        sprites?.asphaltTexture?.let { tex ->
            ImageShader(
                image = tex,
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        }
    }
    val asphaltTextureBrush = remember(asphaltShader) { asphaltShader?.let { ShaderBrush(it) } }
    val asphaltMatrix = remember { Matrix() }
    val grassShader = remember(sprites?.grassTexture) {
        sprites?.grassTexture?.let { tex ->
            ImageShader(image = tex, tileModeX = TileMode.Repeated, tileModeY = TileMode.Repeated)
        }
    }
    val grassTextureBrush = remember(grassShader) { grassShader?.let { ShaderBrush(it) } }
    val sandShader = remember(sprites?.sandTexture) {
        sprites?.sandTexture?.let { tex ->
            ImageShader(image = tex, tileModeX = TileMode.Repeated, tileModeY = TileMode.Repeated)
        }
    }
    val sandTextureBrush = remember(sandShader) { sandShader?.let { ShaderBrush(it) } }
    val groundMatrix = remember { Matrix() }

    // Zero-allocation persistent tire skidmarks ring buffer (world Z, road X, alpha strength)
    val maxSkidMarks = 48
    val skidZ = remember(gameEngine) { FloatArray(maxSkidMarks) { -1f } }
    val skidX = remember(gameEngine) { FloatArray(maxSkidMarks) }
    val skidStrength = remember(gameEngine) { FloatArray(maxSkidMarks) }
    val skidState = remember(gameEngine) { floatArrayOf(0f, -999f) } // [0]=headIdx, [1]=lastRecordedZ

    val drawDistance = 64
    val actorMaxSegs = 50
    val projectedPoints = remember { Array(drawDistance + 1) { MutableScreenPoint() } }
    val segClipY = remember { FloatArray(drawDistance + 1) }
    val scratchPath = remember { Path() }
    val puddleHaloPath = remember { Path() }
    val puddleWaterPath = remember { Path() }
    val puddleSliceCount = 8
    val puddleCenterX = remember { FloatArray(puddleSliceCount + 1) }
    val puddleHalfW = remember { FloatArray(puddleSliceCount + 1) }
    val puddleSliceY = remember { FloatArray(puddleSliceCount + 1) }
    val puddleRoadW = remember { FloatArray(puddleSliceCount + 1) }
    val puddlePerspMatrix = remember { Matrix() }
    val puddleSrcPts = remember { FloatArray(8) }
    val puddleDstPts = remember { FloatArray(8) }
    val puddleMatVals = remember { FloatArray(9) }
    val puddleComposeMatrix = remember { ComposeMatrix() }
    val renderedClusterKeys = remember { HashSet<Long>(16) }
    val actorPool = remember { Array(120) { MutableRoadActor() } }
    val activeActors = remember { ArrayList<MutableRoadActor>(120) }
    val crtScanlinePath = remember { Path() }
    val crtCachedDims = remember { floatArrayOf(-1f, -1f) }
    val particlePool = remember(gameEngine) { WorldParticlePool(128) }
    val postProcessShader = remember { PlayfieldPostProcessShader() }
    val dynamicFovState = remember(gameEngine) { floatArrayOf(192f, 0.5f) } // [0]=cameraDepth, [1]=vpXNorm

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // Read frameTickState strictly in draw/layer phase so Compose never recomposes at 60 FPS
                @Suppress("UNUSED_VARIABLE")
                val tick = frameTickState.value
                val p = gameEngine.playerBiker
                val spdNorm = ((p.speed - 115f) / 145f).coerceIn(0f, 1f)
                val nitroBoost = if (p.isNitroActive && p.speed > 70f) 0.48f else 0f
                val blurStrength = (spdNorm * 0.52f + nitroBoost).coerceIn(0f, 1f)
                val chromaStrength = ((if (p.isNitroActive && p.speed > 70f) 0.55f else 0f) + gameEngine.cameraShake * 0.75f).coerceIn(0f, 1f)
                val dofStrength = (0.34f + spdNorm * 0.34f + nitroBoost * 0.24f).coerceIn(0.32f, 0.90f)
                val vpYNorm = ((size.height - dashboardBottomPx).coerceAtLeast(size.height * 0.5f) * (if (isLandscape) 0.44f else 0.41f)) / size.height.coerceAtLeast(1f)
                renderEffect = postProcessShader.buildRenderEffect(
                    widthPx = size.width,
                    heightPx = size.height,
                    vpXNorm = dynamicFovState[1],
                    vpYNorm = vpYNorm,
                    blurStrength = blurStrength,
                    chromaStrength = chromaStrength,
                    dofStrength = dofStrength,
                    themeOrdinal = gameEngine.theme.ordinal
                )
            }
    ) {
        // Read animation tick strictly inside draw phase so Compose skips 60 FPS recomposition
        val animTime = frameTickState.value

        val width = size.width
        val height = size.height
        val viewHeight = (height - dashboardBottomPx).coerceAtLeast(height * 0.50f)
        val halfW = width * 0.5f
        val horizonY = viewHeight * (if (isLandscape) 0.44f else 0.41f)
        val roadSpanY = (viewHeight - horizonY).coerceAtLeast(100f)

        val loadedSprites = sprites
        val loadedAsphaltBrush = asphaltTextureBrush
        val loadedAsphaltShader = asphaltShader
        if (loadedSprites == null || loadedAsphaltBrush == null || loadedAsphaltShader == null) {
            drawRect(color = Color(0xFF0A0D12), topLeft = Offset.Zero, size = Size(width, height))
            return@Canvas
        }

        val player = gameEngine.playerBiker
        val segLength = TrackGenerator.SEGMENT_LENGTH
        val segments = gameEngine.segments
        val finishSegIdx = gameEngine.finishSegIdx
        val theme = gameEngine.theme
        val fogColor = Color(theme.fogColor)

        // Scroll seamless granular asphalt & biome off-road ground textures in sync with bike speed
        val texScrollY = (player.z * 0.55f) % loadedSprites.asphaltTexture.height.toFloat()
        asphaltMatrix.reset()
        asphaltMatrix.setScale(0.42f, 0.34f)
        asphaltMatrix.postTranslate(-player.x * 90f, texScrollY)
        loadedAsphaltShader.setLocalMatrix(asphaltMatrix)

        val activeGroundShader = when (theme) {
            TrackTheme.ALPINE_VALLEY, TrackTheme.PACIFIC_COAST -> grassShader
            TrackTheme.DESERT_CANYON -> sandShader
            TrackTheme.NEON_TOKYO -> null
        }
        val activeGroundBrush = when (theme) {
            TrackTheme.ALPINE_VALLEY, TrackTheme.PACIFIC_COAST -> grassTextureBrush
            TrackTheme.DESERT_CANYON -> sandTextureBrush
            TrackTheme.NEON_TOKYO -> loadedAsphaltBrush
        }
        if (activeGroundShader != null) {
            val groundTexH = (if (theme == TrackTheme.DESERT_CANYON) loadedSprites.sandTexture?.height else loadedSprites.grassTexture?.height)
                ?.toFloat()?.coerceAtLeast(64f) ?: 512f
            val groundScrollY = (player.z * 0.48f) % groundTexH
            groundMatrix.reset()
            groundMatrix.setScale(0.56f, 0.40f)
            groundMatrix.postTranslate(-player.x * 78f, groundScrollY)
            activeGroundShader.setLocalMatrix(groundMatrix)
        }

        // Record persistent rubber skidmarks on hard braking, extreme cornering, or combat shove
        val isHardSkid = player.combatAction != CombatAction.WIPEOUT &&
            player.airborneHeight < 0.05f &&
            abs(player.x) < 0.96f &&
            ((player.isBraking && player.speed > 55f) ||
                (abs(player.lean) > 0.86f && player.speed > 135f) ||
                (player.combatAction == CombatAction.HIT_STAGGER && player.speed > 45f))
        if (isHardSkid && (player.z - skidState[1] >= 12f || player.z < skidState[1])) {
            val idx = skidState[0].toInt() % maxSkidMarks
            skidZ[idx] = player.z
            skidX[idx] = player.x
            skidStrength[idx] = if (player.isBraking) 0.56f else 0.42f
            skidState[0] = ((idx + 1) % maxSkidMarks).toFloat()
            skidState[1] = player.z
        }

        // True Spring-Damped Dynamic Perspective FOV: cameraDepth widens smoothly with speed & Nitro
        // (192f idle -> 162f top speed -> 146f Nitro) stretching peripheral road velocity while player stays anchored.
        val speedFovT = ((player.speed - 45f) / 215f).coerceIn(0f, 1f)
        val targetCamDepth = (192f - speedFovT * 30f - (if (player.isNitroActive && player.speed > 60f) 16f else 0f)).coerceIn(144f, 194f)
        dynamicFovState[0] += (targetCamDepth - dynamicFovState[0]) * 0.14f
        val cameraOffsetZ = 220f
        val cameraZ = player.z - cameraOffsetZ
        val cameraDepth = dynamicFovState[0]
        val cameraHeight = 900f
        val baseProjScale = cameraDepth / cameraOffsetZ

        // Single metric anchor: player bike sprite base height (166f) = 1.45m rider height
        val playerAnchorY = viewHeight - (14f * density)
        val visibleRoadHeight = (playerAnchorY - horizonY).coerceAtLeast(80f * density)
        val roadProportion = if (isLandscape) 0.48f else 0.25f
        val targetPlayerHeightPx = if (isLandscape) {
            (visibleRoadHeight * roadProportion).coerceIn(60f * density, 104f * density)
        } else {
            (visibleRoadHeight * roadProportion).coerceIn(54f * density, 96f * density)
        }
        val playerSpriteScale = targetPlayerHeightPx / 166f
        // Calibrated biker display scale (0.86x of world metric anchor) so crouched ~1.4m rider
        // sits naturally beside sports cars (~1.0x), sedans (~1.1x), SUVs (~1.4x), and towering box trucks (~2.05x).
        val bikerSpriteScale = playerSpriteScale * 0.86f

        // Calibrate 2-lane highway half-width proportionally so motorcycles have comfortable overtaking corridors beside cars & trucks
        val desiredHalfRoadPx = targetPlayerHeightPx * 3.55f
        val roadWidthFactor = (desiredHalfRoadPx / (baseProjScale * halfW))
            .coerceIn(if (isLandscape) 0.72f else 1.24f, if (isLandscape) 1.32f else 1.56f)
        val neutralAnchorScale = ((playerAnchorY - horizonY) / (cameraHeight * (roadSpanY / 735f)))
            .coerceIn(0.45f, baseProjScale * 1.15f)
        val anchorProjScale = (neutralAnchorScale * 0.90f).coerceIn(0.44f, baseProjScale * 0.94f)
        val carAnchorProjScale = neutralAnchorScale.coerceIn(0.48f, baseProjScale * 1.05f)

        val baseSegmentIndex = ((player.z / segLength).toInt()).coerceIn(0, segments.size - 1)
        val nextSegmentIndex = (baseSegmentIndex + 1).coerceAtMost(segments.size - 1)
        val baseFrac = ((player.z - baseSegmentIndex * segLength) / segLength).coerceIn(0f, 1f)
        val baseSegment = segments[baseSegmentIndex]
        val nextSegment = segments[nextSegmentIndex]
        val baseElev = lerpFloat(baseSegment.elevation, nextSegment.elevation, baseFrac)

        // Step zero-allocation 3D world-space particle physics & emitters
        var playerInPuddle = false
        if (theme.hasPuddles) {
            val segPuddles = baseSegment.puddles
            for (pi in segPuddles.indices) {
                val pud = segPuddles[pi]
                if (abs(player.x - pud.offsetX) < pud.widthRatio * 0.85f) {
                    playerInPuddle = true
                    break
                }
            }
        }
        particlePool.stepAndEmit(
            animTime = animTime,
            player = player,
            opponents = gameEngine.opponentBikers,
            theme = theme,
            inPuddle = playerInPuddle
        )

        val shakeMag = gameEngine.cameraShake * 10.5f
        val shakeX = if (shakeMag > 0.2f) {
            sin(animTime * 68f) * shakeMag * 0.72f + gameEngine.cameraShakeDir * shakeMag * 0.52f
        } else 0f
        val shakeY = if (shakeMag > 0.2f) sin(animTime * 53f + 1.4f) * shakeMag * 0.58f else 0f
        val shakeRollDeg = if (gameEngine.cameraShake > 0.22f) {
            sin(animTime * 47f) * (gameEngine.cameraShake * 1.45f)
        } else 0f
        // Smooth OutRun-style subtle horizon corner banking synced to speed, lean, and road curvature
        val speedBankWeight = ((player.speed - 25f) / 140f).coerceIn(0f, 1f)
        val cornerBankDeg = if (player.combatAction != CombatAction.WIPEOUT) {
            ((-player.lean * 1.35f) - (baseSegment.curve * 0.36f)).coerceIn(-2.2f, 2.2f) * speedBankWeight
        } else 0f
        val totalRollDeg = shakeRollDeg + cornerBankDeg
        val zoomPunchScale = 1f + gameEngine.cameraZoomPunch * 0.095f

        withTransform({
            translate(left = shakeX, top = shakeY)
            if (zoomPunchScale > 1.001f) {
                scale(scaleX = zoomPunchScale, scaleY = zoomPunchScale, pivot = Offset(halfW, viewHeight * 0.62f))
            }
            if (abs(totalRollDeg) > 0.04f) {
                rotate(degrees = totalRollDeg, pivot = Offset(halfW, viewHeight * 0.55f))
            }
        }) {
            // 1. Photorealistic Parallax Mountain/Skyline Backdrop
            drawPhotorealisticBackdrop(
                backdrop = backdrop,
                theme = theme,
                horizonY = horizonY,
                parallaxOffset = gameEngine.skyParallaxOffset,
                width = width
            )

            // Base ground fill below horizon
            drawRect(
                color = Color(theme.groundColor),
                topLeft = Offset(0f, horizonY),
                size = Size(width, height - horizonY)
            )

            // 2. Project Perspective Road Segments with continuous sub-segment curve & elevation interpolation
            var accumulatedCurve = 0f
            var curveRoadOffset = 0f
            val baseCurveStep = baseSegment.curve * 0.015f
            val playerCurveComp = baseFrac * baseCurveStep * (1f - baseFrac)

            for (n in 0..drawDistance) {
                val segIdx = (baseSegmentIndex - 1 + n).coerceIn(0, segments.size - 1)
                val seg = segments[segIdx]

                if (n == 1) {
                    accumulatedCurve = baseCurveStep * (1f - baseFrac)
                } else if (n >= 2) {
                    curveRoadOffset += accumulatedCurve
                    accumulatedCurve += seg.curve * 0.015f
                }

                val segZ = (baseSegmentIndex - 1 + n) * segLength
                val dz = (segZ - cameraZ).coerceAtLeast(45f)
                val scale = (cameraDepth / dz).coerceIn(0.008f, 6.0f)

                val curveOff = curveRoadOffset - playerCurveComp
                val projW = scale * halfW * roadWidthFactor
                val projX = halfW + (curveOff - player.x - gameEngine.cameraFocusOffsetX) * projW
                val relElev = (seg.elevation - baseElev)
                val projY = horizonY + scale * (cameraHeight - relElev) * (roadSpanY / 735f)

                val pt = projectedPoints[n]
                pt.x = projX
                pt.y = projY
                pt.w = projW
                pt.scale = scale
                pt.curveOffset = curveOff
                pt.elev = seg.elevation
                pt.valid = true
                segClipY[n] = viewHeight
            }

            // 3. Render Road Bands FRONT-TO-BACK with textured asphalt & wet puddles
            var maxY = viewHeight + 60f
            val baseGround = Color(theme.groundColor)
            val altGround = Color(theme.groundColorAlt)
            val baseDirt = Color(theme.shoulderDirtColor)
            val altDirt = Color(theme.rumbleColor1)
            val baseRoad = Color(theme.roadDark)
            val altRoad = Color(theme.roadLight)
            val baseEdge = Color(theme.edgeLineColor)
            val baseCenter = Color(theme.centerLineColor)

            for (n in 0 until drawDistance) {
                val p1 = projectedPoints[n]
                val p2 = projectedPoints[n + 1]
                segClipY[n] = maxY
                if (!p1.valid || !p2.valid) continue

                if (p2.y >= maxY || p2.y >= p1.y) continue
                val bottomY = p1.y.coerceAtMost(maxY)
                val topY = p2.y.coerceAtLeast(horizonY - 8f)
                if (bottomY <= topY) continue

                val segIdx = (baseSegmentIndex - 1 + n).coerceIn(0, segments.size - 1)
                val fogRatio = (n.toFloat() / drawDistance.toFloat()).coerceIn(0f, 1f)
                val bandWave = ((cos(segIdx * 0.48f) + 1f) * 0.5f)

                val clipT = if (p1.y > p2.y) ((p1.y - bottomY) / (p1.y - p2.y)).coerceIn(0f, 1f) else 0f
                val x1 = lerpFloat(p1.x, p2.x, clipT)
                val w1 = lerpFloat(p1.w, p2.w, clipT)
                val x2 = p2.x
                val w2 = p2.w

                val groundCol = lerpColor(
                    lerpColor(baseGround, altGround, bandWave * 0.50f),
                    fogColor,
                    fogRatio * 0.52f
                )
                val dirtCol = lerpColor(
                    lerpColor(baseDirt, altDirt, bandWave * 0.40f),
                    fogColor,
                    fogRatio * 0.42f
                )
                val asphaltCol = lerpColor(
                    lerpColor(baseRoad, altRoad, bandWave * 0.30f),
                    fogColor,
                    fogRatio * 0.42f
                )

                // Rolling meadow / desert / urban terrain band + seamless ground texture shader
                val bandH = (bottomY - topY) + 1.8f
                drawRect(
                    color = groundCol,
                    topLeft = Offset(0f, topY - 0.5f),
                    size = Size(width, bandH)
                )
                if (n < 44 && activeGroundBrush != null) {
                    val gTexStrength = if (theme == TrackTheme.NEON_TOKYO) 0.22f else 0.42f
                    val gTexAlpha = (gTexStrength * (1f - fogRatio * 1.28f)).coerceIn(0f, gTexStrength)
                    if (gTexAlpha > 0.02f) {
                        drawRect(
                            brush = activeGroundBrush,
                            topLeft = Offset(0f, topY - 0.5f),
                            size = Size(width, bandH),
                            alpha = gTexAlpha
                        )
                    }
                }

                // Natural dirt/gravel embankment shoulder
                val dirtW1 = w1 * 1.38f
                val dirtW2 = w2 * 1.38f

                // Procedural 3D Biome Architecture flanking the highway (zero per-frame heap allocations)
                when (theme) {
                    TrackTheme.PACIFIC_COAST -> {
                        // Left flank: Sparkling Turquoise Pacific Ocean + sunlit wave shimmer + white coastal surf foam
                        val shoreX1 = (x1 - dirtW1 * 1.06f).coerceAtLeast(0f)
                        val shoreX2 = (x2 - dirtW2 * 1.06f).coerceAtLeast(0f)
                        if (shoreX1 > 2f || shoreX2 > 2f) {
                            val oceanBase = lerpColor(Color(0xFF0E6C8D), Color(0xFF1899B5), bandWave * 0.55f)
                            val oceanCol = lerpColor(oceanBase, fogColor, fogRatio * 0.52f)
                            drawTrapezoid(
                                scratchPath,
                                0f, bottomY + 1.2f,
                                0f, topY - 0.5f,
                                shoreX2, topY - 0.5f,
                                shoreX1, bottomY + 1.2f,
                                oceanCol
                            )
                            // Animated white coastal surf foam ribbon hugging the shoreline
                            val foamW1 = (w1 * 0.14f).coerceAtLeast(2f)
                            val foamW2 = (w2 * 0.14f).coerceAtLeast(1f)
                            val surfPulse = 0.55f + 0.45f * sin(segIdx * 0.65f + animTime * 2.6f)
                            val foamCol = lerpColor(Color(0xFFE0F7FA), fogColor, fogRatio * 0.55f)
                                .copy(alpha = (0.68f * surfPulse * (1f - fogRatio * 0.7f)).coerceIn(0f, 0.72f))
                            drawTrapezoid(
                                scratchPath,
                                shoreX1 - foamW1, bottomY + 1.0f,
                                shoreX2 - foamW2, topY - 0.4f,
                                shoreX2, topY - 0.4f,
                                shoreX1, bottomY + 1.0f,
                                foamCol
                            )
                            // Sunlit wave glint streak offshore
                            if (n in 2..36 && (segIdx % 2 == 0)) {
                                val glintAlpha = (0.28f * (1f - fogRatio * 1.3f)).coerceIn(0f, 0.30f)
                                if (glintAlpha > 0.03f) {
                                    drawRect(
                                        color = Color(0xFFFFFDE7).copy(alpha = glintAlpha),
                                        topLeft = Offset((shoreX1 * 0.38f).coerceAtLeast(4f), topY),
                                        size = Size((shoreX1 * 0.24f).coerceAtLeast(6f), (bottomY - topY).coerceAtLeast(1.2f)),
                                        blendMode = BlendMode.Screen
                                    )
                                }
                            }
                        }
                        // Right flank: Sunlit coastal sandstone embankment rising past shoulder
                        val bluffX1 = x1 + dirtW1 * 1.12f
                        val bluffX2 = x2 + dirtW2 * 1.12f
                        if (bluffX1 < width || bluffX2 < width) {
                            val bluffCol = lerpColor(
                                lerpColor(Color(0xFF8C7352), Color(0xFFA88B64), bandWave * 0.45f),
                                fogColor,
                                fogRatio * 0.52f
                            )
                            drawTrapezoid(
                                scratchPath,
                                bluffX1, bottomY + 1.1f,
                                bluffX2, topY - 0.4f,
                                width, topY - 0.4f,
                                width, bottomY + 1.1f,
                                bluffCol
                            )
                        }
                    }
                    TrackTheme.DESERT_CANYON -> {
                        // Stepped Mojave red-rock sandstone canyon walls rising along outer flanks
                        val canyonOut1 = dirtW1 * 1.24f
                        val canyonOut2 = dirtW2 * 1.24f
                        val wallH1 = (w1 * 0.46f * (0.65f + 0.35f * sin(segIdx * 0.14f))).coerceAtLeast(6f)
                        val wallH2 = (w2 * 0.46f * (0.65f + 0.35f * sin((segIdx + 1) * 0.14f))).coerceAtLeast(4f)
                        val leftWallCol = lerpColor(
                            lerpColor(Color(0xFF8D4026), Color(0xFFA9502E), bandWave * 0.45f),
                            fogColor,
                            fogRatio * 0.56f
                        )
                        val rightWallCol = lerpColor(
                            lerpColor(Color(0xFFB55D37), Color(0xFFD07447), bandWave * 0.45f),
                            fogColor,
                            fogRatio * 0.56f
                        )
                        val lxBase1 = x1 - canyonOut1
                        val lxBase2 = x2 - canyonOut2
                        if (lxBase1 > 0f || lxBase2 > 0f) {
                            drawTrapezoid(
                                scratchPath,
                                0f, bottomY + 1.1f,
                                0f, (topY - wallH2).coerceAtLeast(horizonY - 2f),
                                lxBase2, topY - 0.4f,
                                lxBase1, bottomY + 1.1f,
                                leftWallCol
                            )
                        }
                        val rxBase1 = x1 + canyonOut1
                        val rxBase2 = x2 + canyonOut2
                        if (rxBase1 < width || rxBase2 < width) {
                            drawTrapezoid(
                                scratchPath,
                                rxBase1, bottomY + 1.1f,
                                rxBase2, topY - 0.4f,
                                width, (topY - wallH2).coerceAtLeast(horizonY - 2f),
                                width, bottomY + 1.1f,
                                rightWallCol
                            )
                        }
                    }
                    TrackTheme.NEON_TOKYO -> {
                        // Elevated Tokyo Expressway concrete parapet walls + glowing neon safety rail
                        val wallIn1 = dirtW1 * 0.96f
                        val wallIn2 = dirtW2 * 0.96f
                        val wallOut1 = dirtW1 * 1.14f
                        val wallOut2 = dirtW2 * 1.14f
                        val wallCol = lerpColor(
                            lerpColor(Color(0xFF222C38), Color(0xFF2E3C4B), bandWave * 0.4f),
                            fogColor,
                            fogRatio * 0.55f
                        )
                        val railAccent = (if ((segIdx / 4) % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF1E8A))
                            .copy(alpha = (0.72f * (1f - fogRatio * 0.85f)).coerceIn(0f, 0.78f))
                        // Left parapet + top neon strip
                        drawTrapezoid(
                            scratchPath,
                            x1 - wallOut1, bottomY + 1.0f,
                            x2 - wallOut2, topY - 0.4f,
                            x2 - wallIn2, topY - 0.4f,
                            x1 - wallIn1, bottomY + 1.0f,
                            wallCol
                        )
                        // Right parapet + top neon strip
                        drawTrapezoid(
                            scratchPath,
                            x1 + wallIn1, bottomY + 1.0f,
                            x2 + wallIn2, topY - 0.4f,
                            x2 + wallOut2, topY - 0.4f,
                            x1 + wallOut1, bottomY + 1.0f,
                            wallCol
                        )
                        if (n < 38 && railAccent.alpha > 0.05f) {
                            val rw1 = w1 * 0.032f
                            val rw2 = w2 * 0.032f
                            drawTrapezoid(
                                scratchPath,
                                x1 - wallIn1 - rw1, bottomY + 0.8f,
                                x2 - wallIn2 - rw2, topY - 0.3f,
                                x2 - wallIn2, topY - 0.3f,
                                x1 - wallIn1, bottomY + 0.8f,
                                railAccent
                            )
                            drawTrapezoid(
                                scratchPath,
                                x1 + wallIn1, bottomY + 0.8f,
                                x2 + wallIn2, topY - 0.3f,
                                x2 + wallIn2 + rw2, topY - 0.3f,
                                x1 + wallIn1 + rw1, bottomY + 0.8f,
                                railAccent
                            )
                        }
                    }
                    TrackTheme.ALPINE_VALLEY -> {
                        // Subtle shaded alpine verge trough beside sunlit meadow slopes
                        val vergeOut1 = dirtW1 * 1.24f
                        val vergeOut2 = dirtW2 * 1.24f
                        val vergeCol = lerpColor(Color(0xFF284220), fogColor, fogRatio * 0.54f)
                            .copy(alpha = (0.32f * (1f - fogRatio * 0.7f)).coerceIn(0f, 0.34f))
                        drawTrapezoid(
                            scratchPath,
                            x1 - vergeOut1, bottomY + 1.0f,
                            x2 - vergeOut2, topY - 0.4f,
                            x2 - dirtW2, topY - 0.4f,
                            x1 - dirtW1, bottomY + 1.0f,
                            vergeCol
                        )
                        drawTrapezoid(
                            scratchPath,
                            x1 + dirtW1, bottomY + 1.0f,
                            x2 + dirtW2, topY - 0.4f,
                            x2 + vergeOut2, topY - 0.4f,
                            x1 + vergeOut1, bottomY + 1.0f,
                            vergeCol
                        )
                    }
                }

                scratchPath.rewind()
                scratchPath.moveTo(x1 - dirtW1, bottomY + 1.1f)
                scratchPath.lineTo(x2 - dirtW2, topY - 0.4f)
                scratchPath.lineTo(x2 + dirtW2, topY - 0.4f)
                scratchPath.lineTo(x1 + dirtW1, bottomY + 1.1f)
                scratchPath.close()
                drawPath(scratchPath, dirtCol)
                if (n < 40 && sandTextureBrush != null && theme != TrackTheme.NEON_TOKYO) {
                    val dirtTexA = (0.28f * (1f - fogRatio * 1.25f)).coerceIn(0f, 0.30f)
                    if (dirtTexA > 0.02f) {
                        drawPath(scratchPath, brush = sandTextureBrush, alpha = dirtTexA)
                    }
                }

                // Main Asphalt Highway Base + Seamless Granular Asphalt Texture Overlay
                scratchPath.rewind()
                scratchPath.moveTo(x1 - w1, bottomY + 1.1f)
                scratchPath.lineTo(x2 - w2, topY - 0.4f)
                scratchPath.lineTo(x2 + w2, topY - 0.4f)
                scratchPath.lineTo(x1 + w1, bottomY + 1.1f)
                scratchPath.close()
                drawPath(scratchPath, asphaltCol)
                if (n < 46) {
                    val texAlpha = (0.36f * (1f - fogRatio * 1.25f)).coerceIn(0f, 0.38f)
                    if (texAlpha > 0.02f) {
                        drawPath(scratchPath, brush = loadedAsphaltBrush, alpha = texAlpha)
                    }
                }

                // Procedural GGX Micro-Roughness Road Specular Sheen (Fresnel view-angle + sun/wet lobe, zero alloc)
                if (n in 2..38) {
                    val distT = (n.toFloat() / 38f).coerceIn(0f, 1f)
                    // Grazing-angle Fresnel boost toward horizon, attenuated by distance fog
                    val fresnel = (0.28f + 0.72f * distT * distT) * (1f - fogRatio * 1.15f)
                    val curveShift = (baseSegment.curve * 0.14f).coerceIn(-0.28f, 0.28f)
                    if (theme == TrackTheme.NEON_TOKYO) {
                        // Low-roughness wet asphalt tight central GGX specular glaze
                        val wetSpecA = (0.19f * fresnel * (0.75f + 0.25f * sin(segIdx * 0.55f + animTime * 3.1f))).coerceIn(0f, 0.22f)
                        if (wetSpecA > 0.02f) {
                            val gw1 = w1 * 0.24f
                            val gw2 = w2 * 0.24f
                            val gcx1 = x1 + w1 * curveShift
                            val gcx2 = x2 + w2 * curveShift
                            drawTrapezoid(
                                scratchPath,
                                gcx1 - gw1, bottomY + 0.8f,
                                gcx2 - gw2, topY - 0.3f,
                                gcx2 + gw2, topY - 0.3f,
                                gcx1 + gw1, bottomY + 0.8f,
                                Color(0xFFA8E8FF).copy(alpha = wetSpecA)
                            )
                        }
                    } else {
                        // Matte-asphalt broader GGX sun-sheen biased toward upper-right sun (+0.24 lane offset)
                        val sunBias = 0.24f + curveShift * 0.6f
                        val daySpecCol = when (theme) {
                            TrackTheme.DESERT_CANYON -> Color(0xFFFFD9A0)
                            TrackTheme.PACIFIC_COAST -> Color(0xFFFFF8E1)
                            else -> Color(0xFFEAF4FF)
                        }
                        val daySpecA = ((if (theme == TrackTheme.PACIFIC_COAST) 0.13f else 0.10f) * fresnel).coerceIn(0f, 0.14f)
                        if (daySpecA > 0.015f) {
                            val gw1 = w1 * 0.34f
                            val gw2 = w2 * 0.34f
                            val gcx1 = x1 + w1 * sunBias
                            val gcx2 = x2 + w2 * sunBias
                            drawTrapezoid(
                                scratchPath,
                                gcx1 - gw1, bottomY + 0.8f,
                                gcx2 - gw2, topY - 0.3f,
                                gcx2 + gw2, topY - 0.3f,
                                gcx1 + gw1, bottomY + 0.8f,
                                daySpecCol.copy(alpha = daySpecA)
                            )
                        }
                    }
                }

                // Neon Tokyo wet-asphalt shimmering specular reflection ribbons along lane flanks
                if (theme == TrackTheme.NEON_TOKYO && n in 1..34) {
                    val shimmer = (0.5f + 0.5f * sin(segIdx * 0.72f + animTime * 2.4f))
                    val specAlpha = ((0.14f + shimmer * 0.10f) * (1f - fogRatio * 1.35f)).coerceIn(0f, 0.22f)
                    if (specAlpha > 0.02f) {
                        val neonLeftCol = (if ((segIdx / 3) % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF1E8A)).copy(alpha = specAlpha)
                        val neonRightCol = (if ((segIdx / 3) % 2 == 0) Color(0xFFFF1E8A) else Color(0xFFFFD54F)).copy(alpha = specAlpha)
                        val sw1 = w1 * 0.14f
                        val sw2 = w2 * 0.14f
                        val slx1 = x1 - w1 * 0.68f
                        val slx2 = x2 - w2 * 0.68f
                        drawTrapezoid(
                            scratchPath,
                            slx1 - sw1, bottomY + 0.8f,
                            slx2 - sw2, topY - 0.3f,
                            slx2 + sw2, topY - 0.3f,
                            slx1 + sw1, bottomY + 0.8f,
                            neonLeftCol
                        )
                        val srx1 = x1 + w1 * 0.68f
                        val srx2 = x2 + w2 * 0.68f
                        drawTrapezoid(
                            scratchPath,
                            srx1 - sw1, bottomY + 0.8f,
                            srx2 - sw2, topY - 0.3f,
                            srx2 + sw2, topY - 0.3f,
                            srx1 + sw1, bottomY + 0.8f,
                            neonRightCol
                        )
                    }
                }

                // Subtle dual wheel-track wear lanes
                if (n < 42) {
                    val trackAlpha = (0.14f * (1f - fogRatio * 1.1f)).coerceIn(0f, 0.16f)
                    val trackCol = Color.Black.copy(alpha = trackAlpha)
                    val tw1 = w1 * 0.17f
                    val tw2 = w2 * 0.17f
                    val lx1 = x1 - w1 * 0.46f
                    val lx2 = x2 - w2 * 0.46f
                    drawTrapezoid(
                        scratchPath,
                        lx1 - tw1, bottomY + 0.8f,
                        lx2 - tw2, topY - 0.3f,
                        lx2 + tw2, topY - 0.3f,
                        lx1 + tw1, bottomY + 0.8f,
                        trackCol
                    )
                    val rx1 = x1 + w1 * 0.46f
                    val rx2 = x2 + w2 * 0.46f
                    drawTrapezoid(
                        scratchPath,
                        rx1 - tw1, bottomY + 0.8f,
                        rx2 - tw2, topY - 0.3f,
                        rx2 + tw2, topY - 0.3f,
                        rx1 + tw1, bottomY + 0.8f,
                        trackCol
                    )
                }

                // Crisp White Solid Shoulder Edge Lines
                val edgeInner1 = w1 * 0.91f
                val edgeOuter1 = w1 * 0.95f
                val edgeInner2 = w2 * 0.91f
                val edgeOuter2 = w2 * 0.95f
                val edgeCol = lerpColor(baseEdge, fogColor, fogRatio * 0.54f)
                drawTrapezoid(
                    scratchPath,
                    x1 - edgeOuter1, bottomY + 0.8f,
                    x2 - edgeOuter2, topY - 0.3f,
                    x2 - edgeInner2, topY - 0.3f,
                    x1 - edgeInner1, bottomY + 0.8f,
                    edgeCol
                )
                drawTrapezoid(
                    scratchPath,
                    x1 + edgeInner1, bottomY + 0.8f,
                    x2 + edgeInner2, topY - 0.3f,
                    x2 + edgeOuter2, topY - 0.3f,
                    x1 + edgeOuter1, bottomY + 0.8f,
                    edgeCol
                )

                // Real highway yellow dashed centerline: 4m stripe + 6m gap per 10m segment
                val dashEndU = 0.40f
                if (clipT < dashEndU && (1f - clipT) > 0.001f) {
                    val visT = ((dashEndU - clipT) / (1f - clipT)).coerceIn(0f, 1f)
                    val dashTopY = lerpFloat(bottomY, topY, visT)
                    val dashTopX = lerpFloat(x1, x2, visT)
                    val dashTopRoadW = lerpFloat(w1, w2, visT)
                    val laneW1 = w1 * 0.021f
                    val laneW2 = dashTopRoadW * 0.021f
                    val centerCol = lerpColor(baseCenter, fogColor, fogRatio * 0.48f)
                    drawTrapezoid(
                        scratchPath,
                        x1 - laneW1, bottomY + 0.8f,
                        dashTopX - laneW2, dashTopY - 0.3f,
                        dashTopX + laneW2, dashTopY - 0.3f,
                        x1 + laneW1, bottomY + 0.8f,
                        centerCol
                    )
                }

                if (baseSegmentIndex <= TrackGenerator.START_LINE_SEG_IDX + 3 && n >= 1 && segIdx == TrackGenerator.START_LINE_SEG_IDX) {
                    drawCheckeredRoadLine(
                        scratchPath = scratchPath,
                        x1 = x1, bottomY = bottomY, w1 = w1,
                        x2 = x2, topY = topY, w2 = w2,
                        clipT = clipT,
                        uStart = 0.10f, uEnd = 0.32f,
                        fogRatio = fogRatio, fogColor = fogColor
                    )
                }

                if (segIdx == finishSegIdx) {
                    drawCheckeredRoadLine(
                        scratchPath = scratchPath,
                        x1 = x1, bottomY = bottomY, w1 = w1,
                        x2 = x2, topY = topY, w2 = w2,
                        clipT = clipT,
                        uStart = 0.02f, uEnd = 0.26f,
                        fogRatio = fogRatio, fogColor = fogColor
                    )
                }

                maxY = topY
            }
            segClipY[drawDistance] = maxY

            // 3.25 Project persistent rubber tire skidmarks onto asphalt (zero per-frame heap allocations)
            val baseWorldZ = (baseSegmentIndex - 1) * segLength
            for (k in 0 until maxSkidMarks) {
                val z1 = skidZ[k]
                if (z1 <= 0f) continue
                val relSegF = (z1 - baseWorldZ) / segLength
                if (relSegF < 0.05f || relSegF >= (drawDistance - 2).toFloat()) continue
                val segI = relSegF.toInt()
                val frac = relSegF - segI
                val ptA = projectedPoints[segI]
                val ptB = projectedPoints[segI + 1]
                if (!ptA.valid || !ptB.valid) continue
                val sy = lerpFloat(ptA.y, ptB.y, frac)
                if (sy > segClipY[segI] || sy <= horizonY + 2f) continue
                val sxCenter = lerpFloat(ptA.x, ptB.x, frac)
                val swRoad = lerpFloat(ptA.w, ptB.w, frac)
                val skidScreenX = sxCenter + skidX[k] * swRoad
                val skidHalfW = (swRoad * 0.022f).coerceIn(1.5f, 7.5f)
                val skidH = ((ptA.y - ptB.y).coerceAtLeast(1.5f) * 0.65f).coerceIn(2f, 16f)
                val fogFade = (1f - (relSegF / drawDistance.toFloat()) * 1.45f).coerceIn(0f, 1f)
                val a = (skidStrength[k] * fogFade).coerceIn(0f, 0.55f)
                if (a > 0.03f) {
                    drawRect(
                        color = Color(0xFF0A0B0D).copy(alpha = a),
                        topLeft = Offset(skidScreenX - skidHalfW, sy - skidH * 0.5f),
                        size = Size(skidHalfW * 2f, skidH)
                    )
                }
            }

            // 3.5 Render Multi-Segment Rainwater Puddles via 8-slice analytical world-Z perspective (symmetric & distortion-free at bottom edge)
            if (theme.hasPuddles) {
                val puddleSky = Color(theme.puddleSkyColor)
                val themePuddleBmp = when (theme) {
                    TrackTheme.ALPINE_VALLEY -> loadedSprites.puddleAlpine
                    TrackTheme.PACIFIC_COAST -> loadedSprites.puddlePacific
                    TrackTheme.DESERT_CANYON -> loadedSprites.puddleMojave
                    TrackTheme.NEON_TOKYO -> loadedSprites.puddleTokyo
                } ?: loadedSprites.puddleSprite
                val elevScaleFactor = roadSpanY / 735f
                val baseWorldZ = (baseSegmentIndex - 1) * segLength
                val maxWorldZ = (baseSegmentIndex - 1 + drawDistance) * segLength

                renderedClusterKeys.clear()
                val puddleMaxN = drawDistance - 3
                clipRect(left = 0f, top = horizonY - 2f, right = width, bottom = viewHeight) {
                    for (n in puddleMaxN downTo 0) {
                        val segIdx = (baseSegmentIndex - 1 + n).coerceIn(0, segments.size - 1)
                        val puddles = segments[segIdx].puddles
                        if (puddles.isEmpty()) continue

                        for (pIdx in puddles.indices) {
                            val puddle = puddles[pIdx]
                            val clusterKey = (puddle.clusterStartIdx.toLong() shl 16) or
                                ((puddle.offsetX * 100f).toInt().toLong() and 0xFFFFL)
                            if (!renderedClusterKeys.add(clusterKey)) continue

                            val zStart = puddle.clusterStartIdx * segLength
                            val zEnd = (puddle.clusterStartIdx + puddle.clusterLen) * segLength
                            if (zEnd - cameraZ <= 48f || zStart >= maxWorldZ) continue

                            val startRel = (zStart - baseWorldZ) / segLength
                            val endRel = (zEnd - baseWorldZ) / segLength
                            if (startRel >= drawDistance - 1f || endRel <= 0f) continue

                            val seedPhase = (puddle.shapeSeed % 5) * 0.45f
                            val baseHalfRatio = puddle.widthRatio * 0.56f

                            for (k in 0..puddleSliceCount) {
                                val t = k.toFloat() / puddleSliceCount.toFloat()
                                val zK = (zStart + (zEnd - zStart) * t).coerceAtMost(maxWorldZ)
                                val relSeg = (zK - baseWorldZ) / segLength
                                val sIdxLow = relSeg.toInt().coerceIn(0, drawDistance - 1)
                                val sFrac = relSeg - sIdxLow
                                val ptL = projectedPoints[sIdxLow]
                                val ptH = projectedPoints[sIdxLow + 1]
                                val curveK = ptL.curveOffset + (ptH.curveOffset - ptL.curveOffset) * sFrac

                                val elevIdxF = (zK / segLength).coerceIn(0f, (segments.size - 1).toFloat())
                                val elevIdx = elevIdxF.toInt().coerceIn(0, segments.size - 2)
                                val elevFrac = elevIdxF - elevIdx
                                val elevK = lerpFloat(segments[elevIdx].elevation, segments[elevIdx + 1].elevation, elevFrac)

                                val dzK = (zK - cameraZ).coerceAtLeast(45f)
                                val scaleK = (cameraDepth / dzK).coerceIn(0.008f, 6.0f)
                                val roadWK = scaleK * halfW * roadWidthFactor
                                val roadXK = halfW + (curveK - player.x - gameEngine.cameraFocusOffsetX) * roadWK
                                val roadYK = horizonY + scaleK * (cameraHeight - (elevK - baseElev)) * elevScaleFactor

                                puddleCenterX[k] = roadXK + puddle.offsetX * roadWK
                                puddleSliceY[k] = roadYK
                                puddleRoadW[k] = roadWK

                                val profile = if (k == 0 || k == puddleSliceCount) {
                                    0f
                                } else {
                                    val lobe = sin(t * PI.toFloat()).coerceAtLeast(0f).pow(0.65f)
                                    val ripple = 1f + 0.14f * cos(t * 2f * PI.toFloat() + seedPhase)
                                    lobe * ripple
                                }
                                puddleHalfW[k] = (baseHalfRatio * profile * roadWK).coerceAtMost(roadWK * 0.44f)
                            }

                            val rawNearY = puddleSliceY[0]
                            if (rawNearY <= horizonY) continue

                            // Keep slice Y monotonic toward horizon so back-slope segments tuck cleanly onto crest ridge
                            var minSliceY = rawNearY
                            var runningMinY = rawNearY
                            var anySlopeFolded = false
                            for (k in 1..puddleSliceCount) {
                                val yK = puddleSliceY[k]
                                if (yK < minSliceY) minSliceY = yK
                                if (yK > runningMinY) {
                                    puddleSliceY[k] = runningMinY
                                    anySlopeFolded = true
                                } else {
                                    runningMinY = yK
                                }
                            }

                            val nearIdx = startRel.toInt().coerceIn(0, drawDistance - 1)
                            val crestClipY = segClipY[nearIdx]
                            val hasCrestCeiling = startRel > 0.25f && crestClipY < viewHeight - 1f
                            val bottomClipY = if (hasCrestCeiling) minOf(viewHeight, crestClipY) else viewHeight
                            if (minSliceY >= bottomClipY - 0.15f) continue

                            val visibleBottomY = minOf(rawNearY, bottomClipY)
                            val visibleTopY = maxOf(minSliceY, horizonY - 2f)
                            val visibleSpanPx = (visibleBottomY - visibleTopY).coerceAtLeast(0f)
                            if (visibleSpanPx <= 0.15f) continue

                            val midRel = ((startRel + endRel) * 0.5f).coerceIn(0f, drawDistance.toFloat())
                            val rawFade = (1f - (midRel / (drawDistance - 2).toFloat())).coerceIn(0f, 1f)
                            val distanceFade = (rawFade * rawFade * (3f - 2f * rawFade)).coerceIn(0f, 1f)
                            val isCrestClipped = anySlopeFolded || (hasCrestCeiling && rawNearY > crestClipY - 1.5f)
                            val crestRevealFade = if (isCrestClipped) {
                                ((visibleSpanPx - 0.2f) / 9f).coerceIn(0f, 1f)
                            } else {
                                1f
                            }
                            val fade = distanceFade * crestRevealFade
                            if (fade <= 0.015f) continue

                            val puddleBmp = themePuddleBmp
                            val nearHalfW = (puddle.widthRatio * 0.64f * puddleRoadW[0]).coerceAtMost(puddleRoadW[0] * 0.48f)
                            val farHalfW = (puddle.widthRatio * 0.64f * puddleRoadW[puddleSliceCount]).coerceAtMost(puddleRoadW[puddleSliceCount] * 0.48f)
                            val flipPuddleX = (puddle.shapeSeed and 1) == 1

                            if (hasCrestCeiling && rawNearY > bottomClipY) {
                                clipRect(left = 0f, top = horizonY - 2f, right = width, bottom = bottomClipY) {
                                    if (puddleBmp != null) {
                                        drawProjectedPuddleSprite(
                                            puddleBmp = puddleBmp,
                                            farCx = puddleCenterX[puddleSliceCount],
                                            farY = puddleSliceY[puddleSliceCount],
                                            farHalfW = farHalfW,
                                            nearCx = puddleCenterX[0],
                                            nearY = puddleSliceY[0],
                                            nearHalfW = nearHalfW,
                                            flipX = flipPuddleX,
                                            alpha = (fade * 0.94f).coerceIn(0f, 0.95f),
                                            androidMatrix = puddlePerspMatrix,
                                            srcPts = puddleSrcPts,
                                            dstPts = puddleDstPts,
                                            matVals = puddleMatVals,
                                            composeMatrix = puddleComposeMatrix
                                        )
                                    } else {
                                        drawOrganicPuddlePool(
                                            haloPath = puddleHaloPath,
                                            waterPath = puddleWaterPath,
                                            cx = puddleCenterX,
                                            hw = puddleHalfW,
                                            sliceY = puddleSliceY,
                                            sliceCount = puddleSliceCount,
                                            viewHeight = viewHeight,
                                            skyColor = puddleSky,
                                            fade = fade,
                                            suppressTopHalo = anySlopeFolded
                                        )
                                    }
                                }
                            } else {
                                if (puddleBmp != null) {
                                    drawProjectedPuddleSprite(
                                        puddleBmp = puddleBmp,
                                        farCx = puddleCenterX[puddleSliceCount],
                                        farY = puddleSliceY[puddleSliceCount],
                                        farHalfW = farHalfW,
                                        nearCx = puddleCenterX[0],
                                        nearY = puddleSliceY[0],
                                        nearHalfW = nearHalfW,
                                        flipX = flipPuddleX,
                                        alpha = (fade * 0.94f).coerceIn(0f, 0.95f),
                                        androidMatrix = puddlePerspMatrix,
                                        srcPts = puddleSrcPts,
                                        dstPts = puddleDstPts,
                                        matVals = puddleMatVals,
                                        composeMatrix = puddleComposeMatrix
                                    )
                                } else {
                                    drawOrganicPuddlePool(
                                        haloPath = puddleHaloPath,
                                        waterPath = puddleWaterPath,
                                        cx = puddleCenterX,
                                        hw = puddleHalfW,
                                        sliceY = puddleSliceY,
                                        sliceCount = puddleSliceCount,
                                        viewHeight = viewHeight,
                                        skyColor = puddleSky,
                                        fade = fade,
                                        suppressTopHalo = anySlopeFolded
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Soft atmospheric horizon mist veil blending distant grass/asphalt into backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        fogColor.copy(alpha = 0.54f),
                        fogColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    startY = horizonY - 4f,
                    endY = horizonY + roadSpanY * 0.19f
                ),
                topLeft = Offset(0f, horizonY - 4f),
                size = Size(width, roadSpanY * 0.20f + 4f)
            )

            val vpIdx = minOf(drawDistance - 8, 50)
            val horizonVpX = if (projectedPoints[vpIdx].valid) projectedPoints[vpIdx].x else halfW
            val actorElevScaleFactor = roadSpanY / 735f
            val playerRoadY = baseRoadScreenY(horizonY, baseProjScale, cameraHeight, actorElevScaleFactor)
            val perspectiveSpanY = playerRoadY - horizonY

            // 4. Collect & Sort Active Traffic Vehicles & Opponent/Police Bikers Far-to-Near (zero per-frame heap allocations)
            // Strict horizon cutoff + smooth alpha fade so distant enemies & cars dissolve naturally before the horizon
            val maxActorDistZ = actorMaxSegs * segLength
            activeActors.clear()
            var poolCursor = 0

            val trafficList = gameEngine.traffic
            for (i in trafficList.indices) {
                val car = trafficList[i]
                val camDz = car.z - cameraZ
                val aheadDz = car.z - player.z
                if (camDz >= 60f && aheadDz <= maxActorDistZ && poolCursor < actorPool.size) {
                    val slot = actorPool[poolCursor++]
                    slot.z = car.z
                    slot.car = car
                    slot.biker = null
                    slot.crossing = null
                    activeActors.add(slot)
                }
            }

            val opponents = gameEngine.opponentBikers
            for (i in opponents.indices) {
                val op = opponents[i]
                val aheadDz = op.z - player.z
                if (aheadDz in -28f..maxActorDistZ && poolCursor < actorPool.size) {
                    val slot = actorPool[poolCursor++]
                    slot.z = op.z
                    slot.car = null
                    slot.biker = op
                    slot.crossing = null
                    activeActors.add(slot)
                }
            }

            val crossingList = gameEngine.crossingObstacles
            for (i in crossingList.indices) {
                val obs = crossingList[i]
                val aheadDz = obs.z - player.z
                if (isCrossingRenderable(aheadDz, maxActorDistZ) && poolCursor < actorPool.size) {
                    val slot = actorPool[poolCursor++]
                    slot.z = obs.z
                    slot.car = null
                    slot.biker = null
                    slot.crossing = obs
                    activeActors.add(slot)
                }
            }

            if (activeActors.size > 1) {
                activeActors.sortWith(ACTOR_DEPTH_COMPARATOR)
            }

            val maxSegLastIdx = (segments.size - 1).coerceAtLeast(0)
            val maxSegPrevIdx = (segments.size - 2).coerceAtLeast(0)
            val cameraFocusOffsetX = gameEngine.cameraFocusOffsetX
            var actorCursor = 0
            val actorCount = activeActors.size

            // 5. Render Roadside Scenery, Finish Gantry & Actors in True Far-to-Near Painter's Order
            for (n in drawDistance - 1 downTo 1) {
                val rawSegIdx = baseSegmentIndex - 1 + n
                val segZ = rawSegIdx * segLength

                // Draw all actors farther than this segment's props (entry.z > segZ) BEFORE the segment's props
                // so foreground trees/scenery properly occlude distant cars & riders behind them.
                while (actorCursor < actorCount && activeActors[actorCursor].z > segZ) {
                    drawRoadActor(
                        entry = activeActors[actorCursor],
                        baseSegmentIndex = baseSegmentIndex,
                        segLength = segLength,
                        drawDistance = drawDistance,
                        projectedPoints = projectedPoints,
                        segments = segments,
                        maxSegLastIdx = maxSegLastIdx,
                        maxSegPrevIdx = maxSegPrevIdx,
                        cameraZ = cameraZ,
                        cameraDepth = cameraDepth,
                        cameraHeight = cameraHeight,
                        cameraOffsetZ = cameraOffsetZ,
                        halfW = halfW,
                        roadWidthFactor = roadWidthFactor,
                        horizonY = horizonY,
                        baseElev = baseElev,
                        actorElevScaleFactor = actorElevScaleFactor,
                        player = player,
                        cameraFocusOffsetX = cameraFocusOffsetX,
                        segClipY = segClipY,
                        maxActorDistZ = maxActorDistZ,
                        playerSpriteScale = playerSpriteScale,
                        carAnchorProjScale = carAnchorProjScale,
                        bikerSpriteScale = bikerSpriteScale,
                        anchorProjScale = anchorProjScale,
                        perspectiveSpanY = perspectiveSpanY,
                        horizonVpX = horizonVpX,
                        theme = theme,
                        fogColor = fogColor,
                        sprites = sprites,
                        animTime = animTime,
                        playerAnchorY = playerAnchorY,
                        playerRoadY = playerRoadY,
                        viewHeight = viewHeight,
                        density = density
                    )
                    actorCursor++
                }

                val pt = projectedPoints[n]
                if (!pt.valid) continue
                if (rawSegIdx < 0 || rawSegIdx >= segments.size) continue

                val fogRatio = (n.toFloat() / drawDistance.toFloat()).coerceIn(0f, 1f)
                if (rawSegIdx == finishSegIdx && pt.y >= horizonY - 12f) {
                    val gantryPoleH = (pt.w * 0.88f).coerceIn(18f, 260f)
                    if (pt.y - gantryPoleH <= segClipY[n] + 6f) {
                        val gantryClipBottom = if (pt.y > segClipY[n] + 2f) {
                            (segClipY[n] + 2f).coerceAtMost(viewHeight)
                        } else {
                            viewHeight
                        }
                        if (gantryClipBottom < viewHeight - 1f && pt.y > gantryClipBottom) {
                            clipRect(left = 0f, top = 0f, right = width, bottom = gantryClipBottom) {
                                drawFinishGantry(pt.x, pt.y, pt.w, fogRatio, fogColor)
                            }
                        } else {
                            drawFinishGantry(pt.x, pt.y, pt.w, fogRatio, fogColor)
                        }
                    }
                }

                if (pt.y > segClipY[n] + 10f || pt.y < horizonY - 12f) continue
                val baseScale = playerSpriteScale * (pt.scale / baseProjScale)
                if (baseScale < 0.030f) continue

                val prevSegIdx = rawSegIdx - 1
                val hasBarrierSpan = (prevSegIdx >= 0 && segments[rawSegIdx].hasBarrier && segments[prevSegIdx].hasBarrier) ||
                    (rawSegIdx == 0 && segments[0].hasBarrier)

                val props = segments[rawSegIdx].props
                val skipSmallProps = n > 34 || baseScale < 0.075f
                val propPerspectiveElevationT = if (perspectiveSpanY > 1f) {
                    ((pt.y - horizonY) / perspectiveSpanY).coerceIn(0f, 1f)
                } else {
                    1f
                }

                // Pass 1: Scenery & spectators outside the barrier line (behind barrier when barrier is active)
                if (props.isNotEmpty()) {
                    for (pIdx in props.indices) {
                        val prop = props[pIdx]
                        if (hasBarrierSpan && abs(prop.offsetX) < 1.24f) continue
                        if (skipSmallProps && (
                                prop.type == SceneryType.GRASS_TUFT ||
                                prop.type == SceneryType.WILDFLOWERS ||
                                prop.type == SceneryType.WOODEN_POST
                            )
                        ) continue
                        val propX = pt.x + (prop.offsetX * pt.w)
                        if (propX > -520f && propX < width + 520f) {
                            drawDetailedSceneryProp(
                                prop = prop,
                                x = propX,
                                y = pt.y,
                                baseScale = baseScale,
                                roadHalfW = pt.w,
                                fogFactor = fogRatio,
                                theme = theme,
                                sprites = sprites,
                                vanishingX = horizonVpX,
                                horizonY = horizonY,
                                roadCurve = segments[rawSegIdx].curve,
                                raceStarted = gameEngine.raceStarted,
                                countdownStage = gameEngine.countdownStage,
                                goBannerTimer = gameEngine.goBannerTimer,
                                isStartMarshalWaving = gameEngine.isStartMarshalWaving,
                                animTime = animTime,
                                perspectiveElevationT = propPerspectiveElevationT
                            )
                        }
                    }
                }

                // True 3D perspective-converging galvanized guardrail + red/white racing chevron barrier.
                // Clipped against segClipY[n - 1] (terrain in FRONT of this span) so the full barrier body renders intact!
                if (hasBarrierSpan) {
                    val prevPt = projectedPoints[n - 1]
                    if (prevPt.valid && prevPt.y > pt.y + 0.25f) {
                        val clipBottomY = minOf(viewHeight, segClipY[n - 1])
                        val barrierTopFarY = pt.y - pt.w * 0.26f
                        if (barrierTopFarY < clipBottomY + 2f) {
                            val needsHillClip = prevPt.y > clipBottomY + 1f && clipBottomY < viewHeight - 0.5f
                            if (needsHillClip) {
                                clipRect(left = 0f, top = 0f, right = width, bottom = clipBottomY) {
                                    drawPerspectiveRoadsideBarrier(
                                        scratchPath = scratchPath,
                                        prevX = prevPt.x,
                                        prevY = prevPt.y,
                                        prevW = prevPt.w,
                                        currX = pt.x,
                                        currY = pt.y,
                                        currW = pt.w,
                                        segIdx = rawSegIdx,
                                        fogRatio = fogRatio,
                                        fogColor = fogColor,
                                        isNight = theme.isNight
                                    )
                                }
                            } else {
                                drawPerspectiveRoadsideBarrier(
                                    scratchPath = scratchPath,
                                    prevX = prevPt.x,
                                    prevY = prevPt.y,
                                    prevW = prevPt.w,
                                    currX = pt.x,
                                    currY = pt.y,
                                    currW = pt.w,
                                    segIdx = rawSegIdx,
                                    fogRatio = fogRatio,
                                    fogColor = fogColor,
                                    isNight = theme.isNight
                                )
                            }
                        }
                    }
                }

                // Pass 2: Marshals & near-edge props inside the barrier line (in front of barrier)
                if (hasBarrierSpan && props.isNotEmpty()) {
                    for (pIdx in props.indices) {
                        val prop = props[pIdx]
                        if (abs(prop.offsetX) >= 1.24f) continue
                        if (skipSmallProps && (
                                prop.type == SceneryType.GRASS_TUFT ||
                                prop.type == SceneryType.WILDFLOWERS ||
                                prop.type == SceneryType.WOODEN_POST
                            )
                        ) continue
                        val propX = pt.x + (prop.offsetX * pt.w)
                        if (propX > -520f && propX < width + 520f) {
                            drawDetailedSceneryProp(
                                prop = prop,
                                x = propX,
                                y = pt.y,
                                baseScale = baseScale,
                                roadHalfW = pt.w,
                                fogFactor = fogRatio,
                                theme = theme,
                                sprites = sprites,
                                vanishingX = horizonVpX,
                                horizonY = horizonY,
                                roadCurve = segments[rawSegIdx].curve,
                                raceStarted = gameEngine.raceStarted,
                                countdownStage = gameEngine.countdownStage,
                                goBannerTimer = gameEngine.goBannerTimer,
                                isStartMarshalWaving = gameEngine.isStartMarshalWaving,
                                animTime = animTime,
                                perspectiveElevationT = propPerspectiveElevationT
                            )
                        }
                    }
                }
            }

            // Drain any remaining close-range actors (entry.z <= baseSegmentIndex * segLength) in front of all n >= 1 props
            while (actorCursor < actorCount) {
                drawRoadActor(
                    entry = activeActors[actorCursor],
                    baseSegmentIndex = baseSegmentIndex,
                    segLength = segLength,
                    drawDistance = drawDistance,
                    projectedPoints = projectedPoints,
                    segments = segments,
                    maxSegLastIdx = maxSegLastIdx,
                    maxSegPrevIdx = maxSegPrevIdx,
                    cameraZ = cameraZ,
                    cameraDepth = cameraDepth,
                    cameraHeight = cameraHeight,
                    cameraOffsetZ = cameraOffsetZ,
                    halfW = halfW,
                    roadWidthFactor = roadWidthFactor,
                    horizonY = horizonY,
                    baseElev = baseElev,
                    actorElevScaleFactor = actorElevScaleFactor,
                    player = player,
                    cameraFocusOffsetX = cameraFocusOffsetX,
                    segClipY = segClipY,
                    maxActorDistZ = maxActorDistZ,
                    playerSpriteScale = playerSpriteScale,
                    carAnchorProjScale = carAnchorProjScale,
                    bikerSpriteScale = bikerSpriteScale,
                    anchorProjScale = anchorProjScale,
                    perspectiveSpanY = perspectiveSpanY,
                    horizonVpX = horizonVpX,
                    theme = theme,
                    fogColor = fogColor,
                    sprites = sprites,
                    animTime = animTime,
                    playerAnchorY = playerAnchorY,
                    playerRoadY = playerRoadY,
                    viewHeight = viewHeight,
                    density = density
                )
                actorCursor++
            }

            // Crossing pedestrians & deer are now rendered inside the Z-sorted far-to-near painter's loop (drawRoadActor)
            // so roadside pine trees, cars, and motorcycles occlude them naturally by depth.

            // 6.75 Render Zero-Allocation 3D World-Space Particle System (off-road roost, bouncing sparks, trailing smoke, wet spray, biome motes)
            dynamicFovState[1] = (horizonVpX / width.coerceAtLeast(1f)).coerceIn(0.25f, 0.75f)
            particlePool.render(
                drawScope = this,
                baseWorldZ = baseWorldZ,
                segLength = segLength,
                drawDistance = drawDistance,
                horizonY = horizonY,
                roadSpanY = roadSpanY,
                projectedX = { projectedPoints[it].x },
                projectedY = { projectedPoints[it].y },
                projectedW = { projectedPoints[it].w },
                projectedScale = { projectedPoints[it].scale },
                projectedValid = { projectedPoints[it].valid },
                segClipY = segClipY
            )

            // 7. Render Foreground HD Player Superbike & Leathered Rider
            val playerFocusShift = gameEngine.cameraFocusOffsetX * (baseProjScale * halfW * roadWidthFactor)
            val playerOffsetX = halfW + player.lean * (11f * density) - playerFocusShift
            val playerSegCurve = lerpFloat(baseSegment.curve, nextSegment.curve, baseFrac)
            drawDetailedBikerSprite(
                biker = player,
                x = playerOffsetX,
                y = playerAnchorY,
                scale = bikerSpriteScale,
                isSelf = true,
                sprites = sprites,
                vanishingX = horizonVpX,
                horizonY = horizonY,
                roadCurve = playerSegCurve,
                isNight = theme.isNight,
                theme = theme
            )

            // 7.5 Peripheral velocity motion streaks (smoothly active at high speed > 145 km/h & surging on Nitro)
            val highSpeedStreakT = ((player.speed - 145f) / 115f).coerceIn(0f, 1f)
            val isNitroStreaking = player.isNitroActive && player.speed > 70f
            if (isNitroStreaking || highSpeedStreakT > 0.04f) {
                val baseAlpha = if (isNitroStreaking) {
                    ((player.speed / player.maxSpeed.coerceAtLeast(1f)) * 0.42f).coerceIn(0.18f, 0.44f)
                } else {
                    highSpeedStreakT * 0.22f
                }
                val streakCol = if (isNitroStreaking) Color(0xFF80D8FF) else Color(0xFFE0F2FE)
                val streakCount = if (isNitroStreaking) 12 else 8
                val vpX = horizonVpX
                val vpY = horizonY
                for (i in 0 until streakCount) {
                    val side = if (i % 2 == 0) -1f else 1f
                    val idx = i / 2
                    val phase = (animTime * (if (isNitroStreaking) 4.6f else 3.4f) + idx * 0.19f + (if (side > 0f) 0.11f else 0f)) % 1f
                    val yRatio = 0.10f + (idx * 0.17f)
                    val targetY = (horizonY * 0.35f + (viewHeight - horizonY * 0.35f) * yRatio).coerceAtMost(viewHeight - 6f)
                    val targetX = if (side < 0f) 0f else width
                    val innerT = 0.64f + phase * 0.20f
                    val outerT = (innerT + (if (isNitroStreaking) 0.20f else 0.14f)).coerceAtMost(1f)
                    val sx = lerpFloat(vpX, targetX, innerT)
                    val sy = lerpFloat(vpY, targetY, innerT)
                    val ex = lerpFloat(vpX, targetX, outerT)
                    val ey = lerpFloat(vpY, targetY, outerT)
                    drawLine(
                        color = streakCol.copy(alpha = baseAlpha * (1f - phase * 0.55f)),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = (1.5f + idx * 0.20f) * density,
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Screen
                    )
                }
            }

            // 8. Rain Streaks & Asphalt Splash Glints on Tokyo Midnight Expressway
            if (theme == TrackTheme.NEON_TOKYO) {
                drawRainOverlay(width, viewHeight, horizonY, animTime)
            }

            // 8.25 Volumetric Lighting Pass (Crepuscular daytime God Rays / Tokyo volumetric neon mist shafts)
            drawVolumetricLightingPass(
                theme = theme,
                width = width,
                viewHeight = viewHeight,
                horizonY = horizonY,
                parallaxOffset = gameEngine.skyParallaxOffset,
                animTime = animTime
            )

            // 8.5 Fallback Biome Atmospheric Veil on API 24-32 (API 33+ uses full AGSL Split-Tone Color Grading + ACES)
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
                val gradeTop = when (theme) {
                    TrackTheme.ALPINE_VALLEY -> Color(0x0B7EC8E3)
                    TrackTheme.PACIFIC_COAST -> Color(0x0DFFE0A3)
                    TrackTheme.DESERT_CANYON -> Color(0x14FF9E44)
                    TrackTheme.NEON_TOKYO -> Color(0x1400B8D4)
                }
                val gradeBottom = when (theme) {
                    TrackTheme.ALPINE_VALLEY -> Color(0x061B3A4B)
                    TrackTheme.PACIFIC_COAST -> Color(0x080077B6)
                    TrackTheme.DESERT_CANYON -> Color(0x0E7A2E0D)
                    TrackTheme.NEON_TOKYO -> Color(0x12D500F9)
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(gradeTop, Color.Transparent, gradeBottom),
                        startY = 0f,
                        endY = viewHeight
                    ),
                    topLeft = Offset.Zero,
                    size = Size(width, viewHeight)
                )
            }
        }

        // 9. Fatal Crash Screen FX (Pulsing Crimson Vignette + Crisp Impact Flash)
        if (gameEngine.fatalVignetteAlpha > 0.01f) {
            val pulse = 0.86f + 0.14f * sin(animTime * 16f)
            val vigAlpha = (gameEngine.fatalVignetteAlpha * pulse).coerceIn(0f, 0.82f)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.32f to Color.Transparent,
                        0.68f to Color(0xFFD50000).copy(alpha = vigAlpha * 0.38f),
                        1.0f to Color(0xFF7F0000).copy(alpha = vigAlpha * 0.88f)
                    ),
                    center = Offset(halfW, viewHeight * 0.50f),
                    radius = maxOf(width, height) * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(width, height)
            )
        }

        if (gameEngine.fatalFlashAlpha > 0.01f) {
            val flashAlpha = gameEngine.fatalFlashAlpha.coerceIn(0f, 0.75f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF8E1).copy(alpha = flashAlpha),
                        Color(0xFFFFB74D).copy(alpha = flashAlpha * 0.55f),
                        Color(0xFFFF5252).copy(alpha = flashAlpha * 0.22f)
                    ),
                    center = Offset(halfW, viewHeight * 0.55f),
                    radius = maxOf(width, height) * 0.80f
                ),
                topLeft = Offset.Zero,
                size = Size(width, height)
            )
        }

        // 10. Optional Subtle Retro CRT Scanlines (single batched Path)
        if (crtFilterEnabled) {
            drawSubtleCrtOverlay(crtScanlinePath, crtCachedDims, width, height)
        }
    }
}

private fun DrawScope.drawProjectedPuddleSprite(
    puddleBmp: ImageBitmap,
    farCx: Float,
    farY: Float,
    farHalfW: Float,
    nearCx: Float,
    nearY: Float,
    nearHalfW: Float,
    flipX: Boolean,
    alpha: Float,
    androidMatrix: Matrix,
    srcPts: FloatArray,
    dstPts: FloatArray,
    matVals: FloatArray,
    composeMatrix: ComposeMatrix
) {
    if (alpha <= 0.015f || nearY - farY < 0.75f || nearHalfW < 1.5f || farHalfW < 0.5f) return
    val bmpW = puddleBmp.width
    val bmpH = puddleBmp.height
    if (bmpW <= 0 || bmpH <= 0) return

    val fw = bmpW.toFloat()
    val fh = bmpH.toFloat()
    if (flipX) {
        srcPts[0] = fw; srcPts[1] = 0f
        srcPts[2] = 0f; srcPts[3] = 0f
        srcPts[4] = 0f; srcPts[5] = fh
        srcPts[6] = fw; srcPts[7] = fh
    } else {
        srcPts[0] = 0f; srcPts[1] = 0f
        srcPts[2] = fw; srcPts[3] = 0f
        srcPts[4] = fw; srcPts[5] = fh
        srcPts[6] = 0f; srcPts[7] = fh
    }

    dstPts[0] = farCx - farHalfW;   dstPts[1] = farY
    dstPts[2] = farCx + farHalfW;   dstPts[3] = farY
    dstPts[4] = nearCx + nearHalfW; dstPts[5] = nearY
    dstPts[6] = nearCx - nearHalfW; dstPts[7] = nearY

    if (!androidMatrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) return
    androidMatrix.getValues(matVals)
    val v = composeMatrix.values
    v[0] = matVals[0];  v[1] = matVals[3];  v[2] = 0f; v[3] = matVals[6]
    v[4] = matVals[1];  v[5] = matVals[4];  v[6] = 0f; v[7] = matVals[7]
    v[8] = 0f;          v[9] = 0f;          v[10] = 1f; v[11] = 0f
    v[12] = matVals[2]; v[13] = matVals[5]; v[14] = 0f; v[15] = matVals[8]

    withTransform({
        transform(composeMatrix)
    }) {
        drawImage(
            image = puddleBmp,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bmpW, bmpH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(bmpW, bmpH),
            alpha = alpha
        )
    }
}

private fun DrawScope.drawOrganicPuddlePool(
    haloPath: Path,
    waterPath: Path,
    cx: FloatArray,
    hw: FloatArray,
    sliceY: FloatArray,
    sliceCount: Int,
    viewHeight: Float,
    skyColor: Color,
    fade: Float,
    suppressTopHalo: Boolean = false
) {
    val yBottom = sliceY[0]
    val yTop = sliceY[sliceCount]
    val hSpan = (yBottom - yTop).coerceAtLeast(0.35f)

    fun fillPoolPath(target: Path, scaleX: Float, yPadBottom: Float, yPadTop: Float) {
        val y0 = yBottom + yPadBottom
        val yLast = yTop - yPadTop
        val firstRx = hw[1] * scaleX
        val lastRx = hw[sliceCount - 1] * scaleX

        target.rewind()
        target.moveTo(cx[0], y0)
        // Smooth rounded bottom-right shoulder
        val brCtrlX = cx[0] + firstRx * 0.52f
        val brEndX = (brCtrlX + cx[1] + firstRx) * 0.5f
        val brEndY = (y0 + sliceY[1]) * 0.5f
        target.quadraticTo(brCtrlX, y0, brEndX, brEndY)

        // Right shoreline up through intermediate perspective slices
        for (k in 1 until sliceCount - 1) {
            val curX = cx[k] + hw[k] * scaleX
            val curY = sliceY[k]
            val nxtX = cx[k + 1] + hw[k + 1] * scaleX
            val nxtY = sliceY[k + 1]
            target.quadraticTo(curX, curY, (curX + nxtX) * 0.5f, (curY + nxtY) * 0.5f)
        }

        // Top-right shoulder into rounded top tip
        val trEndX = cx[sliceCount] + lastRx * 0.52f
        val trMidX = (cx[sliceCount - 1] + lastRx + trEndX) * 0.5f
        val trMidY = (sliceY[sliceCount - 1] + yLast) * 0.5f
        target.quadraticTo(cx[sliceCount - 1] + lastRx, sliceY[sliceCount - 1], trMidX, trMidY)
        target.quadraticTo(trEndX, yLast, cx[sliceCount], yLast)

        // Top-left shoulder down through intermediate perspective slices
        val tlCtrlX = cx[sliceCount] - lastRx * 0.52f
        val tlMidX = (tlCtrlX + cx[sliceCount - 1] - lastRx) * 0.5f
        val tlMidY = (yLast + sliceY[sliceCount - 1]) * 0.5f
        target.quadraticTo(tlCtrlX, yLast, tlMidX, tlMidY)

        for (k in sliceCount - 1 downTo 2) {
            val curX = cx[k] - hw[k] * scaleX
            val curY = sliceY[k]
            val nxtX = cx[k - 1] - hw[k - 1] * scaleX
            val nxtY = sliceY[k - 1]
            target.quadraticTo(curX, curY, (curX + nxtX) * 0.5f, (curY + nxtY) * 0.5f)
        }

        // Bottom-left shoulder back to bottom-center tip
        val blCtrlX = cx[0] - firstRx * 0.52f
        val blMidX = (cx[1] - firstRx + blCtrlX) * 0.5f
        val blMidY = (sliceY[1] + y0) * 0.5f
        target.quadraticTo(cx[1] - firstRx, sliceY[1], blMidX, blMidY)
        target.quadraticTo(blCtrlX, y0, cx[0], y0)
        target.close()
    }

    // 1. Soft damp asphalt rim darkening smoothly around the pool
    val haloPadY = (hSpan * 0.045f).coerceIn(0.35f, 22f)
    // Layered feathered halo: wide faint ring + tighter ring so the rim fades into the asphalt
    fillPoolPath(haloPath, scaleX = 1.26f, yPadBottom = haloPadY * 2f, yPadTop = if (suppressTopHalo) 0f else haloPadY * 2f)
    drawPath(
        path = haloPath,
        color = Color(0xFF0E1217).copy(alpha = 0.10f * fade)
    )
    fillPoolPath(haloPath, scaleX = 1.13f, yPadBottom = haloPadY, yPadTop = if (suppressTopHalo) 0f else haloPadY)
    drawPath(
        path = haloPath,
        color = Color(0xFF0E1217).copy(alpha = 0.16f * fade)
    )

    // Feathered shoreline: slightly larger, very faint water tint softens the hard edge
    fillPoolPath(waterPath, scaleX = 1.07f, yPadBottom = haloPadY * 0.4f, yPadTop = if (suppressTopHalo) 0f else haloPadY * 0.4f)
    drawPath(
        path = waterPath,
        color = Color(0xFF4C6F91).copy(alpha = 0.10f * fade)
    )

    // 2. Translucent curved water surface reflecting sky softly without distortion
    fillPoolPath(waterPath, scaleX = 1.0f, yPadBottom = 0f, yPadTop = 0f)
    drawPath(
        path = waterPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                skyColor.copy(alpha = 0.44f * fade),
                Color(0xFF4C6F91).copy(alpha = 0.30f * fade),
                Color(0xFF1F2B38).copy(alpha = 0.34f * fade)
            ),
            startY = yTop,
            endY = maxOf(yBottom, yTop + 1f)
        )
    )

    // 3. Delicate sky/cloud specular shimmer fading progressively with distance
    val sheenIdx = (sliceCount * 5) / 8
    val sheenY = sliceY[sheenIdx]
    val sheenW = hw[sheenIdx] * 1.18f
    val sheenH = (sliceY[sheenIdx - 1] - sliceY[sheenIdx + 1]).coerceAtLeast(0.6f) * 0.85f
    val sheenFade = ((fade - 0.12f) / 0.48f).coerceIn(0f, 1f)
    if (sheenFade > 0.01f && sheenW > 6f && sheenH > 1.2f && sheenY < viewHeight + 24f) {
        drawOval(
            color = Color(0xFFE3F2FD).copy(alpha = 0.18f * fade * sheenFade),
            topLeft = Offset(cx[sheenIdx] - sheenW * 0.5f, sheenY - sheenH * 0.5f),
            size = Size(sheenW, sheenH)
        )
        // Subtle ripple ring highlight
        drawOval(
            color = Color.White.copy(alpha = 0.12f * fade * sheenFade),
            topLeft = Offset(cx[sheenIdx] - sheenW * 0.32f, sheenY - sheenH * 0.3f),
            size = Size(sheenW * 0.64f, sheenH * 0.6f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f)
        )
    }
}

private fun DrawScope.drawTrapezoid(
    scratchPath: Path,
    c1x: Float, c1y: Float,
    c2x: Float, c2y: Float,
    c3x: Float, c3y: Float,
    c4x: Float, c4y: Float,
    color: Color
) {
    scratchPath.rewind()
    scratchPath.moveTo(c1x, c1y)
    scratchPath.lineTo(c2x, c2y)
    scratchPath.lineTo(c3x, c3y)
    scratchPath.lineTo(c4x, c4y)
    scratchPath.close()
    drawPath(scratchPath, color)
}

/**
 * Draws a continuous 3D perspective-projected galvanized metal guardrail + red-and-white racing
 * chevron banner along both road shoulders connecting `(prevX ± 1.24 * prevW, prevY)` to
 * `(currX ± 1.24 * currW, currY)`. Zero per-frame heap allocations (reuses [scratchPath]).
 */
private fun DrawScope.drawPerspectiveRoadsideBarrier(
    scratchPath: Path,
    prevX: Float,
    prevY: Float,
    prevW: Float,
    currX: Float,
    currY: Float,
    currW: Float,
    segIdx: Int,
    fogRatio: Float,
    fogColor: Color,
    isNight: Boolean
) {
    val distFade = if (fogRatio > 0.84f) ((1f - fogRatio) / 0.16f).coerceIn(0f, 1f) else 1f
    if (distFade <= 0.02f || prevY <= currY + 0.25f || prevW <= 2f || currW <= 2f) return

    val fogBlend = (fogRatio * 0.48f).coerceIn(0f, 0.56f)
    val shadowCol = Color(0xFF0A0D10).copy(alpha = (0.42f * distFade * (1f - fogRatio * 0.52f)).coerceIn(0f, 0.45f))
    val postCol = lerpColor(if (isNight) Color(0xFF5A6572) else Color(0xFF7E8B97), fogColor, fogBlend).copy(alpha = distFade)
    val postShadeCol = lerpColor(if (isNight) Color(0xFF333B44) else Color(0xFF49545F), fogColor, fogBlend).copy(alpha = distFade)
    val railFaceCol = lerpColor(if (isNight) Color(0xFF7B8FA0) else Color(0xFFB4C2CC), fogColor, fogBlend).copy(alpha = distFade)
    val railHiCol = lerpColor(if (isNight) Color(0xFFB4C5D4) else Color(0xFFEDF2F5), fogColor, fogBlend * 0.85f).copy(alpha = distFade)
    val railUnderCol = lerpColor(if (isNight) Color(0xFF2B3540) else Color(0xFF455460), fogColor, fogBlend).copy(alpha = distFade)
    val botRailCol = lerpColor(if (isNight) Color(0xFF536270) else Color(0xFF8393A0), fogColor, fogBlend).copy(alpha = distFade)
    val chevronRed = lerpColor(if (isNight) Color(0xFFB71C1C) else Color(0xFFD62828), fogColor, fogBlend * 0.88f).copy(alpha = distFade)
    val chevronWhite = lerpColor(if (isNight) Color(0xFFCFD8DC) else Color(0xFFF3F6F9), fogColor, fogBlend * 0.82f).copy(alpha = distFade)

    val hNear = prevW * 0.25f
    val hFar = currW * 0.25f

    for (sideIdx in 0..1) {
        val side = if (sideIdx == 0) -1f else 1f
        val xNear = prevX + side * 1.24f * prevW
        val xFar = currX + side * 1.24f * currW

        // 1. Grounded contact shadow along the shoulder base
        val shInNear = xNear - side * prevW * 0.045f
        val shOutNear = xNear + side * prevW * 0.075f
        val shInFar = xFar - side * currW * 0.045f
        val shOutFar = xFar + side * currW * 0.075f
        drawTrapezoid(
            scratchPath,
            shInNear, prevY + 1.0f,
            shInFar, currY - 0.3f,
            shOutFar, currY - 0.3f,
            shOutNear, prevY + 1.0f,
            shadowCol
        )

        // 2. Vertical galvanized steel support posts at far end (t=1.0) and mid-span (t=0.5)
        for (p in 0..1) {
            val tPost = if (p == 0) 1.0f else 0.5f
            val px = lerpFloat(xNear, xFar, tPost)
            val py = lerpFloat(prevY, currY, tPost)
            val pw = lerpFloat(prevW, currW, tPost)
            val ph = lerpFloat(hNear, hFar, tPost) * 1.04f
            val postW = (pw * 0.022f).coerceIn(1.1f, 11f)
            drawRect(
                color = postCol,
                topLeft = Offset(px - postW * 0.5f, py - ph),
                size = Size(postW, ph + 1f)
            )
            if (postW >= 2.4f) {
                drawRect(
                    color = postShadeCol,
                    topLeft = Offset(px + (if (side > 0f) 0f else -postW * 0.5f), py - ph),
                    size = Size(postW * 0.42f, ph + 1f)
                )
            }
        }

        // 3. Red-and-white racing chevron banner (2 alternating panels per segment, 0.24h..0.84h)
        for (k in 0..1) {
            val t0 = k * 0.5f
            val t1 = (k + 1) * 0.5f
            val bx0 = lerpFloat(xNear, xFar, t0)
            val by0 = lerpFloat(prevY, currY, t0)
            val bh0 = lerpFloat(hNear, hFar, t0)
            val bx1 = lerpFloat(xNear, xFar, t1)
            val by1 = lerpFloat(prevY, currY, t1)
            val bh1 = lerpFloat(hNear, hFar, t1)

            val isRed = ((segIdx * 2 + k) and 1) == 0
            val panelCol = if (isRed) chevronRed else chevronWhite
            val accentCol = if (isRed) chevronWhite else chevronRed

            drawTrapezoid(
                scratchPath,
                bx0, by0 - bh0 * 0.24f,
                bx1, by1 - bh1 * 0.24f,
                bx1, by1 - bh1 * 0.84f,
                bx0, by0 - bh0 * 0.84f,
                panelCol
            )

            // Diagonal racing chevron stripe across each panel face
            if (bh0 > 6f) {
                val cB0 = lerpFloat(t0, t1, 0.16f)
                val cB1 = lerpFloat(t0, t1, 0.48f)
                val cT0 = lerpFloat(t0, t1, 0.42f)
                val cT1 = lerpFloat(t0, t1, 0.74f)
                drawTrapezoid(
                    scratchPath,
                    lerpFloat(xNear, xFar, cB0), lerpFloat(prevY, currY, cB0) - lerpFloat(hNear, hFar, cB0) * 0.28f,
                    lerpFloat(xNear, xFar, cB1), lerpFloat(prevY, currY, cB1) - lerpFloat(hNear, hFar, cB1) * 0.28f,
                    lerpFloat(xNear, xFar, cT1), lerpFloat(prevY, currY, cT1) - lerpFloat(hNear, hFar, cT1) * 0.80f,
                    lerpFloat(xNear, xFar, cT0), lerpFloat(prevY, currY, cT0) - lerpFloat(hNear, hFar, cT0) * 0.80f,
                    accentCol
                )
            }
        }

        // 4. Continuous bottom galvanized steel kick-rail (0.14h..0.24h)
        drawTrapezoid(
            scratchPath,
            xNear, prevY - hNear * 0.14f,
            xFar, currY - hFar * 0.14f,
            xFar, currY - hFar * 0.24f,
            xNear, prevY - hNear * 0.24f,
            botRailCol
        )

        // 5. Continuous top galvanized steel guardrail (0.84h..1.00h) with bright top highlight & dark underside
        drawTrapezoid(
            scratchPath,
            xNear, prevY - hNear * 0.84f,
            xFar, currY - hFar * 0.84f,
            xFar, currY - hFar * 1.00f,
            xNear, prevY - hNear * 1.00f,
            railFaceCol
        )
        drawTrapezoid(
            scratchPath,
            xNear, prevY - hNear * 0.95f,
            xFar, currY - hFar * 0.95f,
            xFar, currY - hFar * 1.00f,
            xNear, prevY - hNear * 1.00f,
            railHiCol
        )
        drawTrapezoid(
            scratchPath,
            xNear, prevY - hNear * 0.81f,
            xFar, currY - hFar * 0.81f,
            xFar, currY - hFar * 0.85f,
            xNear, prevY - hNear * 0.85f,
            railUnderCol
        )
    }
}

private fun DrawScope.drawFinishGantry(
    x: Float,
    y: Float,
    roadW: Float,
    fogFactor: Float = 0f,
    fogColor: Color = Color(0xFF9EB4CE)
) {
    val distFade = if (fogFactor > 0.84f) ((1f - fogFactor) / 0.16f).coerceIn(0f, 1f) else 1f
    if (distFade <= 0.02f || roadW < 10f) return

    val fogBlend = (fogFactor * 0.44f).coerceIn(0f, 0.50f)
    val poleCol = lerpColor(Color(0xFF90A4AE), fogColor, fogBlend).copy(alpha = distFade)
    val frameCol = lerpColor(Color(0xFF141618), fogColor, fogBlend).copy(alpha = distFade)
    val whiteCheck = lerpColor(Color(0xFFF6F8FA), fogColor, fogBlend * 0.72f).copy(alpha = distFade)
    val trimRed = lerpColor(Color(0xFFD50000), fogColor, fogBlend * 0.8f).copy(alpha = distFade)

    val poleW = (roadW * 0.055f).coerceIn(2.5f, 22f)
    val poleH = (roadW * 0.88f).coerceIn(18f, 260f)
    val spanHalfW = roadW * 1.05f
    drawRect(poleCol, Offset(x - spanHalfW - poleW, y - poleH), Size(poleW, poleH))
    drawRect(poleCol, Offset(x + spanHalfW, y - poleH), Size(poleW, poleH))

    val bannerH = (poleH * 0.27f).coerceAtLeast(5f)
    val bannerY = y - poleH
    val bannerW = spanHalfW * 2f + poleW * 0.6f
    val startX = x - spanHalfW - poleW * 0.3f
    drawRect(frameCol, Offset(startX, bannerY), Size(bannerW, bannerH))
    val trimH = (bannerH * 0.14f).coerceAtLeast(1.2f)
    drawRect(trimRed, Offset(startX, bannerY - trimH * 0.5f), Size(bannerW, trimH))
    drawRect(trimRed, Offset(startX, bannerY + bannerH - trimH * 0.5f), Size(bannerW, trimH))

    val cols = 14
    val colW = bannerW / cols
    val halfBannerH = bannerH * 0.5f
    for (c in 0 until cols) {
        val cx = startX + c * colW
        if (c % 2 == 0) {
            drawRect(whiteCheck, Offset(cx, bannerY), Size(colW + 0.4f, halfBannerH))
        } else {
            drawRect(whiteCheck, Offset(cx, bannerY + halfBannerH), Size(colW + 0.4f, halfBannerH))
        }
    }
}

private fun DrawScope.drawCheckeredRoadLine(
    scratchPath: Path,
    x1: Float, bottomY: Float, w1: Float,
    x2: Float, topY: Float, w2: Float,
    clipT: Float,
    uStart: Float,
    uEnd: Float,
    fogRatio: Float,
    fogColor: Color
) {
    val span = (1f - clipT).coerceAtLeast(0.001f)
    if (clipT >= uEnd) return
    val uMid = (uStart + uEnd) * 0.5f
    val t0 = ((uStart - clipT) / span).coerceIn(0f, 1f)
    val t1 = ((uMid - clipT) / span).coerceIn(0f, 1f)
    val t2 = ((uEnd - clipT) / span).coerceIn(0f, 1f)

    val y0 = lerpFloat(bottomY, topY, t0)
    val y1 = lerpFloat(bottomY, topY, t1)
    val y2 = lerpFloat(bottomY, topY, t2)
    val cx0 = lerpFloat(x1, x2, t0)
    val cx1 = lerpFloat(x1, x2, t1)
    val cx2 = lerpFloat(x1, x2, t2)
    val rw0 = lerpFloat(w1, w2, t0) * 0.90f
    val rw1 = lerpFloat(w1, w2, t1) * 0.90f
    val rw2 = lerpFloat(w1, w2, t2) * 0.90f

    val fogBlend = (fogRatio * 0.44f).coerceIn(0f, 0.48f)
    val lightTile = lerpColor(Color(0xF5FFFFFF), fogColor, fogBlend)
    val darkTile = lerpColor(Color(0xEE14161A), fogColor, fogBlend)

    val cols = 12
    for (c in 0 until cols) {
        val fL = -1f + (2f * c / cols)
        val fR = -1f + (2f * (c + 1) / cols)
        val cBottom = if (c % 2 == 0) lightTile else darkTile
        val cTop = if (c % 2 == 0) darkTile else lightTile
        drawTrapezoid(
            scratchPath,
            cx0 + fL * rw0, y0,
            cx1 + fL * rw1, y1,
            cx1 + fR * rw1, y1,
            cx0 + fR * rw0, y0,
            cBottom
        )
        drawTrapezoid(
            scratchPath,
            cx1 + fL * rw1, y1,
            cx2 + fL * rw2, y2,
            cx2 + fR * rw2, y2,
            cx1 + fR * rw1, y1,
            cTop
        )
    }
}

private fun DrawScope.drawRainOverlay(width: Float, height: Float, horizonY: Float, animTime: Float) {
    // 1. Two-depth rain streaks (distant fine mist + foreground crisp drops)
    val dropCount = 38
    for (i in 0 until dropCount) {
        val near = (i % 3 == 0)
        val speedY = if (near) 1180f else 820f
        val speedX = if (near) 220f else 155f
        val rx = ((i * 97.3f + animTime * speedX) % width)
        val ry = ((i * 131.7f + animTime * speedY) % height)
        val lenY = if (near) 32f else 20f
        val lenX = if (near) -6.5f else -4.0f
        drawLine(
            color = if (near) Color(0x52C8F4FF) else Color(0x30AEEBFF),
            start = Offset(rx, ry),
            end = Offset(rx + lenX, ry + lenY),
            strokeWidth = if (near) 1.6f else 1.1f
        )
    }

    // 2. Subtle raindrop splash glints on wet asphalt below horizon
    val roadSpan = (height - horizonY).coerceAtLeast(40f)
    val splashCount = 14
    for (i in 0 until splashCount) {
        val phase = (animTime * 3.1f + i * 0.37f) % 1f
        val depthT = ((i * 0.29f + 0.14f) % 0.85f) + 0.12f
        val sy = horizonY + roadSpan * (depthT * depthT)
        val spread = width * (0.14f + depthT * 0.36f)
        val sx = width * 0.5f + sin(i * 4.7f + (animTime * 0.6f).toInt() * 1.9f) * spread
        val rW = (3.5f + phase * 7.5f) * (0.4f + depthT * 0.8f)
        val rH = rW * 0.28f
        val a = ((1f - phase) * 0.38f * depthT).coerceIn(0f, 0.36f)
        if (a > 0.03f) {
            drawOval(
                color = Color(0xFFC8F6FF).copy(alpha = a),
                topLeft = Offset(sx - rW * 0.5f, sy - rH * 0.5f),
                size = Size(rW, rH),
                style = Stroke(width = 1.0f)
            )
        }
    }
}

private fun DrawScope.drawSubtleCrtOverlay(
    cachedPath: Path,
    cachedDims: FloatArray,
    width: Float,
    height: Float
) {
    if (cachedDims[0] != width || cachedDims[1] != height) {
        cachedDims[0] = width
        cachedDims[1] = height
        cachedPath.rewind()
        var y = 0f
        val lineSpacing = 7f
        while (y < height) {
            cachedPath.moveTo(0f, y)
            cachedPath.lineTo(width, y)
            y += lineSpacing
        }
    }
    drawPath(cachedPath, color = Color(0x14000000), style = Stroke(width = 1f))
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color(0x3D000000)),
            center = Offset(width * 0.5f, height * 0.45f),
            radius = maxOf(width, height) * 0.72f
        ),
        topLeft = Offset.Zero,
        size = Size(width, height)
    )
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

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

private fun DrawScope.drawRoadActor(
    entry: MutableRoadActor,
    baseSegmentIndex: Int,
    segLength: Float,
    drawDistance: Int,
    projectedPoints: Array<MutableScreenPoint>,
    segments: List<RoadSegment>,
    maxSegLastIdx: Int,
    maxSegPrevIdx: Int,
    cameraZ: Float,
    cameraDepth: Float,
    cameraHeight: Float,
    cameraOffsetZ: Float,
    halfW: Float,
    roadWidthFactor: Float,
    horizonY: Float,
    baseElev: Float,
    actorElevScaleFactor: Float,
    player: Biker,
    cameraFocusOffsetX: Float,
    segClipY: FloatArray,
    maxActorDistZ: Float,
    playerSpriteScale: Float,
    carAnchorProjScale: Float,
    bikerSpriteScale: Float,
    anchorProjScale: Float,
    perspectiveSpanY: Float,
    horizonVpX: Float,
    theme: TrackTheme,
    fogColor: Color,
    sprites: WorldSpriteBundle,
    animTime: Float,
    playerAnchorY: Float,
    playerRoadY: Float,
    viewHeight: Float,
    density: Float
) {
    val relSegFloat = (entry.z - (baseSegmentIndex - 1) * segLength) / segLength
    val segIdxLow = relSegFloat.toInt().coerceIn(0, drawDistance - 1)
    val ptLow = projectedPoints[segIdxLow]
    val ptHigh = projectedPoints[(segIdxLow + 1).coerceAtMost(drawDistance)]
    if (!ptLow.valid || !ptHigh.valid) return

    val frac = (relSegFloat - segIdxLow).coerceIn(0f, 1f)
    val actorCurveOff = lerpFloat(ptLow.curveOffset, ptHigh.curveOffset, frac)
    val elevIdxF = (entry.z / segLength).coerceIn(0f, maxSegLastIdx.toFloat())
    val elevIdx = elevIdxF.toInt().coerceIn(0, maxSegPrevIdx)
    val elevNextIdx = (elevIdx + 1).coerceAtMost(maxSegLastIdx)
    val elevFrac = (elevIdxF - elevIdx).coerceIn(0f, 1f)
    val actorElev = lerpFloat(segments[elevIdx].elevation, segments[elevNextIdx].elevation, elevFrac)
    val actorDz = (entry.z - cameraZ).coerceAtLeast(45f)
    val actorProjScale = (cameraDepth / actorDz).coerceIn(0.008f, 6.0f)
    val roadW = actorProjScale * halfW * roadWidthFactor
    val roadX = halfW + (actorCurveOff - player.x - cameraFocusOffsetX) * roadW
    val roadY = horizonY + actorProjScale * (cameraHeight - (actorElev - baseElev)) * actorElevScaleFactor
    val clipLimit = segClipY[segIdxLow]
    val clipTol = if (relSegFloat < 2.2f) 140f else if (relSegFloat < 3.5f) 24f else 5f

    val distRatio = ((entry.z - player.z) / maxActorDistZ).coerceIn(0f, 1f)
    val distanceAlpha = if (distRatio <= 0.64f) {
        1f
    } else {
        val u = ((1f - distRatio) / 0.36f).coerceIn(0f, 1f)
        u * u * (3f - 2f * u)
    }
    if (distanceAlpha <= 0.02f) return

    val actorSegCurve = lerpFloat(segments[elevIdx].curve, segments[elevNextIdx].curve, elevFrac)
    val car = entry.car
    val op = entry.biker
    val obs = entry.crossing
    if (car != null) {
        if (roadY <= clipLimit + clipTol && roadY >= horizonY - 2f) {
            val dz = (car.z - cameraZ).coerceAtLeast(60f)
            val carScreenX = roadX + (car.x * roadW)
            val carScale = (playerSpriteScale * ((cameraDepth / dz) / carAnchorProjScale))
                .coerceAtMost(playerSpriteScale * 1.38f)
            val carSegIdx = elevIdx
            val midSegIdx = if (car.isOncoming) {
                (carSegIdx - 1).coerceAtLeast(0)
            } else {
                (carSegIdx + 1).coerceAtMost(maxSegLastIdx)
            }
            val aheadSegIdx = if (car.isOncoming) {
                (carSegIdx - 2).coerceAtLeast(0)
            } else {
                (carSegIdx + 2).coerceAtMost(maxSegLastIdx)
            }
            val farSegIdx = if (car.isOncoming) {
                (carSegIdx - 3).coerceAtLeast(0)
            } else {
                (carSegIdx + 3).coerceAtMost(maxSegLastIdx)
            }
            val curveStep0 = lerpFloat(segments[carSegIdx].curve, segments[midSegIdx].curve, elevFrac)
            val curveStep1 = lerpFloat(segments[midSegIdx].curve, segments[aheadSegIdx].curve, elevFrac)
            val curveStep2 = lerpFloat(segments[aheadSegIdx].curve, segments[farSegIdx].curve, elevFrac)
            val lookaheadCurve = curveStep0 * 0.45f + curveStep1 * 0.35f + curveStep2 * 0.20f
            val relativeCameraX = (car.x - player.x).coerceIn(-1.6f, 1.6f)
            val puddles = segments[carSegIdx].puddles
            var inPuddle = false
            if (distRatio < 0.55f) {
                for (pIdx in puddles.indices) {
                    val p = puddles[pIdx]
                    if (abs(car.x - p.offsetX) < p.widthRatio * 0.85f) {
                        inPuddle = true
                        break
                    }
                }
            }
            val aheadRelSeg = (relSegFloat + 1.5f).coerceAtMost(drawDistance.toFloat())
            val aheadSegIdxLow = aheadRelSeg.toInt().coerceIn(0, drawDistance - 1)
            val aheadPtLow = projectedPoints[aheadSegIdxLow]
            val aheadPtHigh = projectedPoints[(aheadSegIdxLow + 1).coerceAtMost(drawDistance)]
            val laneAngleDeg = if (aheadPtLow.valid && aheadPtHigh.valid) {
                val aheadFrac = (aheadRelSeg - aheadSegIdxLow).coerceIn(0f, 1f)
                val aheadCurveOff = lerpFloat(aheadPtLow.curveOffset, aheadPtHigh.curveOffset, aheadFrac)
                val u0 = actorCurveOff + car.x - player.x - cameraFocusOffsetX
                val u1 = aheadCurveOff + car.x - player.x - cameraFocusOffsetX
                val dzStep = (aheadRelSeg - relSegFloat).coerceAtLeast(0.25f) * segLength
                // Road curve tangent drives full banking/turning into bends; lateral camera parallax
                // uses its own calibrated small gain clamped to ±8.5° so straight-road cars stay parallel to their lane.
                val curveSlope = ((u1 - u0) / dzStep) * 88f
                val curveAngleDeg = Math.toDegrees(atan(curveSlope.toDouble())).toFloat()
                val parallaxSlope = (-u0 / dz) * 34f
                val parallaxWeight = (1f - abs(curveAngleDeg) / 42f).coerceIn(0.25f, 1f)
                val parallaxAngleDeg = Math.toDegrees(atan(parallaxSlope.toDouble())).toFloat().coerceIn(-8.5f, 8.5f) * parallaxWeight
                (curveAngleDeg + parallaxAngleDeg).coerceIn(-52f, 52f)
            } else {
                0f
            }
            // Screen-space depression factor: 1 = beside the player (~17.5° camera depression),
            // 0 = at the horizon (~0-4° eye-level). Drives Near<->Far car sheet perspective blend.
            val nextCarSeg = segments.getOrNull((carSegIdx + 1).coerceAtMost(segments.size - 1))
            val hillSlopeBias = if (nextCarSeg != null) {
                -((nextCarSeg.elevation - segments[carSegIdx].elevation) / 95f).coerceIn(-0.35f, 0.35f)
            } else {
                0f
            }
            val perspectiveElevationT = if (perspectiveSpanY > 1f) {
                (((roadY - horizonY) / perspectiveSpanY) + hillSlopeBias).coerceIn(0f, 1f)
            } else {
                1f
            }
            drawDetailedTrafficCar(
                car = car,
                x = carScreenX,
                y = roadY,
                scale = carScale,
                isNight = theme.isNight,
                fogFactor = distRatio,
                fogColor = fogColor,
                sprites = sprites,
                inPuddleSpray = if (inPuddle) 1f else car.inPuddleSpray,
                animTime = animTime,
                distanceAlpha = distanceAlpha,
                vanishingX = horizonVpX,
                horizonY = horizonY,
                roadCurve = actorSegCurve,
                lookaheadCurve = lookaheadCurve,
                relativeCameraX = relativeCameraX,
                laneAngleDeg = laneAngleDeg,
                perspectiveElevationT = perspectiveElevationT
            )
        }
    } else if (op != null) {
        val relZ = op.z - player.z
        val isSlightlyBehindFlank = relZ < 0f
        if (isSlightlyBehindFlank || (roadY <= clipLimit + clipTol && roadY >= horizonY - 2f)) {
            val dz = (op.z - cameraZ).coerceAtLeast(80f)
            val nearFactor = (1f - (abs(relZ) / 230f)).coerceIn(0f, 1f)
            val nearAlign = (1f - (abs(relZ) / 145f)).coerceIn(0f, 1f)

            val opScreenX: Float
            val opScreenY: Float
            val opScale: Float
            val flankAlpha: Float
            if (isSlightlyBehindFlank) {
                val backU = (-relZ / 28f).coerceIn(0f, 1f)
                val sideDir = if (op.x >= player.x) 1f else -1f
                opScreenX = roadX + (op.x * roadW) + sideDir * (backU * 14f * density)
                // Keep overtaken rider parallel slightly aft rather than dropping downward below console
                opScreenY = (playerAnchorY + backU * (7f * density)).coerceAtMost(viewHeight + 4f * density)
                opScale = (bikerSpriteScale * (1f - backU * 0.05f)).coerceAtMost(bikerSpriteScale * 1.05f)
                flankAlpha = 1f
            } else {
                opScreenX = roadX + (op.x * roadW)
                opScreenY = nearRivalScreenY(roadY, playerAnchorY, playerRoadY, nearAlign).coerceAtMost(viewHeight + 8f * density)
                // Match scale to the near-player ground plane so nearby rivals & cars share 1:1 proportions
                val roadPerspScale = bikerSpriteScale * ((cameraDepth / dz) / anchorProjScale)
                val flatNearScale = bikerSpriteScale * (cameraOffsetZ / (cameraOffsetZ + relZ * 0.36f).coerceAtLeast(160f))
                opScale = if (abs(relZ) < 230f) {
                    lerpFloat(roadPerspScale, flatNearScale, nearFactor * 0.85f)
                } else {
                    roadPerspScale
                }.coerceAtMost(bikerSpriteScale * 1.12f)
                flankAlpha = distanceAlpha
            }

            drawDetailedBikerSprite(
                biker = op,
                x = opScreenX,
                y = opScreenY,
                scale = opScale,
                isSelf = false,
                sprites = sprites,
                fogFactor = distRatio,
                fogColor = fogColor,
                distanceAlpha = flankAlpha,
                vanishingX = horizonVpX,
                horizonY = horizonY,
                roadCurve = actorSegCurve,
                isNight = theme.isNight,
                theme = theme
            )

            // Crisp in-world melee range cue & golden weapon-steal windup spark (no HUD clutter)
            if (!op.finished &&
                op.combatAction != com.example.model.CombatAction.WIPEOUT &&
                player.combatAction != com.example.model.CombatAction.WIPEOUT &&
                abs(relZ) < 115f &&
                abs(op.x - player.x) < 0.44f &&
                opScale > 0.35f
            ) {
                val canSteal = op.pendingAttackStrikeDelay > 0f &&
                    op.weapon.damage > player.weapon.damage &&
                    op.z >= player.z
                val sideTowardPlayer = if (op.x >= player.x) -1f else 1f
                val cueX = opScreenX + sideTowardPlayer * 38f * opScale
                val cueY = opScreenY - 108f * opScale
                if (canSteal) {
                    // Golden 4-point spark ring signaling the brief weapon-steal parry window
                    val r = 13f * opScale
                    drawCircle(
                        color = Color(0xFFFFD600).copy(alpha = 0.88f * flankAlpha),
                        radius = r,
                        center = Offset(cueX, cueY),
                        style = Stroke(width = 2.4f * opScale)
                    )
                    drawLine(
                        color = Color(0xFFFFF59D).copy(alpha = 0.95f * flankAlpha),
                        start = Offset(cueX - r * 1.35f, cueY),
                        end = Offset(cueX + r * 1.35f, cueY),
                        strokeWidth = 2.2f * opScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFFF59D).copy(alpha = 0.95f * flankAlpha),
                        start = Offset(cueX, cueY - r * 1.35f),
                        end = Offset(cueX, cueY + r * 1.35f),
                        strokeWidth = 2.2f * opScale,
                        cap = StrokeCap.Round
                    )
                } else {
                    // Subtle high-contrast strike-range chevron pointing toward the rival
                    val ch = 7.5f * opScale
                    val tipX = cueX - sideTowardPlayer * ch
                    val baseX = cueX + sideTowardPlayer * ch * 0.4f
                    val col = if (op.isPolice) Color(0xFFFF5252) else Color(0xFFFFAB00)
                    drawLine(
                        color = col.copy(alpha = 0.82f * flankAlpha),
                        start = Offset(baseX, cueY - ch),
                        end = Offset(tipX, cueY),
                        strokeWidth = 2.4f * opScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = col.copy(alpha = 0.82f * flankAlpha),
                        start = Offset(baseX, cueY + ch),
                        end = Offset(tipX, cueY),
                        strokeWidth = 2.4f * opScale,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    } else if (obs != null) {
        if (roadY <= clipLimit + clipTol && roadY >= horizonY - 2f) {
            val crossSheet = if (obs.type == CrossingObstacleType.DEER) sprites.deerCrossSheet else sprites.pedestrianCrossSheet
            val hitSheet = if (obs.type == CrossingObstacleType.DEER) sprites.deerHitSheet else sprites.pedestrianHitSheet
            val activeSheet = if (obs.hit && hitSheet != null) hitSheet else crossSheet
            if (activeSheet != null && activeSheet.frameWidth > 0 && activeSheet.frameHeight > 0) {
                val usingDedicatedHitSheet = obs.hit && hitSheet != null
                val frame = if (usingDedicatedHitSheet) {
                    when {
                        obs.hitElapsed < 0.11f -> 0
                        obs.flingHeight > 0.16f || (obs.flingVelY > 0.20f && obs.bounceCount == 0) -> 1
                        obs.flingHeight > 0.01f || obs.hitElapsed < 0.40f -> 2
                        else -> 3
                    }.coerceIn(0, activeSheet.frameCount - 1)
                } else {
                    ((obs.animPhase.toInt() % activeSheet.frameCount) + activeSheet.frameCount) % activeSheet.frameCount
                }

                val dstH = crossingSpriteHeight(playerSpriteScale, actorProjScale, anchorProjScale)
                    .toInt()
                    .coerceAtLeast(1)
                val dstW = (dstH * (activeSheet.frameWidth.toFloat() / activeSheet.frameHeight.toFloat()))
                    .toInt()
                    .coerceAtLeast(1)
                val margins = activeSheet.frameBottomMarginNorm
                val marginNorm = if (margins != null && frame in margins.indices) margins[frame] else 0.04f
                val groundPinY = dstH * marginNorm

                val flingLiftPx = obs.flingHeight * dstH
                val screenX = roadX + (obs.x + obs.flingOffsetX) * roadW

                // Altitude-scaled soft 2-tier radial ground shadow pinned strictly at (screenX, roadY)
                val heightRatio = (obs.flingHeight / 1.4f).coerceIn(0f, 1f)
                val shadowShrink = (1f - heightRatio * 0.42f).coerceIn(0.42f, 1f)
                val widthStretch = if (obs.hit && frame >= 2) 1.28f else 1.0f
                val shadowRx = (dstW * 0.30f * shadowShrink * widthStretch).coerceAtLeast(2.5f)
                val shadowRy = (dstH * 0.065f * shadowShrink).coerceAtLeast(1.5f)
                val shadowA = (0.52f * (1f - heightRatio * 0.48f) * distanceAlpha).coerceIn(0.06f, 0.56f)
                val shadowCx = screenX - dstW * 0.04f * (1f + heightRatio)
                drawOval(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF040608).copy(alpha = shadowA),
                            0.58f to Color(0xFF040608).copy(alpha = shadowA * 0.42f),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(shadowCx, roadY),
                        radius = shadowRx
                    ),
                    topLeft = Offset(shadowCx - shadowRx, roadY - shadowRy),
                    size = Size(shadowRx * 2f, shadowRy * 2f)
                )

                // Impact & bounce asphalt dust burst when struck by any vehicle
                if (obs.hit && distRatio < 0.72f) {
                    val bounceAge = if (obs.lastBounceTime > 0f) (obs.hitElapsed - obs.lastBounceTime) else obs.hitElapsed
                    if (bounceAge in 0f..0.42f) {
                        val u = (bounceAge / 0.42f).coerceIn(0f, 1f)
                        val puffA = ((1f - u) * 0.46f * distanceAlpha).coerceIn(0f, 0.48f)
                        val puffBaseR = (dstH * 0.09f).coerceIn(2f, 22f)
                        for (k in -1..1) {
                            val px = screenX + k * (puffBaseR * (1.2f + u * 1.9f))
                            val py = roadY - puffBaseR * (0.4f + u * 1.5f)
                            drawCircle(
                                color = Color(0xFFD7CCC8).copy(alpha = puffA * (1f - abs(k) * 0.22f)),
                                radius = puffBaseR * (0.75f + u * 0.9f),
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Facing & physics tumble angle: dedicated downed frame (F3) rests flat without 90° double-rotation
                val facingDir = if (obs.hit) obs.hitDirX else obs.dirX
                val rotDeg = when {
                    !obs.hit -> 0f
                    usingDedicatedHitSheet -> if (frame == 3) 0f else obs.tumbleDeg.coerceIn(-46f, 46f)
                    else -> facingDir * 90f * obs.fallProgress
                }
                withTransform({
                    translate(left = screenX, top = roadY - flingLiftPx + groundPinY)
                    if (rotDeg != 0f) rotate(degrees = rotDeg, pivot = Offset(0f, -dstH * 0.45f))
                    if (facingDir < 0f) scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                }) {
                    drawImage(
                        image = activeSheet.bitmap,
                        srcOffset = IntOffset(frame * activeSheet.frameWidth, 0),
                        srcSize = IntSize(activeSheet.frameWidth, activeSheet.frameHeight),
                        dstOffset = IntOffset(-dstW / 2, -dstH),
                        dstSize = IntSize(dstW, dstH),
                        alpha = distanceAlpha,
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
        }
    }
}
