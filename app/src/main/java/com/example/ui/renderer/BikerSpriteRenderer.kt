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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.Biker
import com.example.model.CombatAction
import com.example.model.CrashType
import com.example.model.HitReactionType
import com.example.model.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

private const val RAGDOLL_DEG_TO_RAD = (Math.PI / 180.0).toFloat()

private enum class BikerPose {
    STAND,
    FOOT_LIFT,
    BASE,
    LEAN,
    DEEP_LEAN,
    PUNCH_MID,
    PUNCH,
    KICK_MID,
    KICK
}

private data class CombatMotionState(
    val pose: BikerPose,
    val flipX: Boolean,
    val extraTiltDeg: Float,
    val extraShiftX: Float,
    val scaleMultiplier: Float
)

private val scratchTireClipPath = Path()
private val scratchTreadPath = Path()
private val scratchTrailPath = Path()
private val scratchChainPath = Path()
private val scratchMirrorPath = Path()
private val tireBlurLanes = floatArrayOf(-0.62f, -0.22f, 0.22f, 0.62f)

/**
 * Renders an HD pre-rendered superbike & rider sprite with directional pose switching
 * (upright, cornering lean left/right, multi-beat wind-up/strike/retract punch & kick),
 * dynamic asphalt contact shadow, suspension bounce, wet puddle spray, exhaust nitro plumes,
 * atmospheric horizon fog fade, and weapon/impact overlays.
 */
