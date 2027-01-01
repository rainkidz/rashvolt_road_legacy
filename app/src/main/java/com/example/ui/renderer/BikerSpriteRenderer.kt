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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.model.Biker
import com.example.model.CombatAction
import com.example.model.CrashType
import com.example.model.HitReactionType
import com.example.model.TrackTheme
import com.example.model.WeaponType
import com.example.ui.bikerAvailableLiftPx
import com.example.ui.visualAirborneLiftPx
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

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

private enum class BikerSheetKind {
    NONE,
    LEAN,
    TURN_SLOW,
    WHEELIE,
    TUCK,
    BRAKE,
    JUMP,
    PUNCH,
    KICK,
    HIT,
    VICTORY
}

private data class CombatMotionState(
    val pose: BikerPose,
    val flipX: Boolean,
    val extraTiltDeg: Float,
    val extraShiftX: Float,
    val scaleMultiplier: Float,
    val sheetKind: BikerSheetKind = BikerSheetKind.NONE,
    val frameIndex: Int = 0
)

private val scratchTireClipPath = Path()
private val scratchTreadPath = Path()
private val scratchTrailPath = Path()
private val scratchChainPath = Path()
private val scratchMirrorPath = Path()
private val tireBlurLanes = floatArrayOf(-0.62f, -0.22f, 0.22f, 0.62f)

private fun resolveRivalLiveryIndex(bikerId: String, liveryCount: Int): Int {
    if (liveryCount <= 0) return 0
    var suffixNum = 0
    var foundDigit = false
    var place = 1
    for (idx in bikerId.length - 1 downTo 0) {
        val ch = bikerId[idx]
        if (ch in '0'..'9') {
            suffixNum += (ch - '0') * place
            place *= 10
            foundDigit = true
        } else if (foundDigit) {
            break
        }
    }
    val raw = if (foundDigit) suffixNum else (bikerId.hashCode() and 0x7FFFFFFF)
    return raw % liveryCount
}

private fun resolveBikerLeanSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) return sprites.playerLeanSheet
    if (biker.isPolice && sprites.policeLeanSheet != null) return sprites.policeLeanSheet
    val liveries = sprites.rivalLeanSheets
    if (liveries.isNotEmpty()) {
        val idx = if (biker.isPolice) 0 else resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.playerLeanSheet
}

private fun resolveBikerPunchSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) {
        if (biker.combatAction == CombatAction.WEAPON_ATTACK) {
            return when (biker.weapon) {
                WeaponType.CHAIN -> sprites.playerWeaponChainSheet ?: sprites.playerPunchSheet
                WeaponType.CROWBAR -> sprites.playerWeaponCrowbarSheet ?: sprites.playerPunchSheet
                WeaponType.BATON -> sprites.playerWeaponBatonSheet ?: sprites.playerPunchSheet
                WeaponType.FISTS -> sprites.playerPunchSheet
            }
        }
        return sprites.playerPunchSheet
    }
    if (biker.isPolice && sprites.policePunchSheet != null) return sprites.policePunchSheet
    val liveries = sprites.rivalPunchSheets
    if (liveries.isNotEmpty()) {
        val idx = if (biker.isPolice) 0 else resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.playerPunchSheet
}

private fun resolveBikerKickSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) return sprites.playerKickSheet
    if (biker.isPolice && sprites.policeKickSheet != null) return sprites.policeKickSheet
    val liveries = sprites.rivalKickSheets
    if (liveries.isNotEmpty()) {
        val idx = if (biker.isPolice) 0 else resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.playerKickSheet
}

private fun resolveBikerWheelieSheet(
    sprites: WorldSpriteBundle,
    isSelf: Boolean
): SpriteSheetStrip = if (isSelf) sprites.playerWheelieSheet ?: sprites.playerLeanSheet else sprites.playerLeanSheet

private fun resolveBikerTuckSheet(
    sprites: WorldSpriteBundle,
    isSelf: Boolean
): SpriteSheetStrip = if (isSelf) sprites.playerTuckSheet ?: sprites.playerLeanSheet else sprites.playerLeanSheet

private fun resolveBikerBrakeSheet(
    sprites: WorldSpriteBundle,
    isSelf: Boolean
): SpriteSheetStrip = if (isSelf) sprites.playerBrakeSheet ?: sprites.playerLeanSheet else sprites.playerLeanSheet

private fun resolveBikerJumpSheet(
    sprites: WorldSpriteBundle,
    isSelf: Boolean
): SpriteSheetStrip = if (isSelf) sprites.playerJumpSheet ?: sprites.playerLeanSheet else sprites.playerLeanSheet

private fun resolveBikerHitSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) return sprites.riderHitPlayer ?: sprites.playerLeanSheet
    if (biker.isPolice) return sprites.policeHitSheet ?: sprites.policeLeanSheet ?: sprites.playerLeanSheet
    val liveries = sprites.riderHitRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderHitPlayer ?: resolveBikerLeanSheet(sprites, biker, isSelf)
}

private fun resolveBikeWreckSprite(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip? {
    if (isSelf) return sprites.bikeWreckPlayer
    if (biker.isPolice && sprites.bikeWreckPolice != null) return sprites.bikeWreckPolice
    val liveries = sprites.bikeWreckRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.bikeWreckPlayer
}

private fun resolveRiderTumbleSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip? {
    if (isSelf) {
        return when (biker.wipeoutCrashType) {
            CrashType.ENDO -> sprites.riderTumbleEndoPlayer ?: sprites.riderTumblePlayer
            CrashType.HIGHSIDE -> sprites.riderTumbleHighsidePlayer ?: sprites.riderTumblePlayer
            CrashType.HEAD_ON -> sprites.riderTumbleHeadonPlayer ?: sprites.riderTumblePlayer
            CrashType.LOWSIDE -> sprites.riderTumbleLowsidePlayer ?: sprites.riderTumblePlayer
        }
    }
    if (biker.isPolice) {
        val policeSheet = when (biker.wipeoutCrashType) {
            CrashType.ENDO -> sprites.policeTumbleEndoSheet
            CrashType.HIGHSIDE -> sprites.policeTumbleHighsideSheet
            CrashType.HEAD_ON -> sprites.policeTumbleHeadonSheet
            CrashType.LOWSIDE -> sprites.policeTumbleLowsideSheet
        }
        return policeSheet ?: sprites.riderTumblePolice ?: sprites.riderTumblePlayer
    }
    val crashLiveries = when (biker.wipeoutCrashType) {
        CrashType.ENDO -> sprites.riderTumbleEndoRivals
        CrashType.HIGHSIDE -> sprites.riderTumbleHighsideRivals
        CrashType.HEAD_ON -> sprites.riderTumbleHeadonRivals
        CrashType.LOWSIDE -> sprites.riderTumbleLowsideRivals
    }
    if (crashLiveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, crashLiveries.size)
        val candidate = crashLiveries[idx]
        if (candidate != null) return candidate
    }
    val liveries = sprites.riderTumbleRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderTumblePlayer
}

private fun resolveRiderGetupSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip? {
    if (isSelf) return sprites.riderGetupPlayer
    if (biker.isPolice) return sprites.policeGetupSheet
    val liveries = sprites.riderGetupRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderGetupPlayer
}

private fun resolveRiderRemountSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip? {
    if (isSelf) return sprites.riderRemountPlayer
    if (biker.isPolice && sprites.policeRemountSheet != null) return sprites.policeRemountSheet
    val liveries = sprites.riderRemountRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderRemountPlayer
}

private fun resolveRiderRunSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip? {
    val runningSideways = abs(biker.runBackDirX) > 0.35f && abs(biker.runBackDirZ) < 18f
    val runningTowardCamera = !runningSideways && biker.runBackDirZ < -4f
    if (biker.isPolice) {
        return when {
            runningSideways -> sprites.policeRunSideSheet ?: sprites.policeRunSheet
            runningTowardCamera -> sprites.policeRunBackSheet ?: sprites.policeRunSheet
            else -> sprites.policeRunSheet
        }
    }
    if (isSelf) {
        return when {
            runningSideways -> sprites.riderRunSidePlayer ?: sprites.riderRunPlayer
            runningTowardCamera -> sprites.riderRunBackPlayer ?: sprites.riderRunPlayer
            else -> sprites.riderRunPlayer
        }
    }
    val liveries = when {
        runningSideways && sprites.riderRunSideRivals.isNotEmpty() -> sprites.riderRunSideRivals
        runningTowardCamera && sprites.riderRunBackRivals.isNotEmpty() -> sprites.riderRunBackRivals
        else -> sprites.riderRunRivals
    }
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return when {
        runningSideways -> sprites.riderRunSidePlayer ?: sprites.riderRunPlayer
        runningTowardCamera -> sprites.riderRunBackPlayer ?: sprites.riderRunPlayer
        else -> sprites.riderRunPlayer
    }
}

private fun resolveBikerTurnSlowSheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) return sprites.riderTurnSlowPlayer ?: sprites.playerLeanSheet
    if (biker.isPolice) return sprites.policeTurnSlowSheet ?: sprites.policeLeanSheet ?: sprites.playerLeanSheet
    val liveries = sprites.riderTurnSlowRivals
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderTurnSlowPlayer ?: resolveBikerLeanSheet(sprites, biker, isSelf)
}