fun DrawScope.drawDetailedBikerSprite(
    biker: Biker,
    x: Float,
    y: Float,
    scale: Float,
    isSelf: Boolean,
    sprites: WorldSpriteBundle? = null,
    fogFactor: Float = 0f,
    fogColor: Color = Color(0xFF9EB4CE),
    distanceAlpha: Float = 1f,
    vanishingX: Float = x,
    horizonY: Float = 0f,
    roadCurve: Float = 0f,
    isNight: Boolean = false
) {
    if (distanceAlpha <= 0.02f || scale < 0.016f) return
    val s = scale.coerceIn(0.014f, 3.0f)
    if (166f * s < 2.5f) return

    if (biker.combatAction == CombatAction.WIPEOUT) {
        drawDetailedWipeout(x, y, s, biker, isSelf, sprites, fogFactor, fogColor, distanceAlpha)
        return
    }

    val remountAlpha = if (biker.combatAction == CombatAction.REMOUNTING) {
        if (((biker.combatTimer * 10f).toInt() % 2) == 0) 0.82f else 1f
    } else 1f

    val motion = resolveCombatAndLeanMotion(biker, s)
    val pose = motion.pose
    val flipX = motion.flipX

    val bounceY = biker.suspensionBounce * s * (if (isSelf) 0.9f else 0.65f)
    val staggerExtraDeg = when {
        biker.combatAction == CombatAction.HIT_STAGGER && biker.hitReactionType == HitReactionType.PUNCH_HEAD -> {
            biker.hitReactionDir * 4.5f
        }
        biker.combatAction == CombatAction.HIT_STAGGER && biker.hitReactionType == HitReactionType.KICK_SHOVE -> {
            biker.staggerDir * 24f
        }
        biker.combatAction == CombatAction.HIT_STAGGER -> biker.staggerDir * 16f
        biker.bumpWobbleTimer > 0f -> {
            val wobbleFade = (biker.bumpWobbleTimer / 0.44f).coerceIn(0f, 1f)
            sin(biker.bumpWobbleTimer * 26f) * 14f * wobbleFade + biker.staggerDir * 10f
        }
        biker.rubTimer > 0f -> sin(biker.rubTimer * 74f) * 2.1f
        else -> 0f
    }

    val slipJitterDeg = if (biker.offRoadSlipRisk > 0.18f) {
        sin(biker.wheelPhase * 7.5f) * 5.8f * biker.offRoadSlipRisk
    } else 0f

    // When using the pre-leaned sprite pose, apply subtle additional dynamic bank so it doesn't double-tilt
    val baseTiltDeg = when (pose) {
        BikerPose.STAND, BikerPose.FOOT_LIFT -> {
            (biker.lean * 6f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-18f, 18f)
        }
        BikerPose.LEAN -> {
            val excessLean = biker.lean - sign(biker.lean) * 0.24f
            (excessLean * 9f + staggerExtraDeg + slipJitterDeg).coerceIn(-22f, 22f)
        }
        BikerPose.DEEP_LEAN -> {
            val extraDeep = (abs(biker.lean) - 0.68f).coerceAtLeast(0f) * sign(biker.lean) * 6.5f
            (extraDeep + staggerExtraDeg + slipJitterDeg).coerceIn(-18f, 18f)
        }
        BikerPose.PUNCH_MID, BikerPose.PUNCH, BikerPose.KICK_MID, BikerPose.KICK -> {
            (biker.lean * 5f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-22f, 22f)
        }
        BikerPose.BASE -> (biker.lean * 15f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-30f, 30f)
    }

    val slipShakeX = if (biker.offRoadSlipRisk > 0.18f) {
        sin(biker.wheelPhase * 11f) * 2.4f * biker.offRoadSlipRisk * s
    } else 0f
    val rubShakeX = if (biker.rubTimer > 0f && biker.combatAction != CombatAction.HIT_STAGGER) {
        sin(biker.rubTimer * 85f) * 1.15f * s
    } else 0f
    val renderX = x + motion.extraShiftX + slipShakeX + rubShakeX
    val renderS = s * motion.scaleMultiplier
    val isFarDistant = !isSelf && s < 0.42f
    val isHorizonTiny = !isSelf && s < 0.18f
    val effectiveAlpha = (remountAlpha * distanceAlpha).coerceIn(0f, 1f)

    // 1. Dynamic grounded contact shadow on asphalt falling uniformly leftward from upper-right sun
    val leanShadowExtend = abs(biker.lean) * 5.5f + abs(staggerExtraDeg) * 0.16f
    val shadowShift = -(14f + leanShadowExtend) * s
    if (isFarDistant) {
        drawOval(
            color = Color(0x88000000).copy(alpha = 0.52f * effectiveAlpha),
            topLeft = Offset(renderX - 42f * s + shadowShift, y - 8f * s),
            size = Size(84f * s, 18f * s)
        )
    } else {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xC8000000), Color(0x66000000), Color.Transparent),
                center = Offset(renderX + shadowShift, y + 1f * s),
                radius = 52f * s
            ),
            topLeft = Offset(renderX - 50f * s + shadowShift, y - 11f * s),
            size = Size(100f * s, 24f * s),
            alpha = effectiveAlpha
        )

        // Extra grounded boot contact shadow under the planted left boot at 0 KM/H standstill
        if (pose == BikerPose.STAND || (pose == BikerPose.FOOT_LIFT && biker.leftFootPlant > 0.45f)) {
            val bootShadowAlpha = (biker.leftFootPlant * 0.85f).coerceIn(0f, 0.85f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = bootShadowAlpha),
                        Color.Black.copy(alpha = bootShadowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(renderX - 24f * s, y - 1f * s),
                    radius = 18f * s
                ),
                topLeft = Offset(renderX - 38f * s, y - 6f * s),
                size = Size(28f * s, 11f * s)
            )
        }

        // 1.4 Off-road gravel/grass slip dust & plant debris kick-up when sliding on grass or small plants
        if (biker.offRoadSlipRisk > 0.16f && biker.speed > 24f) {
            drawOffRoadSlipDust(x = renderX, y = y, s = s, biker = biker)
        }

        // 1.45 Sharp-cornering rear tire scrub streak & friction wisps when holding deep lean
        if (pose == BikerPose.DEEP_LEAN && biker.speed > 45f) {
            drawDeepCorneringTireFx(x = renderX, y = y, s = s, biker = biker)
        }

        // 1.5 Low-speed launch tire friction smoke wisps when throttling from standstill / slow speed
        if (biker.isAccelerating && biker.speed in 3f..135f) {
            drawLaunchTireSmoke(x = renderX, y = y, s = s, biker = biker)
        }

        // 2. Wet puddle water spray fan behind rear tire
        if (biker.inPuddleSpray > 0.05f) {
            val sprayAlpha = (biker.inPuddleSpray * 0.72f).coerceIn(0f, 0.75f)
            for (i in -3..3) {
                val dx = i * 8f * s + sin(biker.wheelPhase + i * 1.3f) * 3.5f * s
                val dy = -11f * s - abs(i) * 4.5f * s - (biker.wheelPhase % 1f) * 12f * s
                drawCircle(
                    color = Color(0xFFE3F2FD).copy(alpha = sprayAlpha * (1f - abs(i) * 0.14f)),
                    radius = (4.2f - abs(i) * 0.45f) * s,
                    center = Offset(renderX + dx, y + dy)
                )
            }
        }
    }

    // 3. Pose Sprite + Exhaust + Dynamic Combat/Weapon FX (skip heavy perspective matrix for tiny horizon specks)
    val perspMatrix = if (!isHorizonTiny && horizonY > 0f && y > horizonY + 8f) {
        buildHorizonPerspectiveMatrix(
            screenX = renderX,
            groundY = y + bounceY,
            vanishingX = vanishingX,
            horizonY = horizonY,
            spriteW = 166f * renderS * 0.62f,
            spriteH = 166f * renderS,
            depthFactor = if (isSelf) 0.085f else 0.115f,
            curveTangent = roadCurve,
            yawHint = biker.lean * 0.18f,
            topTaper = 0.95f
        )
    } else null

    withTransform({
        translate(left = renderX, top = y + bounceY)
        if (perspMatrix != null) {
            transform(perspMatrix)
        }
        rotate(degrees = baseTiltDeg, pivot = Offset.Zero)
        if (flipX) {
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
        }
    }) {
        if (sprites != null) {
            drawHdSpriteBiker(
                biker = biker,
                pose = pose,
                s = renderS,
                isSelf = isSelf,
                flipX = flipX,
                isNight = isNight,
                sprites = sprites,
                spriteAlpha = effectiveAlpha,
                fogFactor = fogFactor,
                fogColor = fogColor,
                isFarDistant = isFarDistant
            )
            if (!isFarDistant || biker.combatAction != CombatAction.NONE) {
                drawCombatActionFx(biker, pose, renderS)
            }
        } else {
            drawFallbackVectorBiker(biker, renderS, isSelf, effectiveAlpha)
        }
    }

    // 4. Stagger friction sparks when kicked sideways or rear-ended
    if (!isFarDistant && biker.combatAction == CombatAction.HIT_STAGGER &&
        biker.hitReactionType == HitReactionType.KICK_SHOVE && abs(staggerExtraDeg) > 10f
    ) {
        val sparkSide = if (staggerExtraDeg > 0) 1f else -1f
        val sparkX = renderX + sparkSide * 34f * s
        val sparkY = y - 6f * s
        for (k in 0..4) {
            val ang = (k - 2) * 0.35f
            drawLine(
                color = if (k % 2 == 0) Color(0xFFFFF59D) else Color(0xFFFF6D00),
                start = Offset(sparkX, sparkY),
                end = Offset(sparkX + sparkSide * (12f + k * 3.5f) * s, sparkY - (7f + ang * 12f) * s),
                strokeWidth = 2.2f * s,
                cap = StrokeCap.Round
            )
        }
    }

    // 4.5 Side-by-side fairing rubbing sparks at touching flank without pushing bikes apart
    if (!isFarDistant && biker.rubTimer > 0.01f && abs(biker.rubSide) > 0.5f && biker.speed > 20f) {
        val flankX = renderX + biker.rubSide * 22f * s
        val phase = (biker.wheelPhase * 1.9f + biker.rubTimer * 40f)
        for (k in 0..2) {
            val sparkOffY = (-52f + k * 8f) * s
            val flicker = sin(phase + k * 2.1f)
            if (flicker > -0.25f) {
                drawLine(
                    color = if (k == 1) Color(0xFFFFFFFF) else Color(0xFFFFD54F),
                    start = Offset(flankX, y + sparkOffY),
                    end = Offset(flankX + biker.rubSide * (5f + k * 2.5f) * s, y + sparkOffY - (4f + flicker * 4f) * s),
                    strokeWidth = 1.8f * s,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * 5-beat smooth melee animation timeline:
 * [0.00..0.21] Wind-up/chamber frame + anticipation counter-tilt
 * [0.21..0.70] Snap full extension + forward strike lean & lunge
 * [0.70..0.90] Mid-retract chamber fold-back
 * [0.90..1.00] Smooth settle back to neutral stance
 */
private fun resolveCombatAndLeanMotion(biker: Biker, s: Float): CombatMotionState {
    if (biker.finished && !biker.isPolice) {
        val t = biker.finishAnimTimer
        val effectiveRank = if (biker.finishRank > 0) biker.finishRank else biker.rank
        val (tiltDeg, shiftX, scaleMul) = when (effectiveRank) {
            1 -> Triple(sin(t * 6.2f) * 3.8f, sin(t * 6.2f) * 2.5f * s, 1.022f)
            2 -> Triple(-2.4f + sin(t * 5.2f) * 2.4f, -1.2f * s, 1.010f)
            3 -> Triple(sin(t * 6.5f) * 1.6f, 0f, 1.005f)
            else -> Triple(sin(t * 8.2f) * 2.2f, 0f, 0.975f)
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = tiltDeg,
            extraShiftX = shiftX,
            scaleMultiplier = scaleMul
        )
    }

    val activeCombat = biker.combatAction != CombatAction.NONE &&
        biker.combatAction != CombatAction.REMOUNTING &&
        biker.combatAction != CombatAction.WIPEOUT &&
        biker.combatAction != CombatAction.HIT_STAGGER &&
        biker.combatTimer > 0.01f

    if (activeCombat) {
        val progress = if (biker.combatDuration > 0f) {
            (1f - (biker.combatTimer / biker.combatDuration)).coerceIn(0f, 1f)
        } else 0.5f

        val isKick = biker.combatAction == CombatAction.KICK_LEFT || biker.combatAction == CombatAction.KICK_RIGHT
        val flipX = when (biker.combatAction) {
            CombatAction.PUNCH_LEFT, CombatAction.KICK_LEFT -> true
            CombatAction.PUNCH_RIGHT, CombatAction.KICK_RIGHT -> false
            CombatAction.WEAPON_ATTACK -> biker.lean < -0.25f
            else -> false
        }
        val attackDir = if (flipX) -1f else 1f

        val pose = when {
            progress < 0.21f -> if (isKick) BikerPose.KICK_MID else BikerPose.PUNCH_MID
            progress < 0.70f -> if (isKick) BikerPose.KICK else BikerPose.PUNCH
            progress < 0.90f -> if (isKick) BikerPose.KICK_MID else BikerPose.PUNCH_MID
            else -> BikerPose.BASE
        }

        val (tiltDeg, shiftX, scaleMul) = when {
            progress < 0.21f -> {
                val u = sin((progress / 0.21f) * Math.PI * 0.5).toFloat()
                Triple(-attackDir * 5.2f * u, -attackDir * 3.2f * s * u, 1f - 0.018f * u)
            }
            progress < 0.70f -> {
                val u = ((progress - 0.21f) / 0.49f).coerceIn(0f, 1f)
                // Fast snap peak near u=0.25 then smooth deceleration
                val snapCurve = sin((u.coerceAtMost(0.25f) / 0.25f) * Math.PI * 0.5).toFloat() *
                    (1f - ((u - 0.25f).coerceAtLeast(0f) / 0.75f) * 0.45f)
                Triple(attackDir * 7.2f * snapCurve, attackDir * 5.5f * s * snapCurve, 1f + 0.036f * snapCurve)
            }
            progress < 0.90f -> {
                val u = 1f - ((progress - 0.70f) / 0.20f).coerceIn(0f, 1f)
                Triple(attackDir * 3.4f * u, attackDir * 2.2f * s * u, 1f + 0.012f * u)
            }
            else -> {
                val u = 1f - ((progress - 0.90f) / 0.10f).coerceIn(0f, 1f)
                Triple(attackDir * 1.1f * u, 0f, 1f)
            }
        }

        return CombatMotionState(
            pose = pose,
            flipX = flipX,
            extraTiltDeg = tiltDeg,
            extraShiftX = shiftX,
            scaleMultiplier = scaleMul
        )
    }

    if (biker.combatAction == CombatAction.REMOUNTING && biker.combatTimer > 0.01f) {
        val remountDur = biker.combatDuration.coerceAtLeast(0.1f)
        val remountProgress = (1f - (biker.combatTimer / remountDur)).coerceIn(0f, 1f)
        val remountPose = when {
            remountProgress < 0.35f -> BikerPose.STAND
            remountProgress < 0.72f -> BikerPose.FOOT_LIFT
            else -> BikerPose.BASE
        }
        val tiltDecay = 1f - (remountProgress / 0.72f).coerceIn(0f, 1f)
        return CombatMotionState(
            pose = remountPose,
            flipX = false,
            extraTiltDeg = -2.4f * tiltDecay,
            extraShiftX = 0f,
            scaleMultiplier = 1f
        )
    }

    if (biker.leftFootPlant >= 0.58f) {
        return CombatMotionState(
            pose = BikerPose.STAND,
            flipX = false,
            extraTiltDeg = -biker.leftFootPlant * 2.4f,
            extraShiftX = 0f,
            scaleMultiplier = 1f
        )
    }
    if (biker.leftFootPlant >= 0.10f) {
        return CombatMotionState(
            pose = BikerPose.FOOT_LIFT,
            flipX = false,
            extraTiltDeg = -biker.leftFootPlant * 2.4f,
            extraShiftX = 0f,
            scaleMultiplier = 1f
        )
    }

    if (biker.deepLean >= 0.45f && abs(biker.lean) > 0.35f) {
        val turningLeft = biker.lean < 0f
        val leanDir = if (turningLeft) -1f else 1f
        return CombatMotionState(
            pose = BikerPose.DEEP_LEAN,
            flipX = turningLeft,
            extraTiltDeg = 0f,
            extraShiftX = leanDir * 4.5f * s * biker.deepLean,
            scaleMultiplier = 1f + 0.015f * biker.deepLean
        )
    }

    val leanPose = when {
        biker.lean > 0.24f -> BikerPose.LEAN to false
        biker.lean < -0.24f -> BikerPose.LEAN to true
        else -> BikerPose.BASE to false
    }
    return CombatMotionState(
        pose = leanPose.first,
        flipX = leanPose.second,
        extraTiltDeg = 0f,
        extraShiftX = 0f,
        scaleMultiplier = 1f
    )
}

private fun DrawScope.drawHdSpriteBiker(
    biker: Biker,
    pose: BikerPose,
    s: Float,
    isSelf: Boolean,
    flipX: Boolean,
    isNight: Boolean,
    sprites: WorldSpriteBundle,
    spriteAlpha: Float = 1f,
    fogFactor: Float = 0f,
    fogColor: Color = Color(0xFF9EB4CE),
    isFarDistant: Boolean = false
) {
    val bmp: ImageBitmap
    val baseTint: Color?

    when {
        biker.isPolice -> {
            bmp = when (pose) {
                BikerPose.STAND -> sprites.rivalStand
                BikerPose.FOOT_LIFT -> if (biker.combatAction == CombatAction.REMOUNTING) {
                    val remountProg = 1f - (biker.combatTimer / biker.combatDuration.coerceAtLeast(0.1f))
                    if (remountProg < 0.54f) sprites.rivalStand else sprites.policeBike
                } else if (biker.leftFootPlant > 0.35f) sprites.rivalStand else sprites.policeBike
                BikerPose.BASE -> sprites.policeBike
                BikerPose.LEAN, BikerPose.DEEP_LEAN -> sprites.rivalLean
                BikerPose.PUNCH_MID -> sprites.rivalPunchMid
                BikerPose.PUNCH -> sprites.rivalPunch
                BikerPose.KICK_MID -> sprites.rivalKickMid
                BikerPose.KICK -> sprites.rivalKick
            }
            baseTint = if (pose == BikerPose.BASE) null else Color(0xFF9EB4E0)
        }
        isSelf -> {
            bmp = when (pose) {
                BikerPose.STAND -> sprites.playerStand
                BikerPose.FOOT_LIFT -> sprites.playerFootLift
                BikerPose.BASE -> sprites.playerBike
                BikerPose.LEAN -> sprites.playerLean
                BikerPose.DEEP_LEAN -> sprites.playerDeepLean
                BikerPose.PUNCH_MID -> sprites.playerPunchMid
                BikerPose.PUNCH -> sprites.playerPunch
                BikerPose.KICK_MID -> sprites.playerKickMid
                BikerPose.KICK -> sprites.playerKick
            }
            baseTint = if (biker.bikeColor != 0xFFD62828L) {
                lerpColor(Color.White, Color(biker.bikeColor), 0.30f)
            } else {
                null
            }
        }
        else -> {
            bmp = when (pose) {
                BikerPose.STAND -> sprites.rivalStand
                BikerPose.FOOT_LIFT -> if (biker.combatAction == CombatAction.REMOUNTING) {
                    val remountProg = 1f - (biker.combatTimer / biker.combatDuration.coerceAtLeast(0.1f))
                    if (remountProg < 0.54f) sprites.rivalStand else sprites.rivalBike
                } else if (biker.leftFootPlant > 0.35f) sprites.rivalStand else sprites.rivalBike
                BikerPose.BASE -> sprites.rivalBike
                BikerPose.LEAN, BikerPose.DEEP_LEAN -> sprites.rivalLean
                BikerPose.PUNCH_MID -> sprites.rivalPunchMid
                BikerPose.PUNCH -> sprites.rivalPunch
                BikerPose.KICK_MID -> sprites.rivalKickMid
                BikerPose.KICK -> sprites.rivalKick
            }
            baseTint = lerpColor(Color.White, Color(biker.bikeColor), 0.72f)
        }
    }

    val fogBlend = (fogFactor * 0.56f).coerceIn(0f, 0.65f)
    val colorFilter = when {
        fogBlend > 0.04f -> {
            val mixedTint = lerpColor(baseTint ?: Color.White, fogColor, fogBlend)
            ColorFilter.tint(mixedTint, BlendMode.Modulate)
        }
        baseTint != null -> ColorFilter.tint(baseTint, BlendMode.Modulate)
        else -> null
    }

    val targetH = if (isSelf && pose == BikerPose.DEEP_LEAN) 150f * s else 166f * s
    val aspect = bmp.width.toFloat() / bmp.height.toFloat()
    val targetW = targetH * aspect

    val dstW = targetW.roundToInt().coerceAtLeast(1)
    val dstH = targetH.roundToInt().coerceAtLeast(1)

    // Nitro Exhaust Flame Plumes behind muffler (strictly active when Nitro boost is firing)
    if (!isFarDistant && biker.isNitroActive) {
        val flameH = 40f * s
        val outerColor = Color(0xFF2979FF)
        val innerColor = Color(0xFF80D8FF)
        val mufflerX = if (pose == BikerPose.LEAN || pose == BikerPose.DEEP_LEAN) 26f * s else 20f * s
        val mufflerY = -36f * s
        drawOval(
            color = outerColor.copy(alpha = 0.88f * spriteAlpha),
            topLeft = Offset(mufflerX - 6.5f * s, mufflerY),
            size = Size(13f * s, flameH)
        )
        drawOval(
            color = innerColor.copy(alpha = spriteAlpha),
            topLeft = Offset(mufflerX - 3.2f * s, mufflerY + 2f * s),
            size = Size(6.4f * s, flameH * 0.62f)
        )
    }

    // rivalLean artwork natively leans left, whereas playerLean/playerDeepLean lean right.
    // Mirror rivalLean locally for both rival racers and police units so left/right turns match motion.
    val mirrorLeanAsset = !isSelf && (pose == BikerPose.LEAN || pose == BikerPose.DEEP_LEAN)
    val effectiveFlipX = flipX xor mirrorLeanAsset
    val sunLocalSign = if (effectiveFlipX) -1f else 1f
    val relightHighlight = if (effectiveFlipX) 0.24f else 0.14f
    val relightShadow = if (effectiveFlipX) 0.28f else 0.16f

    val useFinishExpression = biker.finished && !biker.isPolice && pose == BikerPose.BASE
    val effectiveFinishRank = if (biker.finishRank > 0) biker.finishRank else biker.rank
    val useHeadSnap = !useFinishExpression &&
        !isFarDistant &&
        !mirrorLeanAsset &&
        biker.hitReactionTimer > 0f &&
        (biker.hitReactionType == HitReactionType.PUNCH_HEAD || biker.hitReactionType == HitReactionType.WEAPON_SMACK) &&
        (pose == BikerPose.BASE || pose == BikerPose.STAND || pose == BikerPose.FOOT_LIFT)

    // Draw the pose PNG sprite anchored cleanly at rear tire contact patch (0, 0) with fixed top-right sun relighting
    if ((useFinishExpression && !isFarDistant) || useHeadSnap) {
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val maskSave = nc.saveLayer(-54f * s, -178f * s, 54f * s, 6f * s, null)
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = spriteAlpha,
                colorFilter = colorFilter,
                sunLocalSign = sunLocalSign,
                isNight = isNight,
                enableRelight = true,
                highlightStrength = relightHighlight,
                shadowStrength = relightShadow
            )
            if (useFinishExpression) {
                // Erase only the resting outer forearm(s) off the handlebars for the arm(s) lifted in celebration/disappointment
                val eraseStroke = 10.2f * s
                if (effectiveFinishRank == 1 || effectiveFinishRank >= 4) {
                    scratchChainPath.rewind()
                    scratchChainPath.moveTo(-24.5f * s, -120f * s)
                    scratchChainPath.lineTo(-29.5f * s, -104f * s)
                    scratchChainPath.lineTo(-26.5f * s, -92f * s)
                    drawPath(
                        path = scratchChainPath,
                        color = Color.Black,
                        style = Stroke(width = eraseStroke, cap = StrokeCap.Round),
                        blendMode = BlendMode.DstOut
                    )
                }
                if (effectiveFinishRank in 1..3) {
                    scratchChainPath.rewind()
                    scratchChainPath.moveTo(24.5f * s, -120f * s)
                    scratchChainPath.lineTo(29.5f * s, -104f * s)
                    scratchChainPath.lineTo(26.5f * s, -92f * s)
                    drawPath(
                        path = scratchChainPath,
                        color = Color.Black,
                        style = Stroke(width = eraseStroke, cap = StrokeCap.Round),
                        blendMode = BlendMode.DstOut
                    )
                }
            }
            if (useHeadSnap) {
                // Erase static upright helmet so recoiled head-snap helmet animates cleanly off the shoulders
                drawCircle(
                    color = Color.Black,
                    radius = 15.5f * s,
                    center = Offset(0f, -148.5f * s),
                    blendMode = BlendMode.DstOut
                )
            }
            nc.restoreToCount(maskSave)
        }
    } else if (mirrorLeanAsset) {
        withTransform({
            scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawDirectionalLitSprite(
                image = bmp,
                dstW = dstW,
                dstH = dstH,
                alpha = spriteAlpha,
                colorFilter = colorFilter,
                sunLocalSign = sunLocalSign,
                isNight = isNight,
                enableRelight = !isFarDistant,
                highlightStrength = relightHighlight,
                shadowStrength = relightShadow
            )
        }
    } else {
        drawDirectionalLitSprite(
            image = bmp,
            dstW = dstW,
            dstH = dstH,
            alpha = spriteAlpha,
            colorFilter = colorFilter,
            sunLocalSign = sunLocalSign,
            isNight = isNight,
            enableRelight = !isFarDistant,
            highlightStrength = relightHighlight,
            shadowStrength = relightShadow
        )
    }

    // Speed-synced rolling rear tire tread grooves + rotational motion blur (only when close enough to discern)
    if (!isFarDistant && biker.speed > 0.8f) {
        drawSpinningRearTireOverlay(biker = biker, pose = pose, s = s)
    }

    if (useHeadSnap) {
        drawPunchHeadSnapOverlay(
            biker = biker,
            s = s,
            spriteAlpha = spriteAlpha,
            fogBlend = fogBlend,
            fogColor = fogColor
        )
    }

    if (useFinishExpression && !isFarDistant) {
        drawFinishExpressionOverlay(
            biker = biker,
            finishRank = effectiveFinishRank,
            s = s,
            spriteAlpha = spriteAlpha,
            fogBlend = fogBlend,
            fogColor = fogColor
        )
    }

    // Flashing red/blue siren bloom on Police bike rear poles
    if (biker.isPolice) {
        val blink = (System.currentTimeMillis() / 140) % 2 == 0L
        val leftCol = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
        val rightCol = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
        if (isFarDistant) {
            drawCircle(leftCol.copy(alpha = 0.48f * spriteAlpha), 14f * s, Offset(-16f * s, -122f * s))
            drawCircle(rightCol.copy(alpha = 0.48f * spriteAlpha), 14f * s, Offset(16f * s, -122f * s))
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(leftCol.copy(alpha = 0.65f * spriteAlpha), Color.Transparent),
                    center = Offset(-16f * s, -122f * s),
                    radius = 20f * s
                ),
                radius = 20f * s,
                center = Offset(-16f * s, -122f * s)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(rightCol.copy(alpha = 0.65f * spriteAlpha), Color.Transparent),
                    center = Offset(16f * s, -122f * s),
                    radius = 20f * s
                ),
                radius = 20f * s,
                center = Offset(16f * s, -122f * s)
            )
        }
    }

    // Brake light & tail light bloom
    if (biker.isBraking && biker.combatAction != CombatAction.WIPEOUT) {
        if (isFarDistant) {
            drawCircle(
                color = Color(0xFFFF1744).copy(alpha = 0.78f * spriteAlpha),
                radius = 12f * s,
                center = Offset(0f, -92f * s)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xDDFF1744).copy(alpha = 0.85f * spriteAlpha), Color.Transparent),
                    center = Offset(0f, -92f * s),
                    radius = 24f * s
                ),
                radius = 24f * s,
                center = Offset(0f, -92f * s)
            )
            drawCircle(
                color = Color(0xFFFF7A7A).copy(alpha = 0.92f * spriteAlpha),
                radius = 4.5f * s,
                center = Offset(0f, -92f * s)
            )
        }
    } else if (isSelf && biker.speed > 5f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44FF1744), Color.Transparent),
                center = Offset(0f, -92f * s),
                radius = 16f * s
            ),
            radius = 16f * s,
            center = Offset(0f, -92f * s)
        )
    }
}