private fun resolveBikerVictorySheet(
    sprites: WorldSpriteBundle,
    biker: Biker,
    isSelf: Boolean
): SpriteSheetStrip {
    if (isSelf) return sprites.riderVictorySheet ?: sprites.playerLeanSheet
    if (biker.isPolice && sprites.policeLeanSheet != null) return sprites.policeLeanSheet
    val liveries = sprites.rivalVictorySheets
    if (liveries.isNotEmpty()) {
        val idx = resolveRivalLiveryIndex(biker.id, liveries.size)
        val candidate = liveries[idx]
        if (candidate != null) return candidate
    }
    return sprites.riderVictorySheet ?: resolveBikerLeanSheet(sprites, biker, isSelf)
}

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
    isNight: Boolean = false,
    theme: TrackTheme = TrackTheme.ALPINE_VALLEY
) {
    if (distanceAlpha <= 0.02f || scale < 0.016f) return
    val s = scale.coerceIn(0.014f, 3.0f)
    if (166f * s < 2.5f) return

    if (biker.combatAction == CombatAction.WIPEOUT) {
        drawDetailedWipeout(x, y, s, biker, isSelf, sprites, fogFactor, fogColor, distanceAlpha, isNight)
        return
    }

    val remountAlpha = if (biker.combatAction == CombatAction.REMOUNTING) {
        if (((biker.combatTimer * 10f).toInt() % 2) == 0) 0.82f else 1f
    } else 1f

    val motion = resolveCombatAndLeanMotion(biker, s, isSelf)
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

    // When using the pre-leaned 6-column (player/rivals) or 5-column (police) 3D-to-2D sprite pose, apply only residual bank so it doesn't double-tilt
    val baseTiltDeg = when {
        motion.sheetKind == BikerSheetKind.LEAN -> {
            val leanStep = if (biker.isPolice) 0.25f else 0.20f
            val signedFrameLean = (if (motion.flipX) -motion.frameIndex else motion.frameIndex) * leanStep
            val residualDeg = ((biker.lean - signedFrameLean) * 20f).coerceIn(-4f, 4f)
            (residualDeg + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-24f, 24f)
        }
        motion.sheetKind == BikerSheetKind.TURN_SLOW -> {
            (motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-12f, 12f)
        }
        motion.sheetKind == BikerSheetKind.WHEELIE ||
            motion.sheetKind == BikerSheetKind.TUCK ||
            motion.sheetKind == BikerSheetKind.BRAKE ||
            motion.sheetKind == BikerSheetKind.JUMP -> {
            (biker.lean * 7.5f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-16f, 16f)
        }
        motion.sheetKind == BikerSheetKind.HIT -> {
            (staggerExtraDeg * 0.35f + slipJitterDeg).coerceIn(-14f, 14f)
        }
        motion.sheetKind == BikerSheetKind.VICTORY -> {
            (motion.extraTiltDeg + staggerExtraDeg).coerceIn(-12f, 12f)
        }
        motion.sheetKind == BikerSheetKind.PUNCH || motion.sheetKind == BikerSheetKind.KICK -> {
            (biker.lean * 4.5f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-22f, 22f)
        }
        pose == BikerPose.STAND || pose == BikerPose.FOOT_LIFT -> {
            (biker.lean * 6f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-18f, 18f)
        }
        pose == BikerPose.LEAN -> {
            val excessLean = biker.lean - sign(biker.lean) * 0.24f
            (excessLean * 9f + staggerExtraDeg + slipJitterDeg).coerceIn(-22f, 22f)
        }
        pose == BikerPose.DEEP_LEAN -> {
            val extraDeep = (abs(biker.lean) - 0.68f).coerceAtLeast(0f) * sign(biker.lean) * 6.5f
            (extraDeep + staggerExtraDeg + slipJitterDeg).coerceIn(-18f, 18f)
        }
        pose == BikerPose.PUNCH_MID || pose == BikerPose.PUNCH ||
            pose == BikerPose.KICK_MID || pose == BikerPose.KICK -> {
            (biker.lean * 5f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-22f, 22f)
        }
        else -> (biker.lean * 15f + motion.extraTiltDeg + staggerExtraDeg + slipJitterDeg).coerceIn(-30f, 30f)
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

    // Always render dynamic grounded contact shadow on asphalt so it responds to lean angle and stays pinned during jumps
    val activeSheetHasBakedShadow = false

    // 1. Dynamic grounded contact shadow on asphalt (silhouette shadow is drawn in the sprite pass; keep fast oval only for tiny horizon dots)
    val airborneScale = (1f - biker.airborneHeight * 0.28f).coerceIn(0.45f, 1f)
    val airborneAlpha = (1f - biker.airborneHeight * 0.35f).coerceIn(0.30f, 1f)
    if (!activeSheetHasBakedShadow && isHorizonTiny) {
        drawOval(
            color = Color(0x88000000).copy(alpha = 0.45f * effectiveAlpha * airborneAlpha),
            topLeft = Offset(renderX - 28f * s * airborneScale, y - 6f * s * airborneScale),
            size = Size(56f * s * airborneScale, 12f * s * airborneScale)
        )
    }
    if (!isFarDistant) {
        // Extra grounded boot contact shadow only when rendering legacy non-baked sprites
        if (!activeSheetHasBakedShadow && (pose == BikerPose.STAND || (pose == BikerPose.FOOT_LIFT && biker.leftFootPlant > 0.45f))) {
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

        // 2. Wet puddle water splash erupting from tires (animated 4-frame img_sheet_water_splash, grounded only)
        if (biker.airborneHeight <= 0.06f && (biker.inPuddleTimer > 0f || biker.inPuddleSpray > 0.05f)) {
            val splashIntensity = max(
                biker.inPuddleSpray,
                (biker.inPuddleTimer / 0.28f).coerceIn(0f, 1f)
            ).coerceIn(0f, 1f)
            val splashSheet = sprites?.waterSplashSheet
            if (splashSheet != null && splashSheet.frameWidth > 0 && splashSheet.frameHeight > 0 && splashIntensity > 0.04f) {
                val framePhase = ((biker.wheelPhase * 1.45f) % splashSheet.frameCount + splashSheet.frameCount) % splashSheet.frameCount
                val splashFrame = framePhase.toInt().coerceIn(0, splashSheet.frameCount - 1)
                val splashH = (96f + 26f * splashIntensity) * s
                val splashW = splashH * (splashSheet.frameWidth.toFloat() / splashSheet.frameHeight.toFloat())
                val dstW = splashW.roundToInt().coerceAtLeast(1)
                val dstH = splashH.roundToInt().coerceAtLeast(1)
                val splashAlpha = (splashIntensity * 0.92f * effectiveAlpha).coerceIn(0f, 0.95f)
                drawImage(
                    image = splashSheet.bitmap,
                    srcOffset = IntOffset(splashFrame * splashSheet.frameWidth, 0),
                    srcSize = IntSize(splashSheet.frameWidth, splashSheet.frameHeight),
                    dstOffset = IntOffset((renderX - dstW * 0.5f).roundToInt(), (y - dstH + 10f * s).roundToInt()),
                    dstSize = IntSize(dstW, dstH),
                    alpha = splashAlpha
                )
            } else if (splashIntensity > 0.05f) {
                val sprayAlpha = (splashIntensity * 0.72f).coerceIn(0f, 0.75f)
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
    }

    // 2.5 Projected volumetric warm-white headlight cone on dark wet night asphalt (additive Screen blend)
    if (isNight && !isFarDistant && biker.combatAction != CombatAction.WIPEOUT && biker.speed > 2f) {
        val beamLen = (if (isSelf) 195f else 145f) * s
        val beamNearW = 16f * s
        val beamFarW = (if (isSelf) 80f else 58f) * s
        val beamShiftX = (biker.lean * 28f + roadCurve * 22f) * s
        val beamTopY = (y - beamLen).coerceAtLeast(horizonY + 4f)
        if (y - beamTopY > 12f) {
            scratchMirrorPath.rewind()
            scratchMirrorPath.moveTo(renderX - beamNearW, y - 6f * s)
            scratchMirrorPath.lineTo(renderX + beamNearW, y - 6f * s)
            scratchMirrorPath.lineTo(renderX + beamShiftX + beamFarW, beamTopY)
            scratchMirrorPath.lineTo(renderX + beamShiftX - beamFarW, beamTopY)
            scratchMirrorPath.close()
            drawPath(
                path = scratchMirrorPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0x26FFF9C4).copy(alpha = 0.22f * effectiveAlpha),
                        Color(0x48FFFDE7).copy(alpha = (if (isSelf) 0.36f else 0.24f) * effectiveAlpha)
                    ),
                    startY = beamTopY,
                    endY = y - 4f * s
                ),
                blendMode = BlendMode.Screen
            )
            // Tight inner volumetric core shaft for authentic rain-mist scatter
            if (isSelf) {
                scratchMirrorPath.rewind()
                scratchMirrorPath.moveTo(renderX - beamNearW * 0.45f, y - 8f * s)
                scratchMirrorPath.lineTo(renderX + beamNearW * 0.45f, y - 8f * s)
                scratchMirrorPath.lineTo(renderX + beamShiftX + beamFarW * 0.38f, beamTopY)
                scratchMirrorPath.lineTo(renderX + beamShiftX - beamFarW * 0.38f, beamTopY)
                scratchMirrorPath.close()
                drawPath(
                    path = scratchMirrorPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x22FFFFFF).copy(alpha = 0.24f * effectiveAlpha)),
                        startY = beamTopY,
                        endY = y - 6f * s
                    ),
                    blendMode = BlendMode.Screen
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

    // Subtle sprung chassis pitch: rear suspension squat on Nitro/hard launch, forward nose-dive on braking
    val suspensionScaleY = when {
        biker.combatAction == CombatAction.WIPEOUT -> 1f
        biker.isNitroActive && biker.speed > 50f -> 0.972f
        biker.isBraking && biker.speed > 35f -> 1.024f
        else -> 1f
    }
    val suspensionScaleX = when {
        biker.combatAction == CombatAction.WIPEOUT -> 1f
        biker.isNitroActive && biker.speed > 50f -> 1.018f
        biker.isBraking && biker.speed > 35f -> 0.986f
        else -> 1f
    }

    withTransform({
        translate(left = renderX, top = y + bounceY)
        if (perspMatrix != null) {
            transform(perspMatrix)
        }
        rotate(degrees = baseTiltDeg, pivot = Offset.Zero)
        if (suspensionScaleY != 1f || flipX) {
            scale(
                scaleX = (if (flipX) -1f else 1f) * suspensionScaleX,
                scaleY = suspensionScaleY,
                pivot = Offset.Zero
            )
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
                isFarDistant = isFarDistant,
                sheetKind = motion.sheetKind,
                frameIndex = motion.frameIndex,
                groundY = y,
                horizonY = horizonY,
                theme = theme
            )
            if (!isFarDistant || biker.combatAction != CombatAction.NONE) {
                drawCombatActionFx(biker, pose, renderS, sprites, isSelf)
            }
        } else {
            drawFallbackVectorBiker(biker, renderS, isSelf, effectiveAlpha)
        }
    }

    // 4. Stagger friction sparks when kicked sideways or rear-ended (additive Plus glow)
    if (!isFarDistant && biker.combatAction == CombatAction.HIT_STAGGER &&
        biker.hitReactionType == HitReactionType.KICK_SHOVE && abs(staggerExtraDeg) > 10f
    ) {
        val sparkSide = if (staggerExtraDeg > 0) 1f else -1f
        val sparkX = renderX + sparkSide * 34f * s
        val sparkY = y - 10f * s
        val sparkSheet = sprites?.sparkBurstSheet
        if (sparkSheet != null) {
            val fIdx = ((biker.wheelPhase * 1.8f).toInt() and 3).coerceIn(0, sparkSheet.frameCount - 1)
            val burstPx = (66f * s).roundToInt().coerceAtLeast(1)
            drawImage(
                image = sparkSheet.bitmap,
                srcOffset = IntOffset(fIdx * sparkSheet.frameWidth, 0),
                srcSize = IntSize(sparkSheet.frameWidth, sparkSheet.frameHeight),
                dstOffset = IntOffset((sparkX - burstPx * 0.5f).roundToInt(), (sparkY - burstPx * 0.5f).roundToInt()),
                dstSize = IntSize(burstPx, burstPx),
                alpha = 0.94f * effectiveAlpha,
                blendMode = BlendMode.Plus,
                filterQuality = FilterQuality.Medium
            )
        } else {
            for (k in 0..4) {
                val ang = (k - 2) * 0.35f
                drawLine(
                    color = if (k % 2 == 0) Color(0xFFFFF59D) else Color(0xFFFF6D00),
                    start = Offset(sparkX, sparkY),
                    end = Offset(sparkX + sparkSide * (12f + k * 3.5f) * s, sparkY - (7f + ang * 12f) * s),
                    strokeWidth = 2.2f * s,
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus
                )
            }
        }
    }

    // 4.5 Side-by-side fairing rubbing sparks at touching flank without pushing bikes apart
    if (!isFarDistant && biker.rubTimer > 0.01f && abs(biker.rubSide) > 0.5f && biker.speed > 20f) {
        val flankX = renderX + biker.rubSide * 22f * s
        val flankY = y - 48f * s
        val sparkSheet = sprites?.sparkBurstSheet
        if (sparkSheet != null) {
            val fIdx = (((biker.wheelPhase * 2.2f + biker.rubTimer * 18f).toInt()) and 3).coerceIn(0, sparkSheet.frameCount - 1)
            val burstPx = (56f * s).roundToInt().coerceAtLeast(1)
            drawImage(
                image = sparkSheet.bitmap,
                srcOffset = IntOffset(fIdx * sparkSheet.frameWidth, 0),
                srcSize = IntSize(sparkSheet.frameWidth, sparkSheet.frameHeight),
                dstOffset = IntOffset((flankX - burstPx * 0.5f).roundToInt(), (flankY - burstPx * 0.5f).roundToInt()),
                dstSize = IntSize(burstPx, burstPx),
                alpha = 0.90f * effectiveAlpha,
                blendMode = BlendMode.Plus,
                filterQuality = FilterQuality.Medium
            )
        } else {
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
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Plus
                    )
                }
            }
        }
    }

    // 5. Compact overhead rival health bar so combat damage progress is immediately readable
    if (!isSelf && !isFarDistant && !biker.finished && biker.combatAction != CombatAction.WIPEOUT &&
        (biker.health < biker.maxHealth - 0.5f || biker.hitReactionTimer > 0f || s >= 0.62f)
    ) {
        val hpRatio = (biker.health / biker.maxHealth.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val barW = (52f * s).coerceIn(28f, 64f)
        val barH = (5.5f * s).coerceIn(3.5f, 6.5f)
        val barLeft = renderX - barW * 0.5f
        val barTop = y - 168f * renderS
        val fillCol = when {
            hpRatio > 0.45f -> Color(0xFF00E676)
            hpRatio > 0.22f -> Color(0xFFFFD600)
            else -> Color(0xFFFF1744)
        }
        val borderCol = if (biker.hitReactionTimer > 0f) Color(0xFFFF3D00) else Color(0xFFE0E6ED)

        drawRect(
            color = Color(0xCC0B0E14).copy(alpha = 0.85f * effectiveAlpha),
            topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
            size = Size(barW + 3f, barH + 3f)
        )
        if (hpRatio > 0.01f) {
            drawRect(
                color = fillCol.copy(alpha = effectiveAlpha),
                topLeft = Offset(barLeft, barTop),
                size = Size(barW * hpRatio, barH)
            )
        }
        drawRect(
            color = borderCol.copy(alpha = 0.90f * effectiveAlpha),
            topLeft = Offset(barLeft - 1.5f, barTop - 1.5f),
            size = Size(barW + 3f, barH + 3f),
            style = Stroke(width = 1.2f)
        )
    }
}

/**
 * 5-beat smooth melee animation timeline:
 * [0.00..0.21] Wind-up/chamber frame + anticipation counter-tilt
 * [0.21..0.70] Snap full extension + forward strike lean & lunge
 * [0.70..0.90] Mid-retract chamber fold-back
 * [0.90..1.00] Smooth settle back to neutral stance
 */