private fun DrawScope.drawFinishExpressionOverlay(
    biker: Biker,
    finishRank: Int,
    s: Float,
    spriteAlpha: Float,
    fogBlend: Float,
    fogColor: Color
) {
    val t = biker.finishAnimTimer
    val baseSuit = if (biker.isPlayer) Color(biker.suitColor) else lerpColor(Color.White, Color(biker.bikeColor), 0.55f)
    val baseAccent = Color(biker.suitAccentColor)
    val baseHelmet = Color(biker.helmetColor)
    val suitCol = lerpColor(baseSuit, fogColor, fogBlend).copy(alpha = spriteAlpha)
    val accentCol = lerpColor(baseAccent, fogColor, fogBlend).copy(alpha = spriteAlpha)
    val gloveCol = lerpColor(Color(0xFF1A1D22), fogColor, fogBlend).copy(alpha = spriteAlpha)
    val armorCol = lerpColor(Color(0xFF2B2F36), fogColor, fogBlend).copy(alpha = spriteAlpha)
    val helmetTint = lerpColor(baseHelmet, fogColor, fogBlend).copy(alpha = spriteAlpha)

    fun drawArmAndHand(shoulder: Offset, elbow: Offset, wrist: Offset, isFist: Boolean) {
        // Soft leather shadow underneath sleeve
        drawLine(
            color = Color(0xFF0E1014).copy(alpha = 0.55f * spriteAlpha),
            start = Offset(shoulder.x - 1.2f * s, shoulder.y + 1.2f * s),
            end = Offset(elbow.x - 1.2f * s, elbow.y + 1.2f * s),
            strokeWidth = 9.8f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF0E1014).copy(alpha = 0.55f * spriteAlpha),
            start = Offset(elbow.x - 1.2f * s, elbow.y + 1.2f * s),
            end = Offset(wrist.x - 1.2f * s, wrist.y + 1.2f * s),
            strokeWidth = 8.4f * s,
            cap = StrokeCap.Round
        )
        // Upper & lower racing leather sleeve
        drawLine(suitCol, shoulder, elbow, strokeWidth = 8.8f * s, cap = StrokeCap.Round)
        drawLine(suitCol, elbow, wrist, strokeWidth = 7.2f * s, cap = StrokeCap.Round)
        // Highlight panel along sleeve
        drawLine(
            color = accentCol.copy(alpha = 0.72f * spriteAlpha),
            start = Offset((shoulder.x + elbow.x) * 0.5f, (shoulder.y + elbow.y) * 0.5f),
            end = Offset((elbow.x + wrist.x) * 0.5f, (elbow.y + wrist.y) * 0.5f),
            strokeWidth = 2.6f * s,
            cap = StrokeCap.Round
        )
        // Elbow armor pad
        drawCircle(armorCol, radius = 4.2f * s, center = elbow)
        // Armored racing glove
        if (isFist) {
            drawCircle(gloveCol, radius = 5.4f * s, center = wrist)
            drawCircle(accentCol.copy(alpha = 0.55f * spriteAlpha), radius = 2.1f * s, center = Offset(wrist.x, wrist.y - 1.6f * s))
        } else {
            drawOval(
                color = gloveCol,
                topLeft = Offset(wrist.x - 4.6f * s, wrist.y - 6.8f * s),
                size = Size(9.2f * s, 11.2f * s)
            )
            // Subtle open-hand thumb silhouette
            drawLine(
                color = gloveCol,
                start = wrist,
                end = Offset(wrist.x + (if (wrist.x >= 0f) -4.8f else 4.8f) * s, wrist.y - 3.6f * s),
                strokeWidth = 2.8f * s,
                cap = StrokeCap.Round
            )
        }
    }

    when (finishRank) {
        1 -> {
            // 1st Place: Triumph double-arm victory pump high above helmet
            val pumpL = sin(t * 9.0f) * 7.5f * s
            val pumpR = sin(t * 9.0f + 1.25f) * 8.5f * s
            drawArmAndHand(
                shoulder = Offset(-21f * s, -124f * s),
                elbow = Offset(-34f * s, -152f * s),
                wrist = Offset(-27f * s, -184f * s + pumpL),
                isFist = true
            )
            drawArmAndHand(
                shoulder = Offset(21f * s, -124f * s),
                elbow = Offset(35f * s, -154f * s),
                wrist = Offset(28f * s, -190f * s + pumpR),
                isFist = true
            )
        }
        2 -> {
            // 2nd Place: Diagonal runner-up salute / wide crowd wave with right hand
            val waveSwing = sin(t * 7.5f) * 10.5f * s
            drawArmAndHand(
                shoulder = Offset(21f * s, -124f * s),
                elbow = Offset(38f * s, -142f * s),
                wrist = Offset(48f * s + waveSwing, -166f * s + abs(waveSwing) * 0.22f),
                isFist = false
            )
        }
        3 -> {
            // 3rd Place: Tight podium fist pump at shoulder/cheek level
            val pumpBeat = abs(sin(t * 6.8f)) * 9.5f * s
            drawArmAndHand(
                shoulder = Offset(21f * s, -124f * s),
                elbow = Offset(35f * s, -116f * s),
                wrist = Offset(26f * s, -142f * s - pumpBeat),
                isFist = true
            )
        }
        else -> {
            // 4th+ Place: Disappointed head-drop shake + low dismissive left-hand wave
            val shakeX = sin(t * 8.5f) * 3.2f * s
            val frustSwing = sin(t * 6.4f) * 8.2f * s
            // Subtle slumped helmet droop shadow + lowered visor accent showing head bowed down
            drawCircle(
                color = helmetTint.copy(alpha = 0.42f * spriteAlpha),
                radius = 14.5f * s,
                center = Offset(shakeX, -143.5f * s)
            )
            drawArc(
                color = Color(0xFF0E1218).copy(alpha = 0.72f * spriteAlpha),
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(shakeX - 11.5f * s, -146f * s),
                size = Size(23f * s, 10f * s),
                style = Stroke(width = 2.6f * s, cap = StrokeCap.Round)
            )
            drawArmAndHand(
                shoulder = Offset(-21f * s, -122f * s),
                elbow = Offset(-35f * s, -108f * s),
                wrist = Offset(-44f * s + frustSwing, -94f * s + abs(frustSwing) * 0.34f),
                isFist = false
            )
        }
    }
}

/**
 * Renders speed-synchronized rolling chevron tire tread grooves and rotational motion blur
 * clipped strictly to the rear tire silhouette across upright, lean, punch, and kick poses.
 */
private fun DrawScope.drawSpinningRearTireOverlay(
    biker: Biker,
    pose: BikerPose,
    s: Float
) {
    val speedRatio = (biker.speed / biker.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.3f)
    // Anti-aliased sub-Nyquist cycle factor so wheel always visibly rolls downward cleanly at 60 FPS
    val treadPhase = (biker.wheelPhase * 0.22f) % 1f

    val tireTopY = -56f * s
    val tireBotY = -2.5f * s
    val tireH = tireBotY - tireTopY
    val tireHalfW = 10.2f * s
    val topLeanOffsetX = when (pose) {
        BikerPose.DEEP_LEAN -> 11f * s
        BikerPose.LEAN -> 5.5f * s
        else -> 0f
    }

    scratchTireClipPath.rewind()
    scratchTireClipPath.apply {
        moveTo(topLeanOffsetX - tireHalfW, tireTopY + 6f * s)
        quadraticTo(topLeanOffsetX, tireTopY - 3f * s, topLeanOffsetX + tireHalfW, tireTopY + 6f * s)
        lineTo(tireHalfW, tireBotY - 5f * s)
        quadraticTo(0f, tireBotY + 3f * s, -tireHalfW, tireBotY - 5f * s)
        close()
    }

    clipPath(scratchTireClipPath) {
        // 1. Speed-adaptive rotational motion blur wash softening static rubber texture at high RPM
        if (speedRatio > 0.22f) {
            val blurAlpha = ((speedRatio - 0.22f) * 0.52f).coerceIn(0f, 0.48f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF121417).copy(alpha = blurAlpha * 0.7f),
                        Color(0xFF2B2F36).copy(alpha = blurAlpha),
                        Color(0xFF3E444D).copy(alpha = blurAlpha * 0.9f),
                        Color(0xFF2B2F36).copy(alpha = blurAlpha),
                        Color(0xFF121417).copy(alpha = blurAlpha * 0.7f)
                    ),
                    startX = -tireHalfW,
                    endX = topLeanOffsetX + tireHalfW
                ),
                topLeft = Offset(-tireHalfW - 4f * s, tireTopY - 4f * s),
                size = Size(tireHalfW * 2.5f + 8f * s, tireH + 8f * s)
            )
        }

        // 2. Rolling V-chevron tread ribs & rubber sheen bands moving downward toward asphalt
        val bandCount = 5
        val step = tireH / (bandCount - 1).toFloat()
        val grooveAlpha = (0.68f - speedRatio * 0.26f).coerceIn(0.32f, 0.68f)
        val sheenAlpha = (0.14f + speedRatio * 0.14f).coerceIn(0.14f, 0.30f)
        val grooveStroke = (2.1f + speedRatio * 1.4f) * s

        for (i in -1 until bandCount) {
            val cy = tireTopY + (i + treadPhase) * step
            val normY = ((cy - tireTopY) / tireH).coerceIn(0f, 1f)
            val cx = topLeanOffsetX * (1f - normY)
            // Perspective curve: upper treads arch upward, lower treads arch down toward ground
            val curveBow = (-2.6f + normY * 5.4f) * s

            // Specular rubber highlight band just above each tread groove
            drawLine(
                color = Color(0xFFDCE3EC).copy(alpha = sheenAlpha * (0.4f + 0.6f * sin(normY * Math.PI).toFloat())),
                start = Offset(cx - tireHalfW * 0.75f, cy - 2.6f * s),
                end = Offset(cx + tireHalfW * 0.75f, cy - 2.6f * s),
                strokeWidth = (1.6f + speedRatio * 2.0f) * s,
                cap = StrokeCap.Round
            )

            // Dark chevron tread groove rolling downward (reusing scratchTreadPath)
            scratchTreadPath.rewind()
            scratchTreadPath.moveTo(cx - tireHalfW * 0.88f, cy - 2.2f * s + curveBow * 0.4f)
            scratchTreadPath.lineTo(cx, cy + 2.4f * s + curveBow)
            scratchTreadPath.lineTo(cx + tireHalfW * 0.88f, cy - 2.2f * s + curveBow * 0.4f)
            drawPath(
                path = scratchTreadPath,
                color = Color(0xFF090A0C).copy(alpha = grooveAlpha),
                style = Stroke(width = grooveStroke, cap = StrokeCap.Round)
            )

            // Center longitudinal sipes & staggered shoulder lugs
            drawLine(
                color = Color(0xFF0A0B0D).copy(alpha = grooveAlpha * 0.75f),
                start = Offset(cx, cy - 1.5f * s),
                end = Offset(cx, cy + step * 0.48f),
                strokeWidth = 1.5f * s,
                cap = StrokeCap.Round
            )
        }

        // 3. High-speed vertical sidewall & center spin-blur streaks
        if (speedRatio > 0.45f) {
            val streakAlpha = ((speedRatio - 0.45f) * 0.55f).coerceIn(0f, 0.42f)
            val shimmerShift = ((treadPhase * 2f) % 1f) * 14f * s
            for (lIdx in tireBlurLanes.indices) {
                val lane = tireBlurLanes[lIdx]
                val lxTop = topLeanOffsetX + tireHalfW * lane
                val lxBot = tireHalfW * lane
                drawLine(
                    color = Color(0xFFE0E7EF).copy(alpha = streakAlpha),
                    start = Offset(lxTop, tireTopY + shimmerShift * 0.4f),
                    end = Offset(lxBot, tireBotY - 3f * s),
                    strokeWidth = 1.3f * s,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Emits thin layered rubber/dust friction smoke wisps behind the rear tire during initial
 * throttle acceleration from low speed.
 */
private fun DrawScope.drawLaunchTireSmoke(
    x: Float,
    y: Float,
    s: Float,
    biker: Biker
) {
    val intensity = (1f - (biker.speed / 135f)).coerceIn(0.20f, 1f)
    val baseAlpha = (0.34f * intensity).coerceIn(0.08f, 0.36f)
    val phase = (biker.wheelPhase * 0.35f)

    for (k in 0..4) {
        val drift = ((phase + k * 0.22f) % 1f)
        val side = if (k % 2 == 0) -1f else 1f
        val puffX = x + side * (5f + drift * 18f) * s + sin(phase * 3f + k) * 3f * s
        val puffY = y - (2f + drift * 18f) * s
        val radius = (5.5f + drift * 9.5f) * s
        val puffAlpha = baseAlpha * (1f - drift)

        if (puffAlpha > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE2E6EC).copy(alpha = puffAlpha),
                        Color(0xFFB0B7C0).copy(alpha = puffAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = Offset(puffX, puffY),
                    radius = radius
                ),
                radius = radius,
                center = Offset(puffX, puffY)
            )
        }
    }
}

private fun DrawScope.drawOffRoadSlipDust(
    x: Float,
    y: Float,
    s: Float,
    biker: Biker
) {
    val intensity = biker.offRoadSlipRisk.coerceIn(0.18f, 1f)
    val slideOutDir = if (biker.lean >= 0f) -1f else 1f
    val phase = biker.wheelPhase * 0.55f

    for (k in 0..5) {
        val drift = (phase + k * 0.17f) % 1f
        val dustX = x + slideOutDir * (7f + drift * 28f) * s + sin(phase * 4f + k) * 3f * s
        val dustY = y - (2f + drift * 20f) * s
        val radius = (5.5f + drift * 10.5f) * s
        val alpha = (0.48f * intensity * (1f - drift)).coerceIn(0f, 0.52f)
        if (alpha > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD7CCC8).copy(alpha = alpha),
                        Color(0xFF8D6E63).copy(alpha = alpha * 0.50f),
                        Color.Transparent
                    ),
                    center = Offset(dustX, dustY),
                    radius = radius
                ),
                radius = radius,
                center = Offset(dustX, dustY)
            )
        }
    }

    // Crisp clipped grass/leaf flecks & turf clods flying off rear tire on turf or small plants
    if (biker.isOnGrassOrPlant) {
        for (g in 0..9) {
            val drift = (phase * 1.35f + g * 0.11f) % 1f
            val sideSpread = if (g % 2 == 0) slideOutDir else -slideOutDir * 0.65f
            val gx = x + sideSpread * (5f + drift * 31f) * s + sin(phase * 6.5f + g * 2.1f) * 4.0f * s
            val gy = y - (3f + drift * 30f - drift * drift * 12f) * s
            val leafAlpha = (0.92f * intensity * (1f - drift)).coerceIn(0f, 0.92f)
            val leafColor = when (g % 3) {
                0 -> Color(0xFF66BB6A)
                1 -> Color(0xFF8BC34A)
                else -> Color(0xFF33691E)
            }.copy(alpha = leafAlpha)
            drawLine(
                color = leafColor,
                start = Offset(gx, gy),
                end = Offset(gx + sideSpread * 5.2f * s, gy - 4.8f * s),
                strokeWidth = 2.2f * s,
                cap = StrokeCap.Round
            )
            if (g % 3 == 0) {
                drawCircle(
                    color = Color(0xFF5D4037).copy(alpha = leafAlpha * 0.75f),
                    radius = (1.6f + (1f - drift) * 1.2f) * s,
                    center = Offset(gx - sideSpread * 2.5f * s, gy + 2.0f * s)
                )
            }
        }
    }
}