private fun resolveCombatAndLeanMotion(biker: Biker, s: Float, isSelf: Boolean): CombatMotionState {
    // Top-3-only finish victory hand-raise celebration; 4th place and below keep normal riding lean sheet
    if (biker.finished && !biker.isPolice && biker.finishRank in 1..3) {
        val t = biker.finishAnimTimer
        val (tiltDeg, shiftX, scaleMul) = when (biker.finishRank) {
            1 -> Triple(sin(t * 6.2f) * 3.0f, sin(t * 6.2f) * 2.0f * s, 1.020f)
            2 -> Triple(-1.8f + sin(t * 5.2f) * 2.0f, -1.0f * s, 1.010f)
            else -> Triple(sin(t * 6.5f) * 1.4f, 0f, 1.005f)
        }
        val victoryFrame = (((t * 6.0f).toInt() % 4) + 4) % 4
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = tiltDeg,
            extraShiftX = shiftX,
            scaleMultiplier = scaleMul,
            sheetKind = BikerSheetKind.VICTORY,
            frameIndex = victoryFrame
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

        // 4-frame 3D punch/kick sheets: 0 = wind-up, 1 = mid-extension, 2 = full strike, 3 = retract
        val frameIdx = when {
            progress < 0.18f -> 0
            progress < 0.34f -> 1
            progress < 0.68f -> 2
            else -> 3
        }
        val pose = when (frameIdx) {
            2 -> if (isKick) BikerPose.KICK else BikerPose.PUNCH
            else -> if (isKick) BikerPose.KICK_MID else BikerPose.PUNCH_MID
        }
        val tiltDeg: Float
        val shiftX: Float
        val scaleMul: Float
        when {
            progress < 0.18f -> {
                val u = sin((progress / 0.18f) * Math.PI * 0.5).toFloat()
                tiltDeg = -attackDir * 4.5f * u
                shiftX = -attackDir * 3.0f * s * u
                scaleMul = 1f - 0.015f * u
            }
            progress < 0.34f -> {
                val u = ((progress - 0.18f) / 0.16f).coerceIn(0f, 1f)
                tiltDeg = attackDir * lerpFloat(-4.5f, 4.0f, u)
                shiftX = attackDir * lerpFloat(-3.0f, 3.5f, u) * s
                scaleMul = lerpFloat(0.985f, 1.022f, u)
            }
            progress < 0.68f -> {
                val u = ((progress - 0.34f) / 0.34f).coerceIn(0f, 1f)
                val peak = 1f - u * 0.30f
                tiltDeg = attackDir * (if (isKick) 2.5f else 5.2f) * peak
                shiftX = attackDir * 5.2f * s * peak
                scaleMul = 1f + 0.032f * peak
            }
            else -> {
                val u = 1f - ((progress - 0.68f) / 0.32f).coerceIn(0f, 1f)
                tiltDeg = attackDir * (if (isKick) 1.5f else 2.8f) * u
                shiftX = attackDir * 2.4f * s * u
                scaleMul = 1f + 0.014f * u
            }
        }
        return CombatMotionState(
            pose = pose,
            flipX = flipX,
            extraTiltDeg = tiltDeg,
            extraShiftX = shiftX,
            scaleMultiplier = scaleMul,
            sheetKind = if (isKick) BikerSheetKind.KICK else BikerSheetKind.PUNCH,
            frameIndex = frameIdx
        )
    }

    if ((biker.combatAction == CombatAction.HIT_STAGGER || biker.hitReactionTimer > 0.01f) &&
        biker.combatAction != CombatAction.REMOUNTING &&
        biker.combatAction != CombatAction.WIPEOUT
    ) {
        val hitDir = if (biker.hitReactionDir != 0f) biker.hitReactionDir else if (biker.staggerDir >= 0f) 1f else -1f
        val hitFlipX = hitDir < 0f
        val dur = biker.hitReactionDuration.coerceAtLeast(0.15f)
        val p = (1f - (biker.hitReactionTimer / dur)).coerceIn(0f, 1f)
        val hitFrame = when (biker.hitReactionType) {
            HitReactionType.PUNCH_HEAD, HitReactionType.WEAPON_SMACK -> if (p < 0.52f) 0 else 1
            else -> 2
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = hitFlipX,
            extraTiltDeg = 0f,
            extraShiftX = hitDir * (if (hitFrame == 2) 5.5f else 2.5f) * s * (1f - p * 0.5f),
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.HIT,
            frameIndex = hitFrame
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
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.LEAN,
            frameIndex = 0
        )
    }

    val absLean = abs(biker.lean).coerceIn(0f, 1f)
    val leanFlipX = biker.lean < -0.06f
    val leanDir = if (biker.lean < 0f) -1f else 1f

    // Low-speed turning animation (18/34/48 deg handlebar pivot + inner foot brace) once moving >= 1.8 km/h
    if (biker.speed in 1.8f..40f && absLean >= 0.14f) {
        val slowCol = ((absLean - 0.14f) / 0.86f * 2f).roundToInt().coerceIn(0, 2)
        val slowPose = if (slowCol >= 2) BikerPose.DEEP_LEAN else BikerPose.LEAN
        return CombatMotionState(
            pose = slowPose,
            flipX = leanFlipX,
            extraTiltDeg = 0f,
            extraShiftX = leanDir * (slowCol + 1) * 1.4f * s,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.TURN_SLOW,
            frameIndex = slowCol
        )
    }

    // Idle / starting grid / standing: ALWAYS use 3D lean sheet col 0, row 0 (never fall back to legacy white sprites)
    if (biker.leftFootPlant >= 0.58f && biker.speed < 1.8f) {
        return CombatMotionState(
            pose = BikerPose.STAND,
            flipX = false,
            extraTiltDeg = -biker.leftFootPlant * 2.4f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.LEAN,
            frameIndex = 0
        )
    }
    if (biker.leftFootPlant >= 0.10f && absLean < 0.14f) {
        return CombatMotionState(
            pose = BikerPose.FOOT_LIFT,
            flipX = false,
            extraTiltDeg = -biker.leftFootPlant * 2.4f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.LEAN,
            frameIndex = 0
        )
    }

    if (isSelf && biker.airborneHeight > 0.035f) {
        val jumpFrame = when {
            biker.airborneVelY > 1.15f -> 0
            biker.airborneVelY > 0.15f -> 1
            biker.airborneVelY >= -0.55f -> 2
            else -> 3
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = biker.lean * 7f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.JUMP,
            frameIndex = jumpFrame
        )
    }

    if (isSelf && biker.brakeDiveAmount > 0.25f && absLean < 0.36f) {
        val brakeFrame = when {
            biker.brakeDiveAmount < 0.45f -> 0
            biker.brakeDiveAmount < 0.72f -> 1
            else -> ((biker.wheelPhase * 1.6f).toInt() and 1) + 2
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = 0f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.BRAKE,
            frameIndex = brakeFrame
        )
    }

    if (isSelf && biker.wheelieAmount > 0.28f && absLean < 0.30f) {
        val wheelieFrame = when {
            biker.wheelieAmount < 0.48f -> 0
            biker.wheelieAmount < 0.74f -> 1
            else -> ((biker.wheelPhase * 1.4f).toInt() and 1) + 2
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = 0f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.WHEELIE,
            frameIndex = wheelieFrame
        )
    }

    if (isSelf && biker.aeroTuckAmount > 0.30f && absLean < 0.26f) {
        val tuckFrame = when {
            biker.aeroTuckAmount < 0.52f -> 0
            biker.aeroTuckAmount < 0.78f -> 1
            else -> ((biker.wheelPhase * 1.8f).toInt() and 1) + 2
        }
        return CombatMotionState(
            pose = BikerPose.BASE,
            flipX = false,
            extraTiltDeg = 0f,
            extraShiftX = 0f,
            scaleMultiplier = 1f,
            sheetKind = BikerSheetKind.TUCK,
            frameIndex = tuckFrame
        )
    }

    val isDeep = biker.deepLean >= 0.45f && absLean > 0.35f
    val maxLeanCol = if (biker.isPolice) 4 else 5
    val deepBias = if (biker.isPolice) 0.4f else 0.5f
    val leanCol = (absLean * maxLeanCol.toFloat() + if (isDeep) deepBias else 0f)
        .roundToInt()
        .coerceIn(0, maxLeanCol)
    val leanColFlipX = biker.lean < -0.06f && leanCol > 0
    val leanPose = when {
        isDeep || leanCol >= maxLeanCol -> BikerPose.DEEP_LEAN
        absLean > 0.24f -> BikerPose.LEAN
        else -> BikerPose.BASE
    }
    return CombatMotionState(
        pose = leanPose,
        flipX = leanColFlipX,
        extraTiltDeg = 0f,
        extraShiftX = if (isDeep) leanDir * 4.5f * s * biker.deepLean else 0f,
        scaleMultiplier = if (isDeep) 1f + 0.015f * biker.deepLean else 1f,
        sheetKind = BikerSheetKind.LEAN,
        frameIndex = leanCol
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
    isFarDistant: Boolean = false,
    sheetKind: BikerSheetKind = BikerSheetKind.NONE,
    frameIndex: Int = 0,
    groundY: Float = 0f,
    horizonY: Float = 0f,
    theme: TrackTheme = TrackTheme.ALPINE_VALLEY
) {
    val sheet = when (sheetKind) {
        BikerSheetKind.LEAN -> resolveBikerLeanSheet(sprites, biker, isSelf)
        BikerSheetKind.TURN_SLOW -> resolveBikerTurnSlowSheet(sprites, biker, isSelf)
        BikerSheetKind.WHEELIE -> resolveBikerWheelieSheet(sprites, isSelf)
        BikerSheetKind.TUCK -> resolveBikerTuckSheet(sprites, isSelf)
        BikerSheetKind.BRAKE -> resolveBikerBrakeSheet(sprites, isSelf)
        BikerSheetKind.JUMP -> resolveBikerJumpSheet(sprites, isSelf)
        BikerSheetKind.VICTORY -> resolveBikerVictorySheet(sprites, biker, isSelf)
        BikerSheetKind.PUNCH -> resolveBikerPunchSheet(sprites, biker, isSelf)
        BikerSheetKind.KICK -> resolveBikerKickSheet(sprites, biker, isSelf)
        BikerSheetKind.HIT -> resolveBikerHitSheet(sprites, biker, isSelf)
        BikerSheetKind.NONE -> resolveBikerLeanSheet(sprites, biker, isSelf)
    }
    val clampedFrame = frameIndex.coerceIn(0, sheet.frameCount - 1)
    val rowIndex = if (sheet.rowCount > 1 && biker.speed > 0.5f) {
        val twoPi = (2.0 * Math.PI).toFloat()
        val spinPhase = biker.wheelPhase * 1.85f
        val wrapped = ((spinPhase % twoPi) + twoPi) % twoPi
        (((wrapped / twoPi) * sheet.rowCount).toInt() % sheet.rowCount)
            .coerceIn(0, sheet.rowCount - 1)
    } else 0
    val sheetHasBakedWheelSpin = sheet.rowCount > 1 || sheetKind != BikerSheetKind.LEAN
    val bmp: ImageBitmap = sheet.bitmap
    val srcOffset = IntOffset(clampedFrame * sheet.frameWidth, rowIndex * sheet.frameHeight)
    val srcSize = IntSize(sheet.frameWidth, sheet.frameHeight)
    val targetH = (if (biker.isPolice) 204f else 176f) * s
    val groundPinOffsetY = if (sheet.hasBakedShadow) {
        val margins = sheet.frameBottomMarginNorm
        val marginNorm = if (margins != null && clampedFrame in margins.indices) margins[clampedFrame] else 0.025f
        targetH * marginNorm
    } else 0f
    // Full-color 3D-to-2D livery sheets preserve realistic colors, tires, chrome exhausts, and dark boots (ZERO monochrome tinting)
    val baseTint: Color? = null

    val fogBlend = (fogFactor * 0.56f).coerceIn(0f, 0.65f)
    val colorFilter = when {
        fogBlend > 0.04f -> {
            val mixedTint = lerpColor(baseTint ?: Color.White, fogColor, fogBlend)
            ColorFilter.tint(mixedTint, BlendMode.Modulate)
        }
        baseTint != null -> ColorFilter.tint(baseTint, BlendMode.Modulate)
        else -> null
    }

    val aspect = srcSize.width.toFloat() / srcSize.height.toFloat()
    val targetW = targetH * aspect

    val dstW = targetW.roundToInt().coerceAtLeast(1)
    val dstH = targetH.roundToInt().coerceAtLeast(1)

    // Nitro Exhaust Flame Plumes behind muffler (animated 4-frame Mach-diamond plasma sheet + additive glow)
    if (!isFarDistant && biker.isNitroActive) {
        val flameH = if (sheetKind == BikerSheetKind.LEAN) {
            (62f - abs(biker.lean.coerceIn(-1f, 1f)) * 12f) * s
        } else {
            62f * s
        }
        val mufflerX: Float
        val mufflerY: Float
        if (sheetKind == BikerSheetKind.LEAN) {
            val theta = abs(biker.lean.coerceIn(-1f, 1f)) * 0.65f
            val cosT = cos(theta)
            val sinT = sin(theta)
            mufflerX = (20f * cosT + 36f * sinT) * s
            mufflerY = (20f * sinT - 36f * cosT) * s
        } else {
            mufflerX = if (pose == BikerPose.LEAN || pose == BikerPose.DEEP_LEAN) 26f * s else 20f * s
            mufflerY = -36f * s
        }
        val nitroSheet = sprites.nitroFlameSheet
        if (nitroSheet != null) {
            val fIdx = ((biker.wheelPhase * 1.45f).toInt() and 3).coerceIn(0, nitroSheet.frameCount - 1)
            val aspect = nitroSheet.frameWidth.toFloat() / nitroSheet.frameHeight.toFloat().coerceAtLeast(1f)
            val flameW = flameH * aspect * 0.92f
            val dstW = flameW.roundToInt().coerceAtLeast(1)
            val dstH = flameH.roundToInt().coerceAtLeast(1)
            // Additive cyan plasma illumination halo around muffler exit
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x8880D8FF).copy(alpha = 0.72f * spriteAlpha), Color(0x332979FF).copy(alpha = 0.42f * spriteAlpha), Color.Transparent),
                    center = Offset(mufflerX, mufflerY + flameH * 0.28f),
                    radius = flameW * 1.08f
                ),
                radius = flameW * 1.08f,
                center = Offset(mufflerX, mufflerY + flameH * 0.28f),
                blendMode = BlendMode.Plus
            )
            drawImage(
                image = nitroSheet.bitmap,
                srcOffset = IntOffset(fIdx * nitroSheet.frameWidth, 0),
                srcSize = IntSize(nitroSheet.frameWidth, nitroSheet.frameHeight),
                dstOffset = IntOffset((mufflerX - dstW * 0.5f).roundToInt(), (mufflerY - 4f * s).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = spriteAlpha,
                blendMode = BlendMode.Screen,
                filterQuality = FilterQuality.Medium
            )
        } else {
            drawOval(
                color = Color(0xFF2979FF).copy(alpha = 0.88f * spriteAlpha),
                topLeft = Offset(mufflerX - 6.5f * s, mufflerY),
                size = Size(13f * s, flameH * 0.65f),
                blendMode = BlendMode.Plus
            )
            drawOval(
                color = Color(0xFF80D8FF).copy(alpha = spriteAlpha),
                topLeft = Offset(mufflerX - 3.2f * s, mufflerY + 2f * s),
                size = Size(6.4f * s, flameH * 0.40f),
                blendMode = BlendMode.Plus
            )
        }
    } else if (!isFarDistant && isSelf && biker.combatAction != CombatAction.WIPEOUT && biker.speed > 92f && !biker.isBraking) {
        // Brief motorsport exhaust upshift backfire pop right at gear-shift speed bands (~112, 162, 212 km/h)
        val nearShift = (abs(biker.speed - 112f) < 2.2f) || (abs(biker.speed - 162f) < 2.5f) || (abs(biker.speed - 212f) < 2.8f)
        if (nearShift) {
            val popX = 20f * s
            val popY = -36f * s
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEEFFF59D), Color(0xBBFF6D00), Color.Transparent),
                    center = Offset(popX, popY + 8f * s),
                    radius = 18f * s
                ),
                radius = 18f * s,
                center = Offset(popX, popY + 8f * s),
                blendMode = BlendMode.Plus
            )
        }
    }

    val sunLocalSign = if (flipX) -1f else 1f
    val relightHighlight = if (flipX) 0.24f else 0.14f
    val relightShadow = if (flipX) 0.28f else 0.16f

    // Dynamic Neon Tokyo overhead specular rim-light pulse + biome-matched ground-bounce fill (Three-Point Lighting)
    val dynamicRimTint = if (isNight && !isFarDistant) {
        val gantryWave = sin(biker.z * 0.022f)
        when {
            gantryWave > 0.35f -> Color(0xFF80F0FF)
            gantryWave < -0.35f -> Color(0xFFFF80C8)
            else -> Color(0xFFB8D8FF)
        }
    } else null
    val biomeBounceFill = when (theme) {
        TrackTheme.ALPINE_VALLEY -> Color(0xFF7EA67E)
        TrackTheme.PACIFIC_COAST -> Color(0xFF8AC8D8)
        TrackTheme.DESERT_CANYON -> Color(0xFFD89460)
        TrackTheme.NEON_TOKYO -> if (dynamicRimTint != null) dynamicRimTint else Color(0xFF2888A8)
    }

    val availableLiftPx = bikerAvailableLiftPx(groundY, horizonY, (targetH - groundPinOffsetY).coerceAtLeast(0f))
    val airborneLiftY = if (biker.airborneHeight > 0.01f) {
        -visualAirborneLiftPx(biker.airborneHeight, 62f * s, availableLiftPx)
    } else 0f

    // True 2.5D Wet-Asphalt Planar Reflection on Neon Tokyo midnight highway (inverted sprite + emissive light pool)
    if (theme == TrackTheme.NEON_TOKYO && !isFarDistant && s >= 0.22f && biker.airborneHeight < 0.25f) {
        val reflFade = (1f - biker.airborneHeight * 3.2f).coerceIn(0f, 1f) * spriteAlpha
        val reflAlpha = (0.22f * reflFade).coerceIn(0f, 0.24f)
        if (reflAlpha > 0.02f) {
            withTransform({
                translate(left = 0f, top = groundPinOffsetY - airborneLiftY * 0.45f)
                scale(scaleX = 1.0f, scaleY = -0.34f, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = bmp,
                    srcOffset = srcOffset,
                    srcSize = srcSize,
                    dstOffset = IntOffset(-dstW / 2, -dstH),
                    dstSize = IntSize(dstW, dstH),
                    alpha = reflAlpha,
                    colorFilter = ColorFilter.tint(Color(0xFF96C8E8), BlendMode.Modulate),
                    filterQuality = FilterQuality.Medium
                )
            }
            // Wet-asphalt planar emissive reflection of tail/brake glow, Nitro plasma, and police strobes
            val reflCol = when {
                biker.isNitroActive -> Color(0xFF29B6F6)
                biker.isPolice -> if ((System.currentTimeMillis() / 200L) % 2L == 0L) Color(0xFFFF1744) else Color(0xFF2979FF)
                biker.isBraking -> Color(0xFFFF1744)
                else -> Color(0xFFD50032)
            }
            val reflGlowA = (if (biker.isBraking || biker.isNitroActive || biker.isPolice) 0.34f else 0.16f) * reflFade
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(reflCol.copy(alpha = reflGlowA), Color.Transparent),
                    center = Offset(0f, groundPinOffsetY + 20f * s),
                    radius = 34f * s
                ),
                topLeft = Offset(-34f * s, groundPinOffsetY + 2f * s),
                size = Size(68f * s, 38f * s),
                blendMode = BlendMode.Screen
            )
        }
    }

    // PCF-style 3-tier soft ground shadow:
    // 1) Feathered radial Contact Umbra directly beneath rear tire patch
    if (s >= 0.16f && biker.airborneHeight < 0.16f) {
        val aoAlpha = (0.58f * spriteAlpha * (1f - biker.airborneHeight * 5.2f).coerceIn(0f, 1f)).coerceIn(0f, 0.58f)
        if (aoAlpha > 0.03f) {
            drawOval(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF040608).copy(alpha = aoAlpha),
                        0.55f to Color(0xFF040608).copy(alpha = aoAlpha * 0.52f),
                        1.00f to Color.Transparent
                    ),
                    center = Offset(0f, groundPinOffsetY + 0.5f * s),
                    radius = 27f * s
                ),
                topLeft = Offset(-27f * s, groundPinOffsetY - 6.5f * s),
                size = Size(54f * s, 14f * s)
            )
        }
    }

    // 2) & 3) PCF-style Outer Soft Penumbra (widens & softens physically during hill hops) + Crisp Inner Core Silhouette
    // Dedicated police 3D LEAN/PUNCH/KICK sheets already include a soft baked ground shadow, so skip extra grounded silhouette smear.
    val policeBakedGroundShadow = biker.isPolice &&
        sheet.hasBakedShadow &&
        sheetKind != BikerSheetKind.HIT &&
        sheetKind != BikerSheetKind.TURN_SLOW &&
        biker.airborneHeight < 0.05f
    if (s >= 0.18f && !policeBakedGroundShadow) {
        val airH = biker.airborneHeight.coerceAtLeast(0f)
        val airborneScale = (1f - airH * 0.24f).coerceIn(0.45f, 1f)
        val airborneAlpha = (1f - airH * 0.36f).coerceIn(0.28f, 1f)
        val shadowAlpha = (0.44f * spriteAlpha * airborneAlpha).coerceIn(0f, 0.52f)
        if (shadowAlpha > 0.02f) {
            val penumbraSpread = 1.07f + (airH * 0.34f).coerceAtMost(0.32f)
            val sunShiftX = (-10f - airH * 14f) * s * sunLocalSign
            // Soft outer penumbra pass (slightly wider & softer)
            if (!isFarDistant) {
                withTransform({
                    translate(left = sunShiftX * 1.18f, top = groundPinOffsetY + 3.0f * s)
                    scale(scaleX = airborneScale * penumbraSpread, scaleY = 0.26f * airborneScale * penumbraSpread, pivot = Offset.Zero)
                }) {
                    drawImage(
                        image = bmp,
                        srcOffset = srcOffset,
                        srcSize = srcSize,
                        dstOffset = IntOffset(-dstW / 2, -dstH),
                        dstSize = IntSize(dstW, dstH),
                        alpha = shadowAlpha * 0.38f,
                        colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn),
                        filterQuality = FilterQuality.Medium
                    )
                }
            }
            // Tighter core shadow umbra pass
            withTransform({
                translate(left = sunShiftX, top = groundPinOffsetY + 2.0f * s)
                scale(scaleX = airborneScale, scaleY = 0.20f * airborneScale, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = bmp,
                    srcOffset = srcOffset,
                    srcSize = srcSize,
                    dstOffset = IntOffset(-dstW / 2, -dstH),
                    dstSize = IntSize(dstW, dstH),
                    alpha = shadowAlpha * 0.78f,
                    colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn),
                    filterQuality = FilterQuality.Medium
                )
            }
        }
    }

    // 2-frame directional combat motion-smear afterimage on peak PUNCH / KICK strikes
    if (!isFarDistant &&
        (sheetKind == BikerSheetKind.PUNCH || sheetKind == BikerSheetKind.KICK) &&
        clampedFrame in 1..2
    ) {
        val ghostDx = -7f * s
        val ghostCol = if (sheetKind == BikerSheetKind.KICK) Color(0xFFFFB74D) else Color(0xFFFFE082)
        withTransform({
            translate(left = ghostDx, top = groundPinOffsetY + airborneLiftY)
        }) {
            drawImage(
                image = bmp,
                srcOffset = srcOffset,
                srcSize = srcSize,
                dstOffset = IntOffset(-dstW / 2, -dstH),
                dstSize = IntSize(dstW, dstH),
                alpha = 0.22f * spriteAlpha,
                colorFilter = ColorFilter.tint(ghostCol, BlendMode.Modulate),
                filterQuality = FilterQuality.Medium
            )
        }
    }

    // Draw the pose PNG sprite anchored cleanly at rear tire contact patch (0, 0) with True 2.5D Three-Point Lighting
    if (groundPinOffsetY != 0f || airborneLiftY != 0f) {
        withTransform({
            translate(left = 0f, top = groundPinOffsetY + airborneLiftY)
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
                highlightStrength = if (dynamicRimTint != null) (relightHighlight + 0.08f) else relightHighlight,
                shadowStrength = relightShadow,
                srcOffset = srcOffset,
                srcSize = srcSize,
                rimTintColor = dynamicRimTint,
                bounceFillColor = biomeBounceFill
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
            highlightStrength = if (dynamicRimTint != null) (relightHighlight + 0.08f) else relightHighlight,
            shadowStrength = relightShadow,
            srcOffset = srcOffset,
            srcSize = srcSize,
            rimTintColor = dynamicRimTint,
            bounceFillColor = biomeBounceFill
        )
    }

    // Speed-synced rolling rear tire tread grooves (skip when 3D-to-2D sheet already has 4 raytraced wheel-spin rows)
    if (!sheetHasBakedWheelSpin && !isFarDistant && biker.speed > 0.8f) {
        drawSpinningRearTireOverlay(
            biker = biker,
            pose = pose,
            s = s,
            isPlayerLeanSheet = sheetKind == BikerSheetKind.LEAN
        )
    }

    // Road Rash weapon swing overlay (CHAIN, BATON, CROWBAR) attached to striking hand
    // Skip procedural weapon lines when a dedicated 3D weapon swing sheet is already rendered.
    val hasDedicatedWeaponSheet = (biker.isPolice && biker.weapon == WeaponType.BATON) ||
        (isSelf && when (biker.weapon) {
            WeaponType.CHAIN -> sprites.playerWeaponChainSheet != null
            WeaponType.CROWBAR -> sprites.playerWeaponCrowbarSheet != null
            WeaponType.BATON -> sprites.playerWeaponBatonSheet != null
            WeaponType.FISTS -> false
        })
    if (!isFarDistant &&
        biker.combatAction == CombatAction.WEAPON_ATTACK &&
        biker.weapon != WeaponType.FISTS &&
        !hasDedicatedWeaponSheet &&
        clampedFrame in 1..2
    ) {
        val handX = 48f * s
        val handY = (-122f + airborneLiftY) * s
        when (biker.weapon) {
            WeaponType.CHAIN -> {
                // Whipping steel chain links with motion arc
                for (link in 0..4) {
                    val lx = handX + (6f + link * 7.5f) * s
                    val ly = handY + sin(link * 0.85f) * 6f * s
                    drawCircle(
                        color = Color(0xFFB0BEC5).copy(alpha = spriteAlpha),
                        radius = 3.2f * s,
                        center = Offset(lx, ly)
                    )
                    drawCircle(
                        color = Color(0xFF37474F).copy(alpha = spriteAlpha),
                        radius = 1.4f * s,
                        center = Offset(lx, ly)
                    )
                }
            }
            WeaponType.BATON -> {
                // Police / tactical nightstick
                drawLine(
                    color = Color(0xFF1C222B).copy(alpha = spriteAlpha),
                    start = Offset(handX, handY),
                    end = Offset(handX + 34f * s, handY - 12f * s),
                    strokeWidth = 6.5f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF90A4AE).copy(alpha = 0.65f * spriteAlpha),
                    start = Offset(handX + 10f * s, handY - 4f * s),
                    end = Offset(handX + 32f * s, handY - 12f * s),
                    strokeWidth = 2.0f * s,
                    cap = StrokeCap.Round
                )
            }
            WeaponType.CROWBAR -> {
                // Heavy crimson-and-steel hooked crowbar
                drawLine(
                    color = Color(0xFFD32F2F).copy(alpha = spriteAlpha),
                    start = Offset(handX, handY),
                    end = Offset(handX + 36f * s, handY - 10f * s),
                    strokeWidth = 6.0f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFCFD8DC).copy(alpha = spriteAlpha),
                    start = Offset(handX + 32f * s, handY - 9f * s),
                    end = Offset(handX + 41f * s, handY - 2f * s),
                    strokeWidth = 5.0f * s,
                    cap = StrokeCap.Round
                )
            }
            WeaponType.FISTS -> Unit
        }
    }

    if ((sheetKind == BikerSheetKind.HIT || biker.isPolice) &&
        !isFarDistant &&
        biker.hitReactionTimer > 0f &&
        (biker.hitReactionType == HitReactionType.PUNCH_HEAD || biker.hitReactionType == HitReactionType.WEAPON_SMACK)
    ) {
        drawPunchImpactFlash(
            biker = biker,
            s = s,
            spriteAlpha = spriteAlpha,
            sprites = sprites
        )
    }

    // Compute exact tail-light & rear indicator coordinates matching the rendered sprite cell + lean + airborneLiftY
    val bikeLeanFrac = when (sheetKind) {
        BikerSheetKind.LEAN -> if (sheet.frameCount > 1) clampedFrame.toFloat() / (sheet.frameCount - 1f) else 0f
        BikerSheetKind.TURN_SLOW -> (clampedFrame + 1f) / (sheet.frameCount.coerceAtLeast(1).toFloat())
        BikerSheetKind.PUNCH, BikerSheetKind.KICK, BikerSheetKind.HIT, BikerSheetKind.VICTORY ->
            abs(biker.lean).coerceIn(0f, 1f) * 0.45f
        else -> 0f
    }
    val tailNormX: Float
    val tailNormY: Float
    when (sheetKind) {
        BikerSheetKind.LEAN -> {
            if (biker.isPolice) {
                tailNormX = bikeLeanFrac * 0.095f
                tailNormY = -0.445f + bikeLeanFrac * 0.053f
            } else {
                tailNormX = bikeLeanFrac * 0.108f
                tailNormY = -0.465f + bikeLeanFrac * 0.070f
            }
        }
        BikerSheetKind.TURN_SLOW -> {
            tailNormX = 0.024f + bikeLeanFrac * 0.032f
            tailNormY = -0.456f + bikeLeanFrac * 0.020f
        }
        BikerSheetKind.WHEELIE -> {
            tailNormX = 0.004f
            tailNormY = when (clampedFrame) {
                0 -> -0.470f
                1 -> -0.425f
                2 -> -0.392f
                else -> -0.396f
            }
        }
        BikerSheetKind.TUCK -> {
            tailNormX = 0.004f
            tailNormY = -0.458f
        }
        BikerSheetKind.BRAKE -> {
            tailNormX = 0.005f
            tailNormY = -0.475f - clampedFrame * 0.008f
        }
        BikerSheetKind.JUMP -> {
            tailNormX = 0.006f
            tailNormY = when (clampedFrame) {
                0 -> -0.420f
                1 -> -0.415f
                else -> -0.465f
            }
        }
        else -> {
            tailNormX = bikeLeanFrac * 0.060f
            tailNormY = -0.462f + bikeLeanFrac * 0.035f
        }
    }
    val lampBaseY = groundPinOffsetY + airborneLiftY
    val tailCenterX = tailNormX * targetW
    val tailCenterY = lampBaseY + tailNormY * targetH
    val tailCenter = Offset(tailCenterX, tailCenterY)

    // Flashing red/blue siren bloom on Police bike rear poles (tracks lean tilt & airborne lift, <= 2.5 Hz)
    if (biker.isPolice) {
        val blink = (System.currentTimeMillis() / 220L) % 2L == 0L
        val leftCol = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
        val rightCol = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
        val poleTilt = bikeLeanFrac * 0.42f
        val poleCenterX = bikeLeanFrac * 0.135f * targetW
        val poleCenterY = lampBaseY + (-0.605f + bikeLeanFrac * 0.068f) * targetH
        val poleHalfX = 0.088f * targetW * cos(poleTilt)
        val poleHalfY = 0.088f * targetH * sin(poleTilt) * 0.55f
        val leftPole = Offset(poleCenterX - poleHalfX, poleCenterY - poleHalfY)
        val rightPole = Offset(poleCenterX + poleHalfX, poleCenterY + poleHalfY)
        if (isFarDistant) {
            drawCircle(leftCol.copy(alpha = 0.56f * spriteAlpha), 14f * s, leftPole, blendMode = BlendMode.Plus)
            drawCircle(rightCol.copy(alpha = 0.56f * spriteAlpha), 14f * s, rightPole, blendMode = BlendMode.Plus)
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(leftCol.copy(alpha = 0.78f * spriteAlpha), Color.Transparent),
                    center = leftPole,
                    radius = 23f * s
                ),
                radius = 23f * s,
                center = leftPole,
                blendMode = BlendMode.Plus
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(rightCol.copy(alpha = 0.78f * spriteAlpha), Color.Transparent),
                    center = rightPole,
                    radius = 23f * s
                ),
                radius = 23f * s,
                center = rightPole,
                blendMode = BlendMode.Plus
            )
        }
    }

    // Brake light & tail light additive bloom anchored precisely to bike tail housing
    if (biker.isBraking && biker.combatAction != CombatAction.WIPEOUT) {
        if (isFarDistant) {
            drawCircle(
                color = Color(0xFFFF1744).copy(alpha = 0.85f * spriteAlpha),
                radius = 12f * s,
                center = tailCenter,
                blendMode = BlendMode.Plus
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xEEFF1744).copy(alpha = 0.90f * spriteAlpha), Color.Transparent),
                    center = tailCenter,
                    radius = 26f * s
                ),
                radius = 26f * s,
                center = tailCenter,
                blendMode = BlendMode.Plus
            )
            drawCircle(
                color = Color(0xFFFF8A80).copy(alpha = 0.95f * spriteAlpha),
                radius = 4.6f * s,
                center = tailCenter,
                blendMode = BlendMode.Plus
            )
        }
    } else if (isSelf && biker.speed > 5f && biker.combatAction != CombatAction.WIPEOUT) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x44FF1744), Color.Transparent),
                center = tailCenter,
                radius = 15f * s
            ),
            radius = 15f * s,
            center = tailCenter
        )
    }

    // Directional amber rear turn-signal indicator on turning side (<= 2.2 Hz blink, aligned to rear fender pods)
    if (!biker.isPolice &&
        biker.combatAction != CombatAction.WIPEOUT &&
        abs(biker.lean) > 0.28f &&
        (sheetKind == BikerSheetKind.LEAN || sheetKind == BikerSheetKind.TURN_SLOW)
    ) {
        val turnBlink = (System.currentTimeMillis() / 230L) % 2L == 0L
        if (turnBlink) {
            val sigTilt = bikeLeanFrac * 0.36f
            // Because outer transform already applies flipX for left turns, +X in local space is always the turning side.
            val sigCenter = Offset(
                x = tailCenterX + 0.066f * targetW * cos(sigTilt),
                y = tailCenterY + 0.026f * targetH + 0.045f * targetH * sin(sigTilt)
            )
            val sigAlpha = (0.86f * spriteAlpha).coerceIn(0f, 0.90f)
            if (isFarDistant) {
                drawCircle(
                    color = Color(0xFFFFAB00).copy(alpha = sigAlpha),
                    radius = 6f * s,
                    center = sigCenter,
                    blendMode = BlendMode.Plus
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFAB00).copy(alpha = sigAlpha),
                            Color(0xFFFF6D00).copy(alpha = sigAlpha * 0.38f),
                            Color.Transparent
                        ),
                        center = sigCenter,
                        radius = 14f * s
                    ),
                    radius = 14f * s,
                    center = sigCenter,
                    blendMode = BlendMode.Plus
                )
                drawCircle(
                    color = Color(0xFFFFE57F).copy(alpha = sigAlpha),
                    radius = 2.8f * s,
                    center = sigCenter,
                    blendMode = BlendMode.Plus
                )
            }
        }
    }

    // Progressive bike chassis damage visual cues (< 50% grey smoke, < 25% dark thick billows + sputter sparks < 3Hz)
    if (!isFarDistant && biker.combatAction != CombatAction.WIPEOUT && biker.maxBikeHealth > 0f) {
        drawBikeDamageSmokeFx(biker = biker, s = s, spriteAlpha = spriteAlpha)
    }
}