private fun DrawScope.drawDeepCorneringTireFx(
    x: Float,
    y: Float,
    s: Float,
    biker: Biker
) {
    val intensity = biker.deepLean.coerceIn(0.2f, 1f)
    val speedFactor = ((biker.speed - 45f) / 140f).coerceIn(0.25f, 1f)
    val leanDir = if (biker.lean < 0f) -1f else 1f
    val outDir = -leanDir
    val phase = biker.wheelPhase * 0.45f

    // Curved dark asphalt tire scrub marks trailing behind rear tire contact patch
    val trailAlpha = (0.42f * intensity * speedFactor).coerceIn(0.10f, 0.46f)
    for (laneIdx in 0..1) {
        val lane = if (laneIdx == 0) -2.5f else 2.5f
        scratchTrailPath.rewind()
        scratchTrailPath.moveTo(x + lane * s, y + 1.5f * s)
        scratchTrailPath.quadraticTo(
            x + outDir * 9f * s + lane * s,
            y + 11f * s,
            x + outDir * 24f * s + lane * s,
            y + 22f * s
        )
        drawPath(
            path = scratchTrailPath,
            color = Color(0xFF141619).copy(alpha = trailAlpha * (if (lane < 0f) 1f else 0.65f)),
            style = Stroke(width = (3.4f * s), cap = StrokeCap.Round)
        )
    }

    // Fine tire-edge friction smoke wisps peeling out away from the turn
    for (k in 0..3) {
        val drift = (phase + k * 0.25f) % 1f
        val px = x + outDir * (6f + drift * 22f) * s
        val py = y - (2f + drift * 14f) * s
        val r = (4.5f + drift * 8f) * s
        val a = (0.30f * intensity * speedFactor * (1f - drift)).coerceIn(0f, 0.34f)
        if (a > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0E6EE).copy(alpha = a), Color.Transparent),
                    center = Offset(px, py),
                    radius = r
                ),
                radius = r,
                center = Offset(px, py)
            )
        }
    }
}

/**
 * Draws dynamic motion trails, impact flashes, and extended handheld weapons aligned
 * to the right-facing pose sprite (automatically mirrored when flipX = true).
 */
private fun DrawScope.drawCombatActionFx(biker: Biker, pose: BikerPose, s: Float) {
    val action = biker.combatAction
    if (action == CombatAction.NONE || action == CombatAction.REMOUNTING) return

    val rawProgress = if (biker.combatDuration > 0f) {
        (1f - (biker.combatTimer / biker.combatDuration)).coerceIn(0f, 1f)
    } else 0.5f
    val ext = sin(rawProgress * Math.PI).toFloat().coerceIn(0.2f, 1f)

    when {
        (pose == BikerPose.PUNCH_MID || pose == BikerPose.PUNCH) && action != CombatAction.WEAPON_ATTACK -> {
            if (pose == BikerPose.PUNCH) {
                val shoulderPos = Offset(34f * s, -126f * s)
                val fistPos = Offset(66f * s, -130f * s)
                // Tapered horizontal speed-smear arc from wind-up to full fist impact
                val smearAlpha = ((1f - ((rawProgress - 0.21f) / 0.49f).coerceIn(0f, 1f)) * 0.85f).coerceIn(0.15f, 0.85f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFFD600).copy(alpha = smearAlpha * 0.7f), Color(0xFFFFAB00).copy(alpha = smearAlpha)),
                        startX = shoulderPos.x,
                        endX = fistPos.x
                    ),
                    start = shoulderPos,
                    end = fistPos,
                    strokeWidth = 7f * s * ext,
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = Color(0xFFFFD600).copy(alpha = smearAlpha),
                    startAngle = -60f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(fistPos.x - 20f * s, fistPos.y - 20f * s),
                    size = Size(40f * s, 40f * s),
                    style = Stroke(width = 3.0f * s * ext, cap = StrokeCap.Round)
                )
            }
        }
        pose == BikerPose.KICK_MID || pose == BikerPose.KICK -> {
            if (pose == BikerPose.KICK) {
                val kneeChamberPos = Offset(36f * s, -88f * s)
                val bootPos = Offset(74f * s, -82f * s)
                val smearAlpha = ((1f - ((rawProgress - 0.21f) / 0.49f).coerceIn(0f, 1f)) * 0.9f).coerceIn(0.18f, 0.9f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0xFFFF6D00).copy(alpha = smearAlpha * 0.7f), Color(0xFFFFD600).copy(alpha = smearAlpha)),
                        startX = kneeChamberPos.x,
                        endX = bootPos.x
                    ),
                    start = kneeChamberPos,
                    end = bootPos,
                    strokeWidth = 8f * s * ext,
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = Color(0xFFFF6D00).copy(alpha = smearAlpha),
                    startAngle = -55f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(bootPos.x - 22f * s, bootPos.y - 22f * s),
                    size = Size(44f * s, 44f * s),
                    style = Stroke(width = 3.2f * s * ext, cap = StrokeCap.Round)
                )
            }
        }
        action == CombatAction.WEAPON_ATTACK -> {
            val hand = if (pose == BikerPose.PUNCH) Offset(62f * s, -130f * s) else Offset(36f * s, -124f * s)
            when (biker.weapon) {
                WeaponType.CHAIN -> {
                    val tip = Offset((84f + 46f * ext) * s, (-104f + 16f * ext) * s)
                    scratchChainPath.rewind()
                    scratchChainPath.moveTo(hand.x, hand.y)
                    scratchChainPath.quadraticTo((hand.x + tip.x) * 0.55f, hand.y - 30f * s, tip.x, tip.y)
                    drawPath(scratchChainPath, Color(0xFFCFD8DC), style = Stroke(width = 5f * s, cap = StrokeCap.Round))
                    drawCircle(Color(0xFFFFEA00), 7.5f * s, tip)
                }
                WeaponType.BATON -> {
                    val tip = Offset(hand.x + 42f * s * ext, hand.y - 24f * s * ext)
                    drawLine(Color(0xFF1C2026), hand, tip, strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawCircle(Color(0xAAFF1744), 11f * s * ext, tip, style = Stroke(2.4f * s))
                }
                WeaponType.CROWBAR -> {
                    val tip = Offset(hand.x + 48f * s * ext, hand.y - 16f * s * ext)
                    drawLine(Color(0xFF90A4AE), hand, tip, strokeWidth = 7f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFFD50000), tip, Offset(tip.x + 6f * s, tip.y + 10f * s), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
                }
                WeaponType.FISTS -> {}
            }
        }
        action == CombatAction.HIT_STAGGER -> {
            val hitDir = if (biker.hitReactionDir != 0f) biker.hitReactionDir else if (biker.staggerDir >= 0f) 1f else -1f
            when (biker.hitReactionType) {
                HitReactionType.KICK_SHOVE -> {
                    val kickImpactX = -hitDir * 24f * s
                    val kickImpactY = -74f * s
                    val pulse = (1f - rawProgress).coerceIn(0.2f, 1f)
                    drawCircle(
                        color = Color(0xFFFFAB00).copy(alpha = 0.85f * pulse),
                        radius = (11f + rawProgress * 12f) * s,
                        center = Offset(kickImpactX, kickImpactY),
                        style = Stroke(width = 3.2f * s)
                    )
                }
                HitReactionType.PUNCH_HEAD, HitReactionType.WEAPON_SMACK -> {
                    // Handled dynamically on the helmet via drawPunchHeadSnapOverlay
                }
                else -> {
                    drawCircle(
                        color = Color(0x88FF6D00),
                        radius = 30f * s,
                        center = Offset(0f, -96f * s),
                        style = Stroke(width = 2.6f * s)
                    )
                }
            }
        }
    }
}

/**
 * Authentic Road Rash helmet whip-snap reaction when punched or struck in the head,
 * snapping the helmet sideways/backward with a comic impact burst without shoving the bike off its line.
 */
private fun DrawScope.drawPunchHeadSnapOverlay(
    biker: Biker,
    s: Float,
    spriteAlpha: Float,
    fogBlend: Float,
    fogColor: Color
) {
    val dur = biker.hitReactionDuration.coerceAtLeast(0.15f)
    val p = (1f - (biker.hitReactionTimer / dur)).coerceIn(0f, 1f)
    val snap = if (p < 0.20f) {
        sin((p / 0.20f) * Math.PI * 0.5).toFloat()
    } else {
        (1f - ((p - 0.20f) / 0.80f)).coerceIn(0f, 1f)
    }
    val dir = if (biker.hitReactionDir != 0f) biker.hitReactionDir else 1f

    val helmetCol = lerpColor(
        if (biker.isPlayer) Color(biker.helmetColor) else lerpColor(Color.White, Color(biker.helmetColor), 0.72f),
        fogColor,
        fogBlend
    ).copy(alpha = spriteAlpha)
    val stripeCol = lerpColor(Color(biker.suitAccentColor), fogColor, fogBlend).copy(alpha = spriteAlpha)
    val darkCol = lerpColor(Color(0xFF14181F), fogColor, fogBlend).copy(alpha = spriteAlpha)

    val neckPivot = Offset(0f, -133f * s)
    val snapDx = dir * 10.5f * s * snap
    val snapDy = -3.8f * s * snap
    val snapRotDeg = dir * 28f * snap

    withTransform({
        translate(left = snapDx, top = snapDy)
        rotate(degrees = snapRotDeg, pivot = neckPivot)
    }) {
        // Neck collar bridge so snapped helmet remains attached to shoulders
        drawLine(
            color = darkCol,
            start = neckPivot,
            end = Offset(0f, -147f * s),
            strokeWidth = 9f * s,
            cap = StrokeCap.Round
        )
        // Main racing helmet shell
        drawCircle(
            color = helmetCol,
            radius = 14.5f * s,
            center = Offset(0f, -148.5f * s)
        )
        // Racing stripe & top sun specular highlight
        drawLine(
            color = stripeCol.copy(alpha = 0.85f * spriteAlpha),
            start = Offset(0f, -162f * s),
            end = Offset(0f, -136f * s),
            strokeWidth = 3.2f * s,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.34f * spriteAlpha),
            radius = 5.2f * s,
            center = Offset(3.5f * s, -155f * s)
        )
        // Side-turned visor rim indicating head whipped away from punch
        drawArc(
            color = darkCol,
            startAngle = if (dir > 0f) -25f else 115f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(-12.5f * s, -157f * s),
            size = Size(25f * s, 14f * s),
            style = Stroke(width = 3.2f * s, cap = StrokeCap.Round)
        )
    }

    // Crisp punch impact star/shock lines on the struck side of the helmet
    if (p < 0.58f) {
        val flashAlpha = ((1f - (p / 0.58f)) * spriteAlpha).coerceIn(0f, 1f)
        val impactPos = Offset(-dir * 12f * s, -149f * s)
        drawCircle(
            color = Color(0xFFFFEA00).copy(alpha = flashAlpha * 0.85f),
            radius = (8.5f + p * 7f) * s,
            center = impactPos
        )
        drawCircle(
            color = Color.White.copy(alpha = flashAlpha),
            radius = 4.2f * s,
            center = impactPos
        )
        for (ray in -1..1) {
            val rayAngle = ray * 0.52f
            val rInner = 8f * s
            val rOuter = (18f + p * 12f) * s
            drawLine(
                color = Color(0xFFFFD600).copy(alpha = flashAlpha),
                start = Offset(impactPos.x - dir * rInner, impactPos.y + rayAngle * 10f * s),
                end = Offset(impactPos.x - dir * rOuter, impactPos.y + rayAngle * 22f * s),
                strokeWidth = 2.4f * s,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawFallbackVectorBiker(biker: Biker, s: Float, isSelf: Boolean, alpha: Float = 1f) {
    val bikeColor = Color(biker.bikeColor).copy(alpha = alpha)
    val suitBase = Color(biker.suitColor).copy(alpha = alpha)
    val accent = Color(biker.suitAccentColor).copy(alpha = alpha)
    val helmetColor = Color(biker.helmetColor).copy(alpha = alpha)

    drawRoundRect(
        color = Color(0xFF1A1C20).copy(alpha = alpha),
        topLeft = Offset(-14f * s, -62f * s),
        size = Size(28f * s, 62f * s),
        cornerRadius = CornerRadius(12f * s, 12f * s)
    )
    drawRoundRect(
        color = bikeColor,
        topLeft = Offset(-26f * s, -94f * s),
        size = Size(52f * s, 36f * s),
        cornerRadius = CornerRadius(8f * s, 8f * s)
    )
    drawRoundRect(
        color = suitBase,
        topLeft = Offset(-24f * s, -132f * s),
        size = Size(48f * s, 44f * s),
        cornerRadius = CornerRadius(10f * s, 10f * s)
    )
    drawRoundRect(
        color = accent,
        topLeft = Offset(-22f * s, -130f * s),
        size = Size(44f * s, 14f * s),
        cornerRadius = CornerRadius(6f * s, 6f * s)
    )
    drawCircle(helmetColor, 17f * s, Offset(0f, -144f * s))
    if (isSelf && biker.isNitroActive) {
        drawOval(Color(0xFF2979FF), Offset(-24f * s, -30f * s), Size(10f * s, 32f * s))
        drawOval(Color(0xFF2979FF), Offset(14f * s, -30f * s), Size(10f * s, 32f * s))
    }
}

private fun DrawScope.drawDetailedWipeout(
    x: Float,
    y: Float,
    s: Float,
    biker: Biker,
    isSelf: Boolean,
    sprites: WorldSpriteBundle?,
    fogFactor: Float = 0f,
    fogColor: Color = Color(0xFF9EB4CE),
    distanceAlpha: Float = 1f
) {
    if (distanceAlpha <= 0.02f) return
    val isFarDistant = !isSelf && s < 0.42f
    val elapsed = (biker.wipeoutTotalDuration - biker.wipeoutTimer).coerceAtLeast(0f)
    val standEase = biker.wipeoutStandProgress.coerceIn(0f, 1f)
    val liftPhase = biker.wipeoutBikeLiftPhase.coerceIn(0f, 1f)
    val liftEase = liftPhase * liftPhase * (3f - 2f * liftPhase)
    val bikeX = x + biker.wipeoutBikeSlideX * 225f * s
    val bikeGroundY = y + 3f * s
    val bikeAirY = bikeGroundY - biker.wipeoutBikeHeight * 1.15f * s
    val dirSign = if (biker.wipeoutDirX < 0f) -1f else 1f
    val fogBlend = (fogFactor * 0.56f).coerceIn(0f, 0.65f)

    // 1. Dark asphalt/dirt skid trail & scraping dust behind wrecked bike
    val skidProgress = (elapsed / 1.4f).coerceIn(0.15f, 1f)
    val skidAlpha = (0.55f * (1f - standEase * 0.65f) * (1f - liftEase * 0.45f) * distanceAlpha).coerceIn(0f, 0.55f)
    drawLine(
        color = Color(0xFF141416).copy(alpha = skidAlpha),
        start = Offset(x - dirSign * 14f * s, y + 6f * s),
        end = Offset(bikeX, bikeGroundY - 2f * s),
        strokeWidth = (10f * s * skidProgress).coerceAtLeast(3f),
        cap = StrokeCap.Round
    )

    if (!isFarDistant && elapsed < 2.25f) {
        val dustAlpha = ((1f - elapsed / 2.25f) * 0.48f * distanceAlpha).coerceIn(0f, 0.50f)
        for (k in 0..4) {
            val drift = (elapsed * 1.4f + k * 0.19f) % 1f
            val px = bikeX - dirSign * (18f + drift * 42f) * s
            val py = bikeGroundY - (8f + drift * 26f + (k % 2) * 5f) * s
            val r = (9f + drift * 18f) * s
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD7CCC8).copy(alpha = dustAlpha * (1f - drift)),
                        Color(0xFF8D6E63).copy(alpha = dustAlpha * 0.4f * (1f - drift)),
                        Color.Transparent
                    ),
                    center = Offset(px, py),
                    radius = r
                ),
                radius = r,
                center = Offset(px, py)
            )
        }
    }

    // 2. Wrecked bike shadow falling uniformly leftward (upper-right sun)
    val bikeHeightRatio = (biker.wipeoutBikeHeight / 32f).coerceIn(0f, 1f)
    val bikeShadowShiftX = -(13f + biker.wipeoutBikeHeight * 0.24f) * s * (1f - 0.35f * liftEase)
    val shadowWidthScale = 1f - 0.46f * liftEase
    if (isFarDistant) {
        drawOval(
            color = Color(0x88000000).copy(alpha = (0.55f - 0.2f * bikeHeightRatio) * distanceAlpha),
            topLeft = Offset(bikeX + bikeShadowShiftX - 58f * s * shadowWidthScale, bikeGroundY - 14f * s),
            size = Size(116f * s * shadowWidthScale, 24f * s)
        )
    } else {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xB8000000).copy(alpha = (0.72f - 0.25f * bikeHeightRatio) * distanceAlpha),
                    Color(0x55000000).copy(alpha = (0.35f - 0.12f * bikeHeightRatio) * distanceAlpha),
                    Color.Transparent
                ),
                center = Offset(bikeX + bikeShadowShiftX, bikeGroundY - 4f * s),
                radius = (70f - 10f * bikeHeightRatio) * s * shadowWidthScale.coerceAtLeast(0.45f)
            ),
            topLeft = Offset(bikeX + bikeShadowShiftX - 68f * s * shadowWidthScale, bikeGroundY - 18f * s),
            size = Size(136f * s * shadowWidthScale, 30f * s)
        )
    }

    if (sprites != null) {
        val wreckHandoffOut = ((liftPhase - 0.62f) / 0.34f).coerceIn(0f, 1f)
        val wreckAlpha = ((1f - wreckHandoffOut) * distanceAlpha).coerceIn(0f, 1f)
        if (wreckAlpha > 0.02f) {
            val bikeBmp = sprites.bikeWreckSlide
            val wreckW = 132f * s
            val wreckH = wreckW * (bikeBmp.height.toFloat() / bikeBmp.width.toFloat())
            val dstW = wreckW.roundToInt().coerceAtLeast(1)
            val dstH = wreckH.roundToInt().coerceAtLeast(1)
            val baseBikeTint = if (biker.isPolice) {
                Color(0xFF9EB4E0)
            } else {
                lerpColor(Color.White, Color(biker.bikeColor), 0.78f)
            }
            val bikeTintCol = if (fogBlend > 0.04f) lerpColor(baseBikeTint, fogColor, fogBlend) else baseBikeTint

            val bikePitchOffset = biker.wipeoutBikePitchDeg * 0.48f * dirSign
            val liftUprightRot = -dirSign * 26f * liftEase
            val bikeRotDeg = biker.wipeoutBikeRollDeg * 0.26f + bikePitchOffset + liftUprightRot
            val pivotShiftX = if (biker.wipeoutCrashType == CrashType.ENDO) dirSign * wreckW * 0.12f else 0f
            val pivotShiftY = if (biker.wipeoutCrashType == CrashType.ENDO) wreckH * 0.10f else 0f
            val liftScaleX = (if (dirSign < 0f) -1f else 1f) * (1f - 0.44f * liftEase)
            val liftScaleY = 1f + 0.16f * liftEase

            withTransform({
                translate(left = bikeX, top = bikeAirY - wreckH * (0.36f + 0.16f * liftEase))
                rotate(degrees = bikeRotDeg, pivot = Offset(pivotShiftX, pivotShiftY + wreckH * 0.26f * liftEase))
                scale(scaleX = liftScaleX, scaleY = liftScaleY, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = bikeBmp,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bikeBmp.width, bikeBmp.height),
                    dstOffset = IntOffset(-(dstW / 2), -(dstH / 2)),
                    dstSize = IntSize(dstW, dstH),
                    alpha = wreckAlpha,
                    colorFilter = ColorFilter.tint(bikeTintCol, BlendMode.Modulate)
                )
            }
        }
    }

    // 3. Hot metallic scraping sparks under skidding bike fairings tailored per crash type
    val sparkStart: Float
    val sparkEnd: Float
    val sparkCount: Int
    when (biker.wipeoutCrashType) {
        CrashType.LOWSIDE -> {
            sparkStart = 0.16f
            sparkEnd = 1.90f
            sparkCount = 8
        }
        CrashType.HEAD_ON -> {
            sparkStart = 0.00f
            sparkEnd = 0.42f
            sparkCount = 9
        }
        CrashType.ENDO -> {
            sparkStart = 0.48f
            sparkEnd = 1.10f
            sparkCount = 7
        }
        CrashType.HIGHSIDE -> {
            sparkStart = 0.42f
            sparkEnd = 1.55f
            sparkCount = 7
        }
    }
    if (!isFarDistant && elapsed in sparkStart..sparkEnd && standEase < 0.2f) {
        val sparkSpan = (sparkEnd - sparkStart).coerceAtLeast(0.2f)
        val sparkAlpha = ((1f - (elapsed - sparkStart) / sparkSpan) * distanceAlpha).coerceIn(0f, 1f)
        for (k in 0 until sparkCount) {
            val phase = (elapsed * 9.5f + k * 0.37f) % 1f
            val sx = bikeX - dirSign * (14f + k * 8.5f) * s
            val sy = bikeGroundY - 4f * s
            drawLine(
                color = (if (k % 2 == 0) Color(0xFFFFEA00) else Color(0xFFFF5722)).copy(alpha = sparkAlpha),
                start = Offset(sx, sy),
                end = Offset(sx - dirSign * (12f + phase * 18f) * s, sy - (8f + (k % 3) * 9f + phase * 10f) * s),
                strokeWidth = 2.6f * s,
                cap = StrokeCap.Round
            )
        }
    }

    // 4. Airborne / multi-bounce / rolling rider shadow + multi-impact dust bursts + stand-up & bike-lift blend
    val riderDepthScale = (1f - (biker.wipeoutRiderOffsetZ * 0.0018f)).coerceIn(0.60f, 1.0f)
    val riderGroundX = x + biker.wipeoutRiderOffsetX * 245f * s
    val riderGroundY = y - (biker.wipeoutRiderOffsetZ * 0.28f * s).coerceIn(0f, 68f * s)
    val riderAirY = riderGroundY - (biker.wipeoutRiderHeight * 1.28f * s)
    val heightRatio = (biker.wipeoutRiderHeight / 95f).coerceIn(0f, 1f)

    // Prolonged asphalt dust wake behind sliding rider on Lowside
    if (!isFarDistant && biker.wipeoutCrashType == CrashType.LOWSIDE && elapsed in 0.32f..1.75f && standEase < 0.2f) {
        val wakeAlpha = ((1f - (elapsed - 0.32f) / 1.43f) * 0.42f * distanceAlpha).coerceIn(0f, 0.44f)
        for (k in 0..3) {
            val drift = (elapsed * 1.9f + k * 0.24f) % 1f
            val px = riderGroundX - dirSign * (12f + drift * 34f) * s * riderDepthScale
            val py = riderGroundY - (4f + drift * 16f) * s
            val r = (7f + drift * 13f) * s * riderDepthScale
            drawCircle(
                color = Color(0xFFBCAAA4).copy(alpha = wakeAlpha * (1f - drift)),
                radius = r,
                center = Offset(px, py)
            )
        }
    }

    val baseCharacterTint = when {
        biker.isPolice -> Color(0xFF9EB4E0)
        isSelf -> if (biker.bikeColor != 0xFFD62828L) lerpColor(Color.White, Color(biker.bikeColor), 0.30f) else null
        else -> lerpColor(Color.White, Color(biker.bikeColor), 0.72f)
    }
    val characterColorFilter = when {
        fogBlend > 0.04f -> ColorFilter.tint(lerpColor(baseCharacterTint ?: Color.White, fogColor, fogBlend), BlendMode.Modulate)
        baseCharacterTint != null -> ColorFilter.tint(baseCharacterTint, BlendMode.Modulate)
        else -> null
    }

    // Multi-bounce touchdown dust bursts (primary slam ~0.90s, 2nd bounce ~1.28s, 3rd ~1.56s)
    val impactAge = elapsed - biker.wipeoutLastImpactTime
    if (!isFarDistant && biker.wipeoutLastImpactTime > 0f && impactAge in 0f..0.48f) {
        val landU = (impactAge / 0.48f).coerceIn(0f, 1f)
        val impactStrength = when {
            biker.wipeoutLastImpactTime < 1.0f -> 1.0f
            biker.wipeoutLastImpactTime < 1.4f -> 0.65f
            else -> 0.40f
        }
        val puffAlpha = ((1f - landU) * 0.56f * impactStrength * distanceAlpha).coerceIn(0f, 0.58f)
        for (i in -2..2) {
            val px = riderGroundX + i * (11f + landU * 18f * impactStrength) * s * riderDepthScale
            val py = riderGroundY - (3f + landU * 14f * impactStrength) * s
            val r = (9f + landU * 14f) * impactStrength * s * riderDepthScale
            drawCircle(
                color = Color(0xFFD7CCC8).copy(alpha = puffAlpha * (1f - abs(i) * 0.18f)),
                radius = r,
                center = Offset(px, py)
            )
        }
    }

    val bodyScale = s * riderDepthScale * 1.32f
    val facingSign = if (liftPhase > 0.01f) {
        dirSign
    } else if (biker.wipeoutStandProgress > 0.01f || biker.wipeoutStandUpPhase > 0.35f) {
        if (biker.wipeoutRiderOffsetX >= biker.wipeoutBikeSlideX) -1f else 1f
    } else {
        dirSign
    }
    val standUpPhase = biker.wipeoutStandUpPhase.coerceIn(0f, 1f)
    val floorY = riderGroundY - 3.5f * bodyScale

    if (sprites != null) {
        val parts = if (isSelf) sprites.playerRagdollParts else sprites.rivalRagdollParts
        val charScale = ((39f * bodyScale) / parts.torso.lengthPx).coerceAtLeast(0.02f)

        // Exact locked bone lengths derived directly from sliced HD sprite geometry (zero non-uniform scaling)
        val torsoLen = parts.torso.lengthPx * charScale
        val headLen = parts.helmet.lengthPx * charScale
        val upperArmLenL = parts.upperArmL.lengthPx * charScale
        val forearmLenL = parts.forearmL.lengthPx * charScale
        val upperArmLenR = parts.upperArmR.lengthPx * charScale
        val forearmLenR = parts.forearmR.lengthPx * charScale
        val thighLenL = parts.thighL.lengthPx * charScale
        val calfLenL = parts.calfL.lengthPx * charScale
        val thighLenR = parts.thighR.lengthPx * charScale
        val calfLenR = parts.calfR.lengthPx * charScale

        val shSep = torsoLen * parts.shWidthRatio * (1f - 0.14f * standUpPhase)
        val shDown = torsoLen * parts.shDropRatio
        val hipSep = torsoLen * parts.hipWidthRatio * (1f - 0.16f * standUpPhase)
        val hipDown = torsoLen * parts.hipDropRatio
        val neckLift = torsoLen * parts.neckLiftRatio

        val standingPelvisHeight = hipDown + max(thighLenL + calfLenL, thighLenR + calfLenR) * 0.94f
        val crouchDrop = sin(liftPhase * PI.toFloat()) * 7.5f * bodyScale
        val sprawledPelvisY = riderAirY - 12f * bodyScale
        val standingPelvisY = floorY - standingPelvisHeight + crouchDrop - (biker.wipeoutRiderHeight * 1.10f * s)
        val rawPelvisX = riderGroundX
        val rawPelvisY = lerpFloat(sprawledPelvisY, standingPelvisY, standUpPhase)

        // Forward kinematics at strictly locked 1:1 segment lengths (zero heap allocations)
        val torsoAngleDeg = biker.ragdollTorsoDeg + biker.ragdollSpineBendDeg * 0.45f
        val torsoRad = torsoAngleDeg * RAGDOLL_DEG_TO_RAD
        val tUx = sin(torsoRad)
        val tUy = -cos(torsoRad)
        val rawShX = rawPelvisX + tUx * torsoLen
        val rawShY = rawPelvisY + tUy * torsoLen

        val uTorsoAngleDeg = torsoAngleDeg + biker.ragdollSpineBendDeg * 0.35f
        val uTorsoRad = uTorsoAngleDeg * RAGDOLL_DEG_TO_RAD
        val uUx = sin(uTorsoRad)
        val uUy = -cos(uTorsoRad)

        val shPerpX = -uUy
        val shPerpY = uUx
        val rawShLeftX = rawShX - shPerpX * shSep - uUx * shDown
        val rawShLeftY = rawShY - shPerpY * shSep - uUy * shDown
        val rawShRightX = rawShX + shPerpX * shSep - uUx * shDown
        val rawShRightY = rawShY + shPerpY * shSep - uUy * shDown

        val tPerpX = -tUy
        val tPerpY = tUx
        val rawHipLeftX = rawPelvisX - tPerpX * hipSep - tUx * hipDown
        val rawHipLeftY = rawPelvisY - tPerpY * hipSep - tUy * hipDown
        val rawHipRightX = rawPelvisX + tPerpX * hipSep - tUx * hipDown
        val rawHipRightY = rawPelvisY + tPerpY * hipSep - tUy * hipDown

        val rawNeckBaseX = rawShX + uUx * neckLift
        val rawNeckBaseY = rawShY + uUy * neckLift
        val neckRad = (uTorsoAngleDeg + biker.ragdollNeckBendDeg) * RAGDOLL_DEG_TO_RAD
        val rawHeadX = rawNeckBaseX + sin(neckRad) * headLen
        val rawHeadY = rawNeckBaseY - cos(neckRad) * headLen

        val armBaseDeg = uTorsoAngleDeg + 180f
        val legBaseDeg = torsoAngleDeg + 180f

        val armLUpperRad = (armBaseDeg + biker.ragdollArmLUpperDeg) * RAGDOLL_DEG_TO_RAD
        val rawElbowLX = rawShLeftX + sin(armLUpperRad) * upperArmLenL
        val rawElbowLY = rawShLeftY - cos(armLUpperRad) * upperArmLenL
        val armLLowerRad = (armBaseDeg + biker.ragdollArmLUpperDeg + biker.ragdollArmLLowerDeg) * RAGDOLL_DEG_TO_RAD
        val rawHandLX = rawElbowLX + sin(armLLowerRad) * forearmLenL
        val rawHandLY = rawElbowLY - cos(armLLowerRad) * forearmLenL

        val armRUpperRad = (armBaseDeg + biker.ragdollArmRUpperDeg) * RAGDOLL_DEG_TO_RAD
        val rawElbowRX = rawShRightX + sin(armRUpperRad) * upperArmLenR
        val rawElbowRY = rawShRightY - cos(armRUpperRad) * upperArmLenR
        val armRLowerRad = (armBaseDeg + biker.ragdollArmRUpperDeg + biker.ragdollArmRLowerDeg) * RAGDOLL_DEG_TO_RAD
        val rawHandRX = rawElbowRX + sin(armRLowerRad) * forearmLenR
        val rawHandRY = rawElbowRY - cos(armRLowerRad) * forearmLenR

        val thighLRad = (legBaseDeg + biker.ragdollThighLDeg) * RAGDOLL_DEG_TO_RAD
        val rawKneeLX = rawHipLeftX + sin(thighLRad) * thighLenL
        val rawKneeLY = rawHipLeftY - cos(thighLRad) * thighLenL
        val calfLRad = (legBaseDeg + biker.ragdollThighLDeg + biker.ragdollCalfLDeg) * RAGDOLL_DEG_TO_RAD
        val rawFootLX = rawKneeLX + sin(calfLRad) * calfLenL
        val rawFootLY = rawKneeLY - cos(calfLRad) * calfLenL

        val thighRRad = (legBaseDeg + biker.ragdollThighRDeg) * RAGDOLL_DEG_TO_RAD
        val rawKneeRX = rawHipRightX + sin(thighRRad) * thighLenR
        val rawKneeRY = rawHipRightY - cos(thighRRad) * thighLenR
        val calfRRad = (legBaseDeg + biker.ragdollThighRDeg + biker.ragdollCalfRDeg) * RAGDOLL_DEG_TO_RAD
        val rawFootRX = rawKneeRX + sin(calfRRad) * calfLenR
        val rawFootRY = rawKneeRY - cos(calfRRad) * calfLenR

        // Whole-body rigid floor lift: shifts entire skeleton up when lowest joint hits asphalt so proportions never squash
        var lowestY = max(rawPelvisY, rawShY)
        lowestY = max(lowestY, rawHeadY + 6f * bodyScale)
        lowestY = max(lowestY, max(rawShLeftY, rawShRightY))
        lowestY = max(lowestY, max(rawElbowLY, rawHandLY))
        lowestY = max(lowestY, max(rawElbowRY, rawHandRY))
        lowestY = max(lowestY, max(rawKneeLY, rawFootLY))
        lowestY = max(lowestY, max(rawKneeRY, rawFootRY))
        val groundLiftY = (lowestY - floorY).coerceAtLeast(0f)

        val pelvisX = rawPelvisX; val pelvisY = rawPelvisY - groundLiftY
        val shX = rawShX; val shY = rawShY - groundLiftY
        val shLeftX = rawShLeftX; val shLeftY = rawShLeftY - groundLiftY
        val shRightX = rawShRightX; val shRightY = rawShRightY - groundLiftY
        val hipLeftX = rawHipLeftX; val hipLeftY = rawHipLeftY - groundLiftY
        val hipRightX = rawHipRightX; val hipRightY = rawHipRightY - groundLiftY
        val neckBaseX = rawNeckBaseX; val neckBaseY = rawNeckBaseY - groundLiftY
        val headX = rawHeadX; val headY = rawHeadY - groundLiftY
        val elbowLX = rawElbowLX; val elbowLY = rawElbowLY - groundLiftY
        val handLX = rawHandLX; val handLY = rawHandLY - groundLiftY
        val elbowRX = rawElbowRX; val elbowRY = rawElbowRY - groundLiftY
        val handRX = rawHandRX; val handRY = rawHandRY - groundLiftY
        val kneeLX = rawKneeLX; val kneeLY = rawKneeLY - groundLiftY
        val footLX = rawFootLX; val footLY = rawFootLY - groundLiftY
        val kneeRX = rawKneeRX; val kneeRY = rawKneeRY - groundLiftY
        val footRX = rawFootRX; val footRY = rawFootRY - groundLiftY

        // Dynamic ground shadow spanning actual ragdoll body reach
        val shadowRx = (38f - 14f * heightRatio) * s * riderDepthScale
        val shadowRy = (12f - 4f * heightRatio) * s * riderDepthScale
        val riderShadowShiftX = -(11f + biker.wipeoutRiderHeight * 0.20f) * s * riderDepthScale
        val shadowAlpha = ((0.62f - 0.32f * heightRatio) * (1f - liftEase * 0.45f) * distanceAlpha).coerceIn(0f, 0.65f)
        val bodySpanMinX = min(min(pelvisX, headX), min(footLX, footRX))
        val bodySpanMaxX = max(max(pelvisX, headX), max(footLX, footRX))
        val shadowCenterX = (bodySpanMinX + bodySpanMaxX) * 0.5f + riderShadowShiftX * 0.65f
        val dynamicShadowRx = max(shadowRx * 0.72f, ((bodySpanMaxX - bodySpanMinX) * 0.52f + 12f * bodyScale) * (1f - 0.25f * heightRatio))
        if (isFarDistant) {
            drawOval(
                color = Color.Black.copy(alpha = shadowAlpha * 0.65f),
                topLeft = Offset(shadowCenterX - dynamicShadowRx, riderGroundY - shadowRy),
                size = Size(dynamicShadowRx * 2f, shadowRy * 2f)
            )
        } else {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = shadowAlpha), Color.Transparent),
                    center = Offset(shadowCenterX, riderGroundY),
                    radius = dynamicShadowRx.coerceAtLeast(4f)
                ),
                topLeft = Offset(shadowCenterX - dynamicShadowRx, riderGroundY - shadowRy),
                size = Size(dynamicShadowRx * 2f, shadowRy * 2f)
            )
        }

        val ragdollFadeOut = ((liftPhase - 0.66f) / 0.30f).coerceIn(0f, 1f)
        val ragdollAlpha = ((1f - ragdollFadeOut) * distanceAlpha).coerceIn(0f, 1f)
        if (ragdollAlpha > 0.02f) {
            if (facingSign >= 0f) {
                // Far side: Left leg & Left arm
                drawRagdollSegment(parts.thighL, hipLeftX, hipLeftY, kneeLX, kneeLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.calfL, kneeLX, kneeLY, footLX, footLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.upperArmL, shLeftX, shLeftY, elbowLX, elbowLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.forearmL, elbowLX, elbowLY, handLX, handLY, charScale, ragdollAlpha, characterColorFilter)

                // Core: Torso & Helmet
                drawRagdollSegment(parts.torso, pelvisX, pelvisY, shX, shY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.helmet, neckBaseX, neckBaseY, headX, headY, charScale, ragdollAlpha, characterColorFilter)

                // Near side: Right leg & Right arm
                drawRagdollSegment(parts.thighR, hipRightX, hipRightY, kneeRX, kneeRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.calfR, kneeRX, kneeRY, footRX, footRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.upperArmR, shRightX, shRightY, elbowRX, elbowRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.forearmR, elbowRX, elbowRY, handRX, handRY, charScale, ragdollAlpha, characterColorFilter)
            } else {
                // Far side: Right leg & Right arm
                drawRagdollSegment(parts.thighR, hipRightX, hipRightY, kneeRX, kneeRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.calfR, kneeRX, kneeRY, footRX, footRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.upperArmR, shRightX, shRightY, elbowRX, elbowRY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.forearmR, elbowRX, elbowRY, handRX, handRY, charScale, ragdollAlpha, characterColorFilter)

                // Core: Torso & Helmet
                drawRagdollSegment(parts.torso, pelvisX, pelvisY, shX, shY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.helmet, neckBaseX, neckBaseY, headX, headY, charScale, ragdollAlpha, characterColorFilter)

                // Near side: Left leg & Left arm
                drawRagdollSegment(parts.thighL, hipLeftX, hipLeftY, kneeLX, kneeLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.calfL, kneeLX, kneeLY, footLX, footLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.upperArmL, shLeftX, shLeftY, elbowLX, elbowLY, charScale, ragdollAlpha, characterColorFilter)
                drawRagdollSegment(parts.forearmL, elbowLX, elbowLY, handLX, handLY, charScale, ragdollAlpha, characterColorFilter)
            }
        }

        // Beat 3 finale: Smooth handoff into standing astride the upright motorcycle before REMOUNTING
        if (liftPhase > 0.62f) {
            val mountU = ((liftPhase - 0.62f) / 0.38f).coerceIn(0f, 1f)
            val standBmp = if (isSelf) sprites.playerStand else sprites.rivalStand
            val standH = 166f * s * (0.96f + 0.04f * mountU)
            val standW = standH * (standBmp.width.toFloat() / standBmp.height.toFloat())
            val dstW = standW.roundToInt().coerceAtLeast(1)
            val dstH = standH.roundToInt().coerceAtLeast(1)
            drawImage(
                image = standBmp,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(standBmp.width, standBmp.height),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = (mountU * distanceAlpha).coerceIn(0f, 1f),
                colorFilter = characterColorFilter
            )
        }
    }
}