private fun DrawScope.drawBikeDamageSmokeFx(
    biker: Biker,
    s: Float,
    spriteAlpha: Float
) {
    val healthRatio = (biker.bikeHealth / biker.maxBikeHealth).coerceIn(0f, 1f)
    if (healthRatio >= 0.50f) return

    val severity = ((0.50f - healthRatio) / 0.50f).coerceIn(0f, 1f)
    val isCritical = healthRatio < 0.25f
    val tSec = (System.currentTimeMillis() % 100000L) * 0.001f + (biker.id.hashCode() and 0xFF) * 0.03f
    val smokeColor = if (isCritical) Color(0xFF282B30) else Color(0xFF9EA6B0)
    val sideDir = if (biker.lean >= 0f) -1f else 1f
    val originX = sideDir * 12f * s
    val originY = -48f * s

    for (i in 0 until 4) {
        val phase = (tSec * (if (isCritical) 1.55f else 1.1f) + i * 0.25f) % 1f
        val rise = phase * (38f + severity * 26f) * s
        val trailX = sideDir * (6f + phase * 18f) * s + sin(tSec * 3.8f + i * 1.7f) * 5f * s * phase
        val puffR = (6f + phase * (13f + severity * 9f)) * s
        val baseA = (0.28f + severity * 0.36f) * spriteAlpha
        val puffA = (sin(phase * Math.PI.toFloat()) * (1f - phase * 0.45f) * baseA).coerceIn(0f, 0.62f)
        if (puffA > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        smokeColor.copy(alpha = puffA),
                        smokeColor.copy(alpha = puffA * 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(originX + trailX, originY - rise),
                    radius = puffR
                ),
                radius = puffR,
                center = Offset(originX + trailX, originY - rise)
            )
        }
    }

    // Subtle < 3Hz overheat sputter flash & sparks when critically damaged (< 25% HP)
    if (isCritical) {
        val sputterCycle = (tSec * 2.2f) % 1f
        if (sputterCycle < 0.24f) {
            val burstP = sputterCycle / 0.24f
            val sparkA = ((1f - burstP) * 0.85f * spriteAlpha).coerceIn(0f, 0.9f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD54F).copy(alpha = sparkA * 0.72f), Color(0xFFFF6D00).copy(alpha = sparkA * 0.36f), Color.Transparent),
                    center = Offset(originX, originY + 2f * s),
                    radius = 12f * s
                ),
                radius = 12f * s,
                center = Offset(originX, originY + 2f * s),
                blendMode = BlendMode.Plus
            )
            val spStroke = (1.6f * s).coerceAtLeast(1f)
            drawLine(
                color = Color(0xFFFFE082).copy(alpha = sparkA),
                start = Offset(originX, originY),
                end = Offset(originX + sideDir * (8f + burstP * 14f) * s, originY + (3f + burstP * 10f) * s),
                strokeWidth = spStroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFF8F00).copy(alpha = sparkA * 0.9f),
                start = Offset(originX, originY + 2f * s),
                end = Offset(originX + sideDir * (4f + burstP * 11f) * s, originY - (4f + burstP * 8f) * s),
                strokeWidth = spStroke,
                cap = StrokeCap.Round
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
    s: Float,
    isPlayerLeanSheet: Boolean = false
) {
    val speedRatio = (biker.speed / biker.maxSpeed.coerceAtLeast(1f)).coerceIn(0f, 1.3f)
    // Anti-aliased sub-Nyquist cycle factor so wheel always visibly rolls downward cleanly at 60 FPS
    val treadPhase = (biker.wheelPhase * 0.22f) % 1f

    val tireTopY: Float
    val tireBotY = -2.5f * s
    val tireHalfW: Float
    val topLeanOffsetX: Float
    if (isPlayerLeanSheet) {
        val leanFrac = biker.lean.coerceIn(-1f, 1f)
        tireTopY = (-56f + abs(leanFrac) * 14f) * s
        tireHalfW = (10.2f - abs(leanFrac) * 1.5f) * s
        topLeanOffsetX = leanFrac * 20f * s
    } else {
        tireTopY = -56f * s
        tireHalfW = 10.2f * s
        topLeanOffsetX = when (pose) {
            BikerPose.DEEP_LEAN -> 11f * s
            BikerPose.LEAN -> 5.5f * s
            else -> 0f
        }
    }
    val tireH = tireBotY - tireTopY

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
            val minBlurX = min(0f, topLeanOffsetX) - tireHalfW
            val maxBlurX = max(0f, topLeanOffsetX) + tireHalfW
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF121417).copy(alpha = blurAlpha * 0.7f),
                        Color(0xFF2B2F36).copy(alpha = blurAlpha),
                        Color(0xFF3E444D).copy(alpha = blurAlpha * 0.9f),
                        Color(0xFF2B2F36).copy(alpha = blurAlpha),
                        Color(0xFF121417).copy(alpha = blurAlpha * 0.7f)
                    ),
                    startX = minBlurX,
                    endX = maxBlurX
                ),
                topLeft = Offset(minBlurX - 4f * s, tireTopY - 4f * s),
                size = Size((maxBlurX - minBlurX) + tireHalfW * 0.5f + 8f * s, tireH + 8f * s)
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
private fun DrawScope.drawCombatActionFx(
    biker: Biker,
    pose: BikerPose,
    s: Float,
    sprites: WorldSpriteBundle? = null,
    isSelf: Boolean = false
) {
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
            val hasDedicatedWeaponSheet = (biker.isPolice && biker.weapon == WeaponType.BATON) ||
                (isSelf && sprites != null && when (biker.weapon) {
                    WeaponType.CHAIN -> sprites.playerWeaponChainSheet != null
                    WeaponType.CROWBAR -> sprites.playerWeaponCrowbarSheet != null
                    WeaponType.BATON -> sprites.playerWeaponBatonSheet != null
                    WeaponType.FISTS -> false
                })
            if (hasDedicatedWeaponSheet) {
                if (pose == BikerPose.PUNCH || pose == BikerPose.PUNCH_MID) {
                    val smearColor = when (biker.weapon) {
                        WeaponType.CHAIN -> Color(0xFFFFF59D)
                        WeaponType.CROWBAR -> Color(0xFFFF8A80)
                        WeaponType.BATON -> Color(0xFF90CAF9)
                        WeaponType.FISTS -> Color(0xFFFFD600)
                    }
                    val smearAlpha = ((1f - ((rawProgress - 0.18f) / 0.56f).coerceIn(0f, 1f)) * 0.72f).coerceIn(0.14f, 0.72f)
                    drawArc(
                        color = smearColor.copy(alpha = smearAlpha),
                        startAngle = -58f,
                        sweepAngle = 112f,
                        useCenter = false,
                        topLeft = Offset(38f * s, -162f * s),
                        size = Size(58f * s, 58f * s),
                        style = Stroke(width = 3.0f * s * ext, cap = StrokeCap.Round)
                    )
                }
                return
            }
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
                    val sparkSheet = sprites?.sparkBurstSheet
                    if (sparkSheet != null && rawProgress < 0.72f) {
                        val fIdx = ((rawProgress / 0.72f) * sparkSheet.frameCount).toInt().coerceIn(0, sparkSheet.frameCount - 1)
                        val burstPx = ((68f + rawProgress * 30f) * s).roundToInt().coerceAtLeast(1)
                        drawImage(
                            image = sparkSheet.bitmap,
                            srcOffset = IntOffset(fIdx * sparkSheet.frameWidth, 0),
                            srcSize = IntSize(sparkSheet.frameWidth, sparkSheet.frameHeight),
                            dstOffset = IntOffset((kickImpactX - burstPx * 0.5f).roundToInt(), (kickImpactY - burstPx * 0.5f).roundToInt()),
                            dstSize = IntSize(burstPx, burstPx),
                            alpha = (1f - rawProgress * 0.75f).coerceIn(0.15f, 1f),
                            blendMode = BlendMode.Plus,
                            filterQuality = FilterQuality.Medium
                        )
                    } else {
                        val pulse = (1f - rawProgress).coerceIn(0.2f, 1f)
                        drawCircle(
                            color = Color(0xFFFFAB00).copy(alpha = 0.85f * pulse),
                            radius = (11f + rawProgress * 12f) * s,
                            center = Offset(kickImpactX, kickImpactY),
                            style = Stroke(width = 3.2f * s),
                            blendMode = BlendMode.Plus
                        )
                    }
                }
                HitReactionType.PUNCH_HEAD, HitReactionType.WEAPON_SMACK -> {
                    // Handled on the 3D HIT sprite via drawPunchImpactFlash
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
 * Crisp animated spark-burst impact flash & shockwave on the struck side of the real 3D helmet.
 */
private fun DrawScope.drawPunchImpactFlash(
    biker: Biker,
    s: Float,
    spriteAlpha: Float,
    sprites: WorldSpriteBundle? = null
) {
    val dur = biker.hitReactionDuration.coerceAtLeast(0.15f)
    val p = (1f - (biker.hitReactionTimer / dur)).coerceIn(0f, 1f)
    if (p >= 0.62f) return
    val normP = (p / 0.62f).coerceIn(0f, 1f)
    val flashAlpha = ((1f - normP * 0.85f) * spriteAlpha).coerceIn(0f, 1f)
    val impactPos = Offset(-10f * s, -146f * s)
    val sparkSheet = sprites?.sparkBurstSheet
    if (sparkSheet != null) {
        val fIdx = (normP * sparkSheet.frameCount).toInt().coerceIn(0, sparkSheet.frameCount - 1)
        val isWeapon = biker.hitReactionType == HitReactionType.WEAPON_SMACK
        val burstPx = (((if (isWeapon) 92f else 74f) + normP * 28f) * s).roundToInt().coerceAtLeast(1)
        drawImage(
            image = sparkSheet.bitmap,
            srcOffset = IntOffset(fIdx * sparkSheet.frameWidth, 0),
            srcSize = IntSize(sparkSheet.frameWidth, sparkSheet.frameHeight),
            dstOffset = IntOffset((impactPos.x - burstPx * 0.5f).roundToInt(), (impactPos.y - burstPx * 0.5f).roundToInt()),
            dstSize = IntSize(burstPx, burstPx),
            alpha = flashAlpha,
            blendMode = BlendMode.Plus,
            filterQuality = FilterQuality.Medium
        )
        return
    }
    drawCircle(
        color = Color(0xFFFFEA00).copy(alpha = flashAlpha * 0.85f),
        radius = (7.5f + p * 6.5f) * s,
        center = impactPos
    )
    drawCircle(
        color = Color.White.copy(alpha = flashAlpha),
        radius = 3.8f * s,
        center = impactPos
    )
    for (ray in -1..1) {
        val rayAngle = ray * 0.52f
        val rInner = 7f * s
        val rOuter = (17f + p * 11f) * s
        drawLine(
            color = Color(0xFFFFD600).copy(alpha = flashAlpha),
            start = Offset(impactPos.x - rInner, impactPos.y + rayAngle * 9f * s),
            end = Offset(impactPos.x - rOuter, impactPos.y + rayAngle * 20f * s),
            strokeWidth = 2.4f * s,
            cap = StrokeCap.Round
        )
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
    distanceAlpha: Float = 1f,
    isNight: Boolean = false
) {
    if (distanceAlpha <= 0.02f) return
    val isFarDistant = !isSelf && s < 0.42f
    val totalDur = biker.wipeoutTotalDuration.coerceAtLeast(3.1f)
    val elapsed = (totalDur - biker.wipeoutTimer).coerceAtLeast(0f)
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

    val isRemountAnim = biker.isRemounting && sprites != null
    val remountSheet = if (isRemountAnim) resolveRiderRemountSheet(sprites!!, biker, isSelf) else null
    val hasActiveRemountSheet = isRemountAnim && remountSheet != null && remountSheet.frameWidth > 0 && remountSheet.frameHeight > 0

    // 2. Fallen 3D bike wreck (bike ONLY, matching biker's livery) + altitude shadow when airborne
    val bikeWreckStrip = if (sprites != null && !hasActiveRemountSheet) resolveBikeWreckSprite(sprites, biker, isSelf) else null
    val bikeHasBakedGroundShadow = hasActiveRemountSheet || (bikeWreckStrip?.hasBakedShadow == true && biker.wipeoutBikeHeight < 2f)
    val bikePitchOffset = biker.wipeoutBikePitchDeg * 0.48f * dirSign
    val liftUprightRot = -dirSign * 26f * liftEase
    val bikeRotDeg = biker.wipeoutBikeRollDeg * 0.26f + bikePitchOffset + liftUprightRot
    val bikeHeightRatio = (biker.wipeoutBikeHeight / 32f).coerceIn(0f, 1f)
    if (!bikeHasBakedGroundShadow) {
        val bikeShadowShiftX = -(5f + biker.wipeoutBikeHeight * 0.16f) * s * (1f - 0.35f * liftEase)
        val shadowWidthScale = (1f - 0.42f * liftEase) * (1f - 0.16f * bikeHeightRatio)
        val shadowLength = 126f * s * shadowWidthScale.coerceAtLeast(0.42f)
        val shadowDepth = (22f - 4f * bikeHeightRatio) * s * (1f - 0.18f * liftEase)
        val shadowLayAngle = (bikeRotDeg * 0.24f).coerceIn(-12f, 12f)
        val shadowAlphaBase = ((0.68f - 0.30f * bikeHeightRatio) * distanceAlpha).coerceIn(0f, 0.72f)

        withTransform({
            translate(left = bikeX + bikeShadowShiftX, top = bikeGroundY - 2f * s)
            rotate(degrees = shadowLayAngle, pivot = Offset.Zero)
        }) {
            if (isFarDistant) {
                drawOval(
                    color = Color.Black.copy(alpha = shadowAlphaBase * 0.65f),
                    topLeft = Offset(-shadowLength * 0.5f, -shadowDepth * 0.5f),
                    size = Size(shadowLength, shadowDepth)
                )
            } else {
                // Soft outer penumbra
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = shadowAlphaBase * 0.55f),
                            Color.Black.copy(alpha = shadowAlphaBase * 0.22f),
                            Color.Transparent
                        ),
                        center = Offset.Zero,
                        radius = (shadowLength * 0.58f).coerceAtLeast(4f)
                    ),
                    topLeft = Offset(-shadowLength * 0.58f, -shadowDepth * 0.68f),
                    size = Size(shadowLength * 1.16f, shadowDepth * 1.36f)
                )
                // Feathered contact umbra (fades softly when bike bounces airborne)
                val umbraA = (shadowAlphaBase * (0.78f - 0.45f * bikeHeightRatio)).coerceIn(0f, 0.72f)
                if (umbraA > 0.03f) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.00f to Color(0xFF040608).copy(alpha = umbraA),
                                0.62f to Color(0xFF040608).copy(alpha = umbraA * 0.45f),
                                1.00f to Color.Transparent
                            ),
                            center = Offset.Zero,
                            radius = (shadowLength * 0.42f).coerceAtLeast(4f)
                        ),
                        topLeft = Offset(-shadowLength * 0.42f, -shadowDepth * 0.36f),
                        size = Size(shadowLength * 0.84f, shadowDepth * 0.72f)
                    )
                }
            }
        }
    }

    if (bikeWreckStrip != null && bikeWreckStrip.frameWidth > 0 && bikeWreckStrip.frameHeight > 0) {
        val wreckHandoffOut = ((liftPhase - 0.62f) / 0.34f).coerceIn(0f, 1f)
        val wreckAlpha = ((1f - wreckHandoffOut) * distanceAlpha).coerceIn(0f, 1f)
        if (wreckAlpha > 0.02f) {
            val wreckW = 176f * s
            val wreckH = wreckW * (bikeWreckStrip.frameHeight.toFloat() / bikeWreckStrip.frameWidth.toFloat())
            val dstW = wreckW.roundToInt().coerceAtLeast(1)
            val dstH = wreckH.roundToInt().coerceAtLeast(1)
            val wreckCount = bikeWreckStrip.frameCount.coerceAtLeast(1)
            val wreckFrame = if (wreckCount > 1) {
                when {
                    biker.wipeoutBikeHeight > 12f -> 1.coerceAtMost(wreckCount - 1)
                    elapsed < 0.24f -> 0
                    elapsed < 1.15f -> 2.coerceAtMost(wreckCount - 1)
                    else -> wreckCount - 1
                }
            } else 0
            val margins = bikeWreckStrip.frameBottomMarginNorm
            val marginNorm = if (margins != null && wreckFrame in margins.indices) margins[wreckFrame] else 0.036f
            val wreckGroundPinY = if (bikeWreckStrip.hasBakedShadow) wreckH * marginNorm else 0f
            val bikeColorFilter = if (fogBlend > 0.04f) {
                ColorFilter.tint(lerpColor(Color.White, fogColor, fogBlend), BlendMode.Modulate)
            } else null

            val pivotShiftX = if (biker.wipeoutCrashType == CrashType.ENDO) dirSign * wreckW * 0.12f else 0f
            val pivotShiftY = if (biker.wipeoutCrashType == CrashType.ENDO) wreckH * 0.10f else 0f
            val liftScaleX = (if (dirSign < 0f) -1f else 1f) * (1f - 0.44f * liftEase)
            val liftScaleY = 1f + 0.16f * liftEase

            withTransform({
                translate(left = bikeX, top = bikeAirY + wreckGroundPinY)
                rotate(degrees = bikeRotDeg, pivot = Offset(pivotShiftX, -wreckH * 0.32f + pivotShiftY))
                scale(scaleX = liftScaleX, scaleY = liftScaleY, pivot = Offset.Zero)
            }) {
                drawImage(
                    image = bikeWreckStrip.bitmap,
                    srcOffset = IntOffset(wreckFrame * bikeWreckStrip.frameWidth, 0),
                    srcSize = IntSize(bikeWreckStrip.frameWidth, bikeWreckStrip.frameHeight),
                    dstOffset = IntOffset(-(dstW / 2), -dstH),
                    dstSize = IntSize(dstW, dstH),
                    alpha = wreckAlpha,
                    colorFilter = bikeColorFilter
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

    // 4. Airborne / tumbling rider (rider ONLY, NEVER a bike!) + altitude-scaled ground shadow + Beat 2 sprint back
    val riderDepthScale = (1f - (biker.wipeoutRiderOffsetZ * 0.0018f)).coerceIn(0.60f, 1.0f)
    val totalRiderHeight = biker.wipeoutRiderHeight + biker.wipeoutFlingHeight
    val riderGroundX = x + (biker.wipeoutRiderOffsetX + biker.wipeoutFlingOffsetX) * 245f * s
    val riderGroundY = y - (biker.wipeoutRiderOffsetZ * 0.28f * s).coerceIn(0f, 68f * s)
    val riderAirY = riderGroundY - (totalRiderHeight * 1.28f * s)
    val heightRatio = (totalRiderHeight / 95f).coerceIn(0f, 1f)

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

    // Keep realistic 3D livery leather/boot/bike colors during wipeout & sprint (ZERO monochrome tinting)
    val characterColorFilter = if (fogBlend > 0.04f) {
        ColorFilter.tint(lerpColor(Color.White, fogColor, fogBlend), BlendMode.Modulate)
    } else null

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

    // Beat 0: Crash-specific rider tumble sheet (8 frames for player/rivals, 5 frames for police)
    // Beat 1: Dedicated 8-frame get-up sheet (prone -> push up -> kneel -> stand ready)
    // Beat 2: Directional sprint back to fallen bike (away / toward camera / sideways)
    // Beat 3: Dedicated 4-frame remount sheet (crouch grip -> hoist -> swing leg -> seated ready)
    val progress = (elapsed / totalDur).coerceIn(0f, 1f)
    val tumbleProgress = (progress / 0.58f).coerceIn(0f, 1f)
    val isRunningBack = !hasActiveRemountSheet && (biker.isRunningToBike || progress >= 0.70f) && liftPhase < 0.72f
    val isGettingUp = !hasActiveRemountSheet && !isRunningBack && biker.wipeoutStandUpPhase > 0.01f
    val runSheet = if (isRunningBack && sprites != null) resolveRiderRunSheet(sprites, biker, isSelf) else null
    val getupSheet = if (isGettingUp && sprites != null) resolveRiderGetupSheet(sprites, biker, isSelf) else null
    val riderTumbleSheet = if (!hasActiveRemountSheet && !isRunningBack && getupSheet == null && sprites != null) {
        resolveRiderTumbleSheet(sprites, biker, isSelf)
    } else null

    // Separate altitude-scaled 2-tier ground shadow directly below the airborne/tumbling rider (strictly pinned to riderGroundY)
    if (!hasActiveRemountSheet && !(isRunningBack && runSheet != null) && getupSheet == null) {
        val altitudeShrink = (1f - 0.40f * heightRatio).coerceIn(0.46f, 1f)
        val (baseShadowRx, baseShadowRy) = when {
            isRunningBack -> 24f to 8.5f
            tumbleProgress < 0.30f -> (31f * altitudeShrink) to (10f * altitudeShrink)
            tumbleProgress < 0.78f -> (42f * altitudeShrink) to (12.5f * altitudeShrink)
            else -> (30f * altitudeShrink) to (10f * altitudeShrink)
        }
        val shadowRx = baseShadowRx * s * riderDepthScale
        val shadowRy = baseShadowRy * s * riderDepthScale
        val riderShadowShiftX = -(4f + totalRiderHeight * 0.14f) * s * riderDepthScale
        val shadowCenterX = riderGroundX + riderShadowShiftX
        val shadowAlpha = ((0.68f - 0.38f * heightRatio) * (1f - liftEase * 0.45f) * distanceAlpha).coerceIn(0.08f, 0.70f)
        if (isFarDistant) {
            drawOval(
                color = Color.Black.copy(alpha = shadowAlpha * 0.65f),
                topLeft = Offset(shadowCenterX - shadowRx, riderGroundY - shadowRy),
                size = Size(shadowRx * 2f, shadowRy * 2f)
            )
        } else {
            // Soft penumbra
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = shadowAlpha * 0.88f),
                        Color.Black.copy(alpha = shadowAlpha * 0.32f),
                        Color.Transparent
                    ),
                    center = Offset(shadowCenterX, riderGroundY),
                    radius = (shadowRx * 1.15f).coerceAtLeast(4f)
                ),
                topLeft = Offset(shadowCenterX - shadowRx * 1.15f, riderGroundY - shadowRy * 1.15f),
                size = Size(shadowRx * 2.30f, shadowRy * 2.30f)
            )
            // Grounded contact umbra when rider touches/slides along asphalt
            val contactUmbra = ((1f - heightRatio * 2.8f).coerceIn(0f, 1f) * shadowAlpha * 0.72f)
            if (contactUmbra > 0.03f) {
                drawOval(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF040608).copy(alpha = contactUmbra),
                            0.60f to Color(0xFF040608).copy(alpha = contactUmbra * 0.40f),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(riderGroundX, riderGroundY),
                        radius = (shadowRx * 0.78f).coerceAtLeast(4f)
                    ),
                    topLeft = Offset(riderGroundX - shadowRx * 0.78f, riderGroundY - shadowRy * 0.62f),
                    size = Size(shadowRx * 1.56f, shadowRy * 1.24f)
                )
            }
        }
    }

    if (hasActiveRemountSheet && remountSheet != null) {
        val remountFrame = (biker.remountProgress * remountSheet.frameCount).toInt().coerceIn(0, remountSheet.frameCount - 1)
        val flipRemountX = dirSign < 0f
        val cellH = (if (biker.isPolice) 204f else 176f) * s
        val aspect = remountSheet.frameWidth.toFloat() / remountSheet.frameHeight.toFloat()
        val dstW = (cellH * aspect).roundToInt().coerceAtLeast(1)
        val dstH = cellH.roundToInt().coerceAtLeast(1)
        val margins = remountSheet.frameBottomMarginNorm
        val marginNorm = if (margins != null && remountFrame in margins.indices) margins[remountFrame] else 0.03f
        val groundPinY = cellH * marginNorm
        val sunLocalSign = if (flipRemountX) -1f else 1f
        val anchorX = lerpFloat(bikeX, x, biker.remountProgress.coerceIn(0f, 1f))

        // Unified soft 2-tier ground shadow pinned directly beneath remounting rider + bike
        val remountRx = (46f - 10f * biker.remountProgress.coerceIn(0f, 1f)) * s
        val remountRy = 12f * s
        val remountShadowA = (0.56f * distanceAlpha).coerceIn(0f, 0.58f)
        drawOval(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF040608).copy(alpha = remountShadowA),
                    0.55f to Color(0xFF040608).copy(alpha = remountShadowA * 0.45f),
                    1.00f to Color.Transparent
                ),
                center = Offset(anchorX - 4f * s, y + 1f * s),
                radius = remountRx.coerceAtLeast(4f)
            ),
            topLeft = Offset(anchorX - 4f * s - remountRx, y + 1f * s - remountRy),
            size = Size(remountRx * 2f, remountRy * 2f)
        )

        withTransform({
            translate(left = anchorX, top = y + groundPinY)
            if (flipRemountX) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
            }
        }) {
            drawDirectionalLitSprite(
                image = remountSheet.bitmap,
                dstW = dstW,
                dstH = dstH,
                alpha = distanceAlpha.coerceIn(0f, 1f),
                colorFilter = characterColorFilter,
                sunLocalSign = sunLocalSign,
                isNight = isNight,
                enableRelight = !isFarDistant,
                highlightStrength = if (flipRemountX) 0.22f else 0.14f,
                shadowStrength = if (flipRemountX) 0.26f else 0.16f,
                srcOffset = IntOffset(remountFrame * remountSheet.frameWidth, 0),
                srcSize = IntSize(remountSheet.frameWidth, remountSheet.frameHeight)
            )
        }
    } else if (sprites != null) {
        val wipeoutFadeOut = ((liftPhase - 0.66f) / 0.30f).coerceIn(0f, 1f)
        val wipeoutAlpha = ((1f - wipeoutFadeOut) * distanceAlpha).coerceIn(0f, 1f)
        if (wipeoutAlpha > 0.02f) {
            if (runSheet != null && runSheet.frameWidth > 0 && runSheet.frameHeight > 0) {
                // Dedicated directional athletic sprint sheet facing RIGHT; mirror flipX when running LEFT toward bike
                val twoPi = (2.0 * Math.PI).toFloat()
                val runFrame = (((biker.wipeoutRunPhase / twoPi) * runSheet.frameCount).toInt() % runSheet.frameCount + runSheet.frameCount) % runSheet.frameCount
                val runFlipX = if (biker.runBackDirX != 0f) biker.runBackDirX < 0f else (bikeX < riderGroundX)
                val cellH = 172f * s * riderDepthScale
                val aspect = runSheet.frameWidth.toFloat() / runSheet.frameHeight.toFloat()
                val dstW = (cellH * aspect).roundToInt().coerceAtLeast(1)
                val dstH = cellH.roundToInt().coerceAtLeast(1)
                val margins = runSheet.frameBottomMarginNorm
                val marginNorm = if (margins != null && runFrame in margins.indices) margins[runFrame] else 0.04f
                val runGroundPinY = cellH * marginNorm
                val runPinPx = runGroundPinY.roundToInt()
                val sunLocalSign = if (runFlipX) -1f else 1f

                // Ground-pinned contact oval + grounded cast silhouette (ALWAYS anchored at riderGroundY, never floating)
                val footShadowRx = 26f * s * riderDepthScale
                val footShadowRy = 8.5f * s * riderDepthScale
                drawOval(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF040608).copy(alpha = (0.50f * wipeoutAlpha).coerceIn(0f, 0.55f)),
                            0.58f to Color(0xFF040608).copy(alpha = (0.24f * wipeoutAlpha).coerceIn(0f, 0.28f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(riderGroundX - 3f * s * riderDepthScale, riderGroundY + 1f * s),
                        radius = footShadowRx.coerceAtLeast(4f)
                    ),
                    topLeft = Offset(riderGroundX - 3f * s * riderDepthScale - footShadowRx, riderGroundY + 1f * s - footShadowRy),
                    size = Size(footShadowRx * 2f, footShadowRy * 2f)
                )
                withTransform({
                    translate(left = riderGroundX - 6f * s * riderDepthScale, top = riderGroundY + 1f * s)
                    scale(
                        scaleX = if (runFlipX) -1f else 1f,
                        scaleY = 0.22f,
                        pivot = Offset.Zero
                    )
                }) {
                    drawImage(
                        image = runSheet.bitmap,
                        srcOffset = IntOffset(runFrame * runSheet.frameWidth, 0),
                        srcSize = IntSize(runSheet.frameWidth, runSheet.frameHeight),
                        dstOffset = IntOffset(-dstW / 2, -(dstH - runPinPx)),
                        dstSize = IntSize(dstW, dstH),
                        alpha = (0.34f * wipeoutAlpha).coerceIn(0f, 0.40f),
                        colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn)
                    )
                }

                withTransform({
                    translate(left = riderGroundX, top = riderAirY + runGroundPinY)
                    if (runFlipX) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = runSheet.bitmap,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = wipeoutAlpha,
                        colorFilter = characterColorFilter,
                        sunLocalSign = sunLocalSign,
                        isNight = isNight,
                        enableRelight = !isFarDistant,
                        highlightStrength = if (runFlipX) 0.22f else 0.14f,
                        shadowStrength = if (runFlipX) 0.26f else 0.16f,
                        srcOffset = IntOffset(runFrame * runSheet.frameWidth, 0),
                        srcSize = IntSize(runSheet.frameWidth, runSheet.frameHeight)
                    )
                }
            } else if (getupSheet != null && getupSheet.frameWidth > 0 && getupSheet.frameHeight > 0) {
                val getupFrame = (biker.wipeoutStandUpPhase * getupSheet.frameCount)
                    .toInt()
                    .coerceIn(0, getupSheet.frameCount - 1)
                val getupFlipX = bikeX < riderGroundX
                val cellH = 172f * s * riderDepthScale
                val aspect = getupSheet.frameWidth.toFloat() / getupSheet.frameHeight.toFloat()
                val dstW = (cellH * aspect).roundToInt().coerceAtLeast(1)
                val dstH = cellH.roundToInt().coerceAtLeast(1)
                val margins = getupSheet.frameBottomMarginNorm
                val marginNorm = if (margins != null && getupFrame in margins.indices) margins[getupFrame] else 0.04f
                val getupGroundPinY = cellH * marginNorm
                val getupPinPx = getupGroundPinY.roundToInt()
                val sunLocalSign = if (getupFlipX) -1f else 1f

                // Ground-pinned soft contact oval + grounded cast silhouette for get-up sequence
                val standRatio = biker.wipeoutStandUpPhase.coerceIn(0f, 1f)
                val getupShadowRx = (38f - 12f * standRatio) * s * riderDepthScale
                val getupShadowRy = (11f - 2.5f * standRatio) * s * riderDepthScale
                drawOval(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF040608).copy(alpha = (0.54f * wipeoutAlpha).coerceIn(0f, 0.58f)),
                            0.58f to Color(0xFF040608).copy(alpha = (0.26f * wipeoutAlpha).coerceIn(0f, 0.30f)),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(riderGroundX - 3f * s * riderDepthScale, riderGroundY + 1f * s),
                        radius = getupShadowRx.coerceAtLeast(4f)
                    ),
                    topLeft = Offset(riderGroundX - 3f * s * riderDepthScale - getupShadowRx, riderGroundY + 1f * s - getupShadowRy),
                    size = Size(getupShadowRx * 2f, getupShadowRy * 2f)
                )
                withTransform({
                    translate(left = riderGroundX - 6f * s * riderDepthScale, top = riderGroundY + 1f * s)
                    scale(
                        scaleX = if (getupFlipX) -1f else 1f,
                        scaleY = 0.22f,
                        pivot = Offset.Zero
                    )
                }) {
                    drawImage(
                        image = getupSheet.bitmap,
                        srcOffset = IntOffset(getupFrame * getupSheet.frameWidth, 0),
                        srcSize = IntSize(getupSheet.frameWidth, getupSheet.frameHeight),
                        dstOffset = IntOffset(-dstW / 2, -(dstH - getupPinPx)),
                        dstSize = IntSize(dstW, dstH),
                        alpha = (0.34f * wipeoutAlpha).coerceIn(0f, 0.40f),
                        colorFilter = ColorFilter.tint(Color.Black, BlendMode.SrcIn)
                    )
                }

                withTransform({
                    translate(left = riderGroundX, top = riderGroundY + getupGroundPinY)
                    if (getupFlipX) {
                        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = getupSheet.bitmap,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = wipeoutAlpha,
                        colorFilter = characterColorFilter,
                        sunLocalSign = sunLocalSign,
                        isNight = isNight,
                        enableRelight = !isFarDistant,
                        highlightStrength = if (getupFlipX) 0.22f else 0.14f,
                        shadowStrength = if (getupFlipX) 0.26f else 0.16f,
                        srcOffset = IntOffset(getupFrame * getupSheet.frameWidth, 0),
                        srcSize = IntSize(getupSheet.frameWidth, getupSheet.frameHeight)
                    )
                }
            } else if (riderTumbleSheet != null && riderTumbleSheet.frameWidth > 0 && riderTumbleSheet.frameHeight > 0) {
                val tumbleCount = riderTumbleSheet.frameCount.coerceAtLeast(1)
                val clampedFrame = (tumbleProgress * tumbleCount).toInt().coerceIn(0, tumbleCount - 1)
                val cellH = 166f * s * riderDepthScale
                val aspect = riderTumbleSheet.frameWidth.toFloat() / riderTumbleSheet.frameHeight.toFloat()
                val dstW = (cellH * aspect).roundToInt().coerceAtLeast(1)
                val dstH = cellH.roundToInt().coerceAtLeast(1)
                val flipTumbleX = if (clampedFrame < tumbleCount - 1) (dirSign < 0f) else (bikeX < riderGroundX)
                val midStart = (tumbleCount * 0.35f).toInt()
                val midEnd = (tumbleCount * 0.75f).toInt()
                val squashY = if (clampedFrame in midStart..midEnd) biker.wipeoutRiderSquashY.coerceIn(0.80f, 1.12f) else 1f
                val margins = riderTumbleSheet.frameBottomMarginNorm
                val marginNorm = if (margins != null && clampedFrame in margins.indices) margins[clampedFrame] else 0.03f
                // Consistent ground-pin margin at all heights so landing onto riderGroundY never snaps vertically
                val tumbleGroundPinY = cellH * marginNorm
                val sunLocalSign = if (flipTumbleX) -1f else 1f

                withTransform({
                    translate(left = riderGroundX, top = riderAirY + tumbleGroundPinY)
                    if (flipTumbleX || squashY != 1f) {
                        scale(
                            scaleX = if (flipTumbleX) -1f else 1f,
                            scaleY = squashY,
                            pivot = Offset.Zero
                        )
                    }
                }) {
                    drawDirectionalLitSprite(
                        image = riderTumbleSheet.bitmap,
                        dstW = dstW,
                        dstH = dstH,
                        alpha = wipeoutAlpha,
                        colorFilter = characterColorFilter,
                        sunLocalSign = sunLocalSign,
                        isNight = isNight,
                        enableRelight = !isFarDistant,
                        highlightStrength = if (flipTumbleX) 0.24f else 0.14f,
                        shadowStrength = if (flipTumbleX) 0.28f else 0.16f,
                        srcOffset = IntOffset(clampedFrame * riderTumbleSheet.frameWidth, 0),
                        srcSize = IntSize(riderTumbleSheet.frameWidth, riderTumbleSheet.frameHeight)
                    )
                }
            }
        }

        // Beat 3 fallback handoff when remountSheet is unavailable
        if (liftPhase > 0.62f) {
            val mountU = ((liftPhase - 0.62f) / 0.38f).coerceIn(0f, 1f)
            val leanSheet = resolveBikerLeanSheet(sprites, biker, isSelf)
            val standH = (if (biker.isPolice) 204f else 176f) * s * (0.96f + 0.04f * mountU)
            val standW = standH * (leanSheet.frameWidth.toFloat() / leanSheet.frameHeight.toFloat())
            val dstW = standW.roundToInt().coerceAtLeast(1)
            val dstH = standH.roundToInt().coerceAtLeast(1)
            val margins = leanSheet.frameBottomMarginNorm
            val marginNorm = if (margins != null && margins.isNotEmpty()) margins[0] else 0.025f
            val standGroundPinY = if (leanSheet.hasBakedShadow) standH * marginNorm else 0f
            drawImage(
                image = leanSheet.bitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(leanSheet.frameWidth, leanSheet.frameHeight),
                dstOffset = IntOffset((x - dstW * 0.5f).roundToInt(), (y - dstH + standGroundPinY).roundToInt()),
                dstSize = IntSize(dstW, dstH),
                alpha = (mountU * distanceAlpha).coerceIn(0f, 1f),
                colorFilter = characterColorFilter
            )
        }
    }
}