private fun DrawScope.drawRagdollSegment(
    part: RagdollPartBitmap,
    anchorX: Float,
    anchorY: Float,
    endX: Float,
    endY: Float,
    charScale: Float,
    alpha: Float,
    colorFilter: ColorFilter?
) {
    val dx = endX - anchorX
    val dy = endY - anchorY
    if (dx * dx + dy * dy < 0.25f) return
    val targetDeg = (atan2(dx.toDouble(), -dy.toDouble()) * 180.0 / PI).toFloat()
    withTransform({
        translate(left = anchorX, top = anchorY)
        rotate(degrees = targetDeg, pivot = Offset.Zero)
        scale(scaleX = charScale, scaleY = charScale, pivot = Offset.Zero)
        rotate(degrees = -part.restAngleDeg, pivot = Offset.Zero)
    }) {
        drawImage(
            image = part.bitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(part.bitmap.width, part.bitmap.height),
            dstOffset = IntOffset((-part.pivotX).roundToInt(), (-part.pivotY).roundToInt()),
            dstSize = IntSize(part.bitmap.width, part.bitmap.height),
            alpha = alpha,
            colorFilter = colorFilter
        )
    }
}

/**
 * Draws an approaching rival/police superbike seen from the FRONT inside the live rear-view mirrors.
 */