/**
 * Draws an approaching rival/police superbike seen from the FRONT inside the live rear-view mirrors.
 */
fun DrawScope.drawFrontFacingBikerForMirror(
    biker: Biker,
    x: Float,
    y: Float,
    scale: Float,
    sprites: WorldSpriteBundle? = null
) {
    val s = scale.coerceIn(0.12f, 1.8f)

    // Grounded contact shadow on mirror road
    drawOval(Color(0x7A000000), Offset(x - 24f * s, y - 5f * s), Size(48f * s, 10f * s))

    val mirrorImg = if (biker.isPolice) sprites?.mirrorBikerPolice else sprites?.mirrorBikerRival
    if (mirrorImg != null) {
        val targetH = 82f * s
        val aspect = mirrorImg.width.toFloat() / mirrorImg.height.toFloat().coerceAtLeast(1f)
        val targetW = targetH * aspect
        val dstW = targetW.roundToInt().coerceAtLeast(1)
        val dstH = targetH.roundToInt().coerceAtLeast(1)
        val dstLeft = (x - targetW * 0.5f).roundToInt()
        val dstTop = (y - targetH + 2f * s).roundToInt()

        drawImage(
            image = mirrorImg,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(mirrorImg.width, mirrorImg.height),
            dstOffset = IntOffset(dstLeft, dstTop),
            dstSize = IntSize(dstW, dstH)
        )

        // Subtle live headlight beam glow in mirror
        val hlY = y - targetH * 0.49f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xAAFFFDE7), Color(0x33FFF59D), Color.Transparent),
                center = Offset(x, hlY),
                radius = 15f * s
            ),
            radius = 15f * s,
            center = Offset(x, hlY)
        )

        // Alternating police strobe lens flares (<= 2.5 Hz so compliant with visual comfort rule)
        if (biker.isPolice) {
            val blink = (System.currentTimeMillis() / 220L) % 2L == 0L
            val podY = y - targetH * 0.48f
            val podDx = targetW * 0.25f
            val leftCol = if (blink) Color(0xFFFF1744) else Color(0xFF2979FF)
            val rightCol = if (blink) Color(0xFF2979FF) else Color(0xFFFF1744)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(leftCol.copy(alpha = 0.85f), leftCol.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(x - podDx, podY),
                    radius = 10f * s
                ),
                radius = 10f * s,
                center = Offset(x - podDx, podY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(rightCol.copy(alpha = 0.85f), rightCol.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(x + podDx, podY),
                    radius = 10f * s
                ),
                radius = 10f * s,
                center = Offset(x + podDx, podY)
            )
        }
        return
    }

    val bikeColor = Color(biker.bikeColor)
    val suitColor = Color(biker.suitColor)
    val helmetColor = Color(biker.helmetColor)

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
        val blink = (System.currentTimeMillis() / 220L) % 2L == 0L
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