fun DrawScope.drawFrontFacingBikerForMirror(
    biker: Biker,
    x: Float,
    y: Float,
    scale: Float
) {
    val s = scale.coerceIn(0.12f, 1.8f)
    val bikeColor = Color(biker.bikeColor)
    val suitColor = Color(biker.suitColor)
    val helmetColor = Color(biker.helmetColor)

    drawOval(Color(0x77000000), Offset(x - 24f * s, y - 5f * s), Size(48f * s, 10f * s))
    drawRoundRect(Color(0xFF15171A), Offset(x - 8f * s, y - 30f * s), Size(16f * s, 30f * s), CornerRadius(6f * s, 6f * s))

    // Animated spinning front tire treads inside live rear-view mirrors
    if (biker.speed > 1f) {
        val mirrorSpeedRatio = (biker.speed / biker.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.2f)
        val mirrorPhase = (biker.wheelPhase * 0.22f) % 1f
        clipRect(
            left = x - 7.5f * s,
            top = y - 29f * s,
            right = x + 7.5f * s,
            bottom = y - 1f * s
        ) {
            val step = 7.5f * s
            for (i in -1..3) {
                val ty = (y - 28f * s) + (i + mirrorPhase) * step
                drawLine(
                    color = Color(0xFFD0D7DE).copy(alpha = 0.26f + mirrorSpeedRatio * 0.16f),
                    start = Offset(x - 5.5f * s, ty),
                    end = Offset(x + 5.5f * s, ty),
                    strokeWidth = 1.6f * s,
                    cap = StrokeCap.Round
                )
            }
            if (mirrorSpeedRatio > 0.45f) {
                drawLine(
                    color = Color(0x44FFFFFF),
                    start = Offset(x, y - 28f * s),
                    end = Offset(x, y - 2f * s),
                    strokeWidth = 2.4f * s
                )
            }
        }
    }

    drawLine(Color(0xFFB0BEC5), Offset(x - 10f * s, y - 18f * s), Offset(x - 8f * s, y - 44f * s), strokeWidth = 3f * s)
    drawLine(Color(0xFFB0BEC5), Offset(x + 10f * s, y - 18f * s), Offset(x + 8f * s, y - 44f * s), strokeWidth = 3f * s)

    scratchMirrorPath.rewind()
    scratchMirrorPath.moveTo(x - 18f * s, y - 24f * s)
    scratchMirrorPath.lineTo(x - 21f * s, y - 44f * s)
    scratchMirrorPath.lineTo(x, y - 54f * s)
    scratchMirrorPath.lineTo(x + 21f * s, y - 44f * s)
    scratchMirrorPath.lineTo(x + 18f * s, y - 24f * s)
    scratchMirrorPath.close()
    drawPath(scratchMirrorPath, bikeColor)

    scratchMirrorPath.rewind()
    scratchMirrorPath.moveTo(x - 13f * s, y - 45f * s)
    scratchMirrorPath.lineTo(x - 8f * s, y - 58f * s)
    scratchMirrorPath.lineTo(x + 8f * s, y - 58f * s)
    scratchMirrorPath.lineTo(x + 13f * s, y - 45f * s)
    scratchMirrorPath.close()
    drawPath(scratchMirrorPath, Color(0xFF1A2530))

    drawCircle(
        color = Color(0x88FFF59D),
        radius = 15f * s,
        center = Offset(x, y - 37f * s)
    )
    drawRoundRect(Color(0xFFFFFDE7), Offset(x - 9f * s, y - 41f * s), Size(18f * s, 7f * s), CornerRadius(3f * s, 3f * s))

    drawOval(suitColor, Offset(x - 18f * s, y - 66f * s), Size(36f * s, 20f * s))
    drawCircle(helmetColor, 11f * s, Offset(x, y - 71f * s))
    drawRoundRect(Color(0xFF101820), Offset(x - 8f * s, y - 74f * s), Size(16f * s, 6f * s), CornerRadius(3f * s, 3f * s))

    if (biker.isPolice) {
        val blink = (System.currentTimeMillis() / 150) % 2 == 0L
        drawCircle(if (blink) Color(0xFFFF1744) else Color(0xFF2979FF), 5f * s, Offset(x - 14f * s, y - 48f * s))
        drawCircle(if (blink) Color(0xFF2979FF) else Color(0xFFFF1744), 5f * s, Offset(x + 14f * s, y - 48f * s))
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

private fun lerpFloat(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
