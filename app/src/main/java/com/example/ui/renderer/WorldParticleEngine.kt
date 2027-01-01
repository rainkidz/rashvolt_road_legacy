package com.example.ui.renderer

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.model.Biker
import com.example.model.CombatAction
import com.example.model.TrackTheme
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-allocation 3D world-space pooled particle system (Struct-of-Arrays) projected through
 * the exact same perspective road camera as segments & actors.
 *
 * Handles:
 *  - Off-road tire roost (dirt/grass/sand clods with gravity)
 *  - Gravity-arcing metallic collision/wipeout/rub sparks with asphalt bounce (additive Plus blend)
 *  - World-trailing tire smoke puffs during hard braking & burnout launch
 *  - Wet-asphalt rooster-tail tire spray on puddles / Neon Tokyo
 *  - Subtle biome-specific ambient airborne motes (Mojave dust, Alpine mist, Coastal spray, Tokyo neon haze)
 */
internal class WorldParticlePool(@PublishedApi internal val capacity: Int = 128) {
    @PublishedApi internal val active = BooleanArray(capacity)
    @PublishedApi internal val worldZ = FloatArray(capacity)
    @PublishedApi internal val worldX = FloatArray(capacity)
    @PublishedApi internal val worldY = FloatArray(capacity) // height above asphalt in world units
    private val vz = FloatArray(capacity)
    @PublishedApi internal val vx = FloatArray(capacity)
    @PublishedApi internal val vy = FloatArray(capacity)
    @PublishedApi internal val age = FloatArray(capacity)
    @PublishedApi internal val maxLife = FloatArray(capacity)
    @PublishedApi internal val baseSize = FloatArray(capacity)
    @PublishedApi internal val kind = IntArray(capacity)
    @PublishedApi internal val colorLong = LongArray(capacity)

    private var cursor = 0
    private var lastTickTime = -1f
    private var emitAccumRoost = 0f
    private var emitAccumSmoke = 0f
    private var emitAccumSpark = 0f
    private var emitAccumSpray = 0f
    private var emitAccumAmbient = 0f
    private var rngState = 0x5EED1234

    private fun nextRand(): Float {
        // Fast allocation-free xorshift32 in [0, 1)
        var x = rngState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        rngState = x
        return ((x and 0x7FFFFFFF).toFloat() / 0x7FFFFFFF.toFloat())
    }

    private fun spawn(
        k: Int,
        z: Float,
        x: Float,
        y: Float,
        velZ: Float,
        velX: Float,
        velY: Float,
        life: Float,
        size: Float,
        argb: Long
    ) {
        val idx = cursor
        cursor = (cursor + 1) % capacity
        active[idx] = true
        kind[idx] = k
        worldZ[idx] = z
        worldX[idx] = x
        worldY[idx] = y
        vz[idx] = velZ
        vx[idx] = velX
        vy[idx] = velY
        age[idx] = 0f
        maxLife[idx] = life
        baseSize[idx] = size
        colorLong[idx] = argb
    }

    fun stepAndEmit(
        animTime: Float,
        player: Biker,
        opponents: List<Biker>,
        theme: TrackTheme,
        inPuddle: Boolean
    ) {
        val dt = if (lastTickTime < 0f) {
            1f / 60f
        } else {
            (animTime - lastTickTime).coerceIn(0f, 0.05f)
        }
        lastTickTime = animTime
        if (dt <= 0.0001f) return

        // 1. Simulate existing active particles
        for (i in 0 until capacity) {
            if (!active[i]) continue
            val newAge = age[i] + dt
            if (newAge >= maxLife[i]) {
                active[i] = false
                continue
            }
            age[i] = newAge
            worldZ[i] += vz[i] * dt
            worldX[i] += vx[i] * dt
            worldY[i] += vy[i] * dt

            when (kind[i]) {
                KIND_ROOST -> {
                    vy[i] -= 420f * dt
                    if (worldY[i] < 0f) {
                        worldY[i] = 0f
                        vy[i] = -vy[i] * 0.25f
                        vx[i] *= 0.7f
                    }
                }
                KIND_SPARK -> {
                    vy[i] -= 540f * dt
                    if (worldY[i] < 0f) {
                        worldY[i] = 0f
                        vy[i] = abs(vy[i]) * 0.48f // crisp elastic bounce off asphalt!
                        vx[i] *= 0.85f
                    }
                }
                KIND_SMOKE -> {
                    vy[i] += 28f * dt
                    vx[i] *= (1f - 1.8f * dt).coerceAtLeast(0.5f)
                }
                KIND_SPRAY -> {
                    vy[i] -= 180f * dt
                    if (worldY[i] < 0f) worldY[i] = 0f
                }
                KIND_AMBIENT -> {
                    vx[i] += sin(animTime * 1.6f + i) * 0.12f * dt
                }
            }
        }

        // 2. Emit player off-road gravel/grass/sand roost
        if (player.combatAction != CombatAction.WIPEOUT &&
            player.airborneHeight < 0.06f &&
            abs(player.x) > 0.96f &&
            player.speed > 26f
        ) {
            emitAccumRoost += dt * (18f + (player.speed / 12f).coerceAtMost(22f))
            val roostCol1 = when (theme) {
                TrackTheme.ALPINE_VALLEY -> 0xFF4A6B33L
                TrackTheme.PACIFIC_COAST -> 0xFF9E8A5CL
                TrackTheme.DESERT_CANYON -> 0xFFB8673BL
                TrackTheme.NEON_TOKYO -> 0xFF4A5560L
            }
            val roostCol2 = when (theme) {
                TrackTheme.ALPINE_VALLEY -> 0xFF6B5338L
                TrackTheme.PACIFIC_COAST -> 0xFFD2BE8CL
                TrackTheme.DESERT_CANYON -> 0xFFD98F59L
                TrackTheme.NEON_TOKYO -> 0xFF2E3740L
            }
            while (emitAccumRoost >= 1f) {
                emitAccumRoost -= 1f
                val spreadX = (nextRand() - 0.5f) * 0.55f
                spawn(
                    k = KIND_ROOST,
                    z = player.z + 6f,
                    x = player.x + (nextRand() - 0.5f) * 0.08f,
                    y = 6f,
                    velZ = -40f - nextRand() * 65f,
                    velX = spreadX - player.lean * 0.3f,
                    velY = 75f + nextRand() * 115f,
                    life = 0.36f + nextRand() * 0.28f,
                    size = 4.5f + nextRand() * 5.0f,
                    argb = if (nextRand() > 0.45f) roostCol1 else roostCol2
                )
            }
        }

        // 3. Emit world-trailing tire smoke during hard braking or burnout launch
        val isSmokeEmit = player.combatAction != CombatAction.WIPEOUT &&
            player.airborneHeight < 0.05f &&
            ((player.isBraking && player.speed > 50f) ||
                (player.isNitroActive && player.speed in 18f..95f))
        if (isSmokeEmit) {
            emitAccumSmoke += dt * 26f
            while (emitAccumSmoke >= 1f) {
                emitAccumSmoke -= 1f
                spawn(
                    k = KIND_SMOKE,
                    z = player.z + 4f,
                    x = player.x + (nextRand() - 0.5f) * 0.07f,
                    y = 8f,
                    velZ = -18f,
                    velX = (nextRand() - 0.5f) * 0.32f,
                    velY = 24f + nextRand() * 28f,
                    life = 0.44f + nextRand() * 0.26f,
                    size = 12f + nextRand() * 10f,
                    argb = if (theme.isNight) 0x8890A4AEL else 0x99CFD8DCL
                )
            }
        }

        // 4. Emit gravity-arcing metallic sparks on player/nearby rival rubs, shoves & wipeouts
        val playerSparking = player.rubTimer > 0.01f ||
            player.combatAction == CombatAction.HIT_STAGGER ||
            (player.combatAction == CombatAction.WIPEOUT && player.speed > 18f)
        if (playerSparking) {
            emitAccumSpark += dt * 52f
            while (emitAccumSpark >= 1f) {
                emitAccumSpark -= 1f
                val side = if (abs(player.rubSide) > 0.2f) player.rubSide else (if (nextRand() > 0.5f) 1f else -1f)
                spawn(
                    k = KIND_SPARK,
                    z = player.z + 10f + nextRand() * 14f,
                    x = player.x + side * 0.11f,
                    y = 18f + nextRand() * 26f,
                    velZ = player.speed * 0.35f - 65f - nextRand() * 90f,
                    velX = side * (0.45f + nextRand() * 0.85f),
                    velY = 85f + nextRand() * 160f,
                    life = 0.28f + nextRand() * 0.24f,
                    size = 2.6f + nextRand() * 2.2f,
                    argb = if (nextRand() > 0.38f) 0xFFFFF59DL else 0xFFFF7043L
                )
            }
        } else {
            // Also emit sparks from nearby battling/wiping-out rivals within 450z ahead
            for (i in opponents.indices) {
                val op = opponents[i]
                val dz = op.z - player.z
                if (dz in 20f..480f &&
                    (op.rubTimer > 0.01f || op.combatAction == CombatAction.HIT_STAGGER || (op.combatAction == CombatAction.WIPEOUT && op.speed > 20f))
                ) {
                    emitAccumSpark += dt * 24f
                    if (emitAccumSpark >= 1f) {
                        emitAccumSpark -= 1f
                        spawn(
                            k = KIND_SPARK,
                            z = op.z,
                            x = op.x + (nextRand() - 0.5f) * 0.14f,
                            y = 22f + nextRand() * 24f,
                            velZ = -40f - nextRand() * 60f,
                            velX = (nextRand() - 0.5f) * 1.1f,
                            velY = 90f + nextRand() * 140f,
                            life = 0.26f + nextRand() * 0.22f,
                            size = 2.4f + nextRand() * 1.8f,
                            argb = 0xFFFFD54FL
                        )
                    }
                    break
                }
            }
        }

        // 5. Emit wet tire rooster-tail mist on puddles or wet Tokyo midnight asphalt
        if ((inPuddle || (theme == TrackTheme.NEON_TOKYO && player.speed > 75f)) &&
            player.combatAction != CombatAction.WIPEOUT &&
            player.airborneHeight < 0.06f
        ) {
            emitAccumSpray += dt * (if (inPuddle) 40f else 15f)
            while (emitAccumSpray >= 1f) {
                emitAccumSpray -= 1f
                spawn(
                    k = KIND_SPRAY,
                    z = player.z + 6f,
                    x = player.x + (nextRand() - 0.5f) * 0.10f,
                    y = 6f,
                    velZ = -30f - nextRand() * 45f,
                    velX = (nextRand() - 0.5f) * 0.45f,
                    velY = 55f + nextRand() * 65f,
                    life = 0.26f + nextRand() * 0.20f,
                    size = 7f + nextRand() * 8f,
                    argb = if (theme == TrackTheme.NEON_TOKYO) 0x6680DEEA else 0x77DCEEF8
                )
            }
        }

        // 6. Subtle biome ambient airborne motes ahead on the highway
        if (player.speed > 20f) {
            emitAccumAmbient += dt * 11f
            val moteArgb = when (theme) {
                TrackTheme.ALPINE_VALLEY -> 0x55E3F2FDL
                TrackTheme.PACIFIC_COAST -> 0x55FFF8E1L
                TrackTheme.DESERT_CANYON -> 0x66FFCC80L
                TrackTheme.NEON_TOKYO -> if (nextRand() > 0.5f) 0x6600E5FFL else 0x66FF1E8AL
            }
            while (emitAccumAmbient >= 1f) {
                emitAccumAmbient -= 1f
                spawn(
                    k = KIND_AMBIENT,
                    z = player.z + 320f + nextRand() * 1400f,
                    x = (nextRand() - 0.5f) * 3.4f,
                    y = 40f + nextRand() * 260f,
                    velZ = -12f,
                    velX = (nextRand() - 0.5f) * 0.25f,
                    velY = (nextRand() - 0.5f) * 18f,
                    life = 1.1f + nextRand() * 0.9f,
                    size = 3.2f + nextRand() * 3.4f,
                    argb = moteArgb
                )
            }
        }
    }

    /**
     * Projects and renders all active 3D particles directly onto the Compose Canvas with zero allocations.
     */
    inline fun render(
        drawScope: DrawScope,
        baseWorldZ: Float,
        segLength: Float,
        drawDistance: Int,
        horizonY: Float,
        roadSpanY: Float,
        projectedX: (Int) -> Float,
        projectedY: (Int) -> Float,
        projectedW: (Int) -> Float,
        projectedScale: (Int) -> Float,
        projectedValid: (Int) -> Boolean,
        segClipY: FloatArray
    ) {
        val elevFactor = roadSpanY / 735f
        for (i in 0 until capacity) {
            if (!active[i]) continue
            val relSegF = (worldZ[i] - baseWorldZ) / segLength
            if (relSegF < 0.04f || relSegF >= (drawDistance - 2).toFloat()) continue
            val segI = relSegF.toInt()
            if (!projectedValid(segI) || !projectedValid(segI + 1)) continue
            val frac = relSegF - segI

            val groundY = projectedY(segI) + (projectedY(segI + 1) - projectedY(segI)) * frac
            val pScale = projectedScale(segI) + (projectedScale(segI + 1) - projectedScale(segI)) * frac
            val sy = groundY - worldY[i] * pScale * elevFactor
            if (sy <= horizonY + 2f || sy > segClipY[segI] + 10f) continue

            val cx = projectedX(segI) + (projectedX(segI + 1) - projectedX(segI)) * frac
            val roadW = projectedW(segI) + (projectedW(segI + 1) - projectedW(segI)) * frac
            val sx = cx + worldX[i] * roadW

            val lifeT = (age[i] / maxLife[i]).coerceIn(0f, 1f)
            val fade = (1f - lifeT) * (1f - (relSegF / drawDistance.toFloat()) * 1.15f).coerceIn(0f, 1f)
            if (fade <= 0.03f) continue

            val k = kind[i]
            val col = Color(colorLong[i])
            val rad = (baseSize[i] * pScale * (if (k == KIND_SMOKE) (0.7f + lifeT * 1.8f) else 1f)).coerceIn(1.1f, 38f)

            when (k) {
                KIND_SPARK -> {
                    // Glowing streaking hot spark with additive Plus blend
                    val tailDx = (-vx[i] * 8f * pScale).coerceIn(-18f, 18f)
                    val tailDy = (vy[i] * 0.045f * pScale).coerceIn(-14f, 14f)
                    drawScope.drawLine(
                        color = col.copy(alpha = (0.95f * fade).coerceIn(0f, 1f)),
                        start = Offset(sx, sy),
                        end = Offset(sx + tailDx, sy + tailDy),
                        strokeWidth = rad.coerceIn(1.4f, 4.2f),
                        cap = StrokeCap.Round,
                        blendMode = BlendMode.Plus
                    )
                }
                KIND_SMOKE -> {
                    drawScope.drawCircle(
                        color = col.copy(alpha = (0.42f * fade).coerceIn(0f, 0.45f)),
                        radius = rad,
                        center = Offset(sx, sy)
                    )
                }
                KIND_SPRAY -> {
                    drawScope.drawCircle(
                        color = col.copy(alpha = (0.48f * fade).coerceIn(0f, 0.52f)),
                        radius = rad,
                        center = Offset(sx, sy),
                        blendMode = BlendMode.Screen
                    )
                }
                KIND_AMBIENT -> {
                    drawScope.drawCircle(
                        color = col.copy(alpha = (0.55f * fade * sin(lifeT * Math.PI).toFloat()).coerceIn(0f, 0.55f)),
                        radius = rad.coerceIn(1.2f, 5.5f),
                        center = Offset(sx, sy),
                        blendMode = BlendMode.Screen
                    )
                }
                else -> {
                    // KIND_ROOST: crisp flying dirt/grass/sand clods
                    drawScope.drawRect(
                        color = col.copy(alpha = (0.88f * fade).coerceIn(0f, 0.9f)),
                        topLeft = Offset(sx - rad * 0.65f, sy - rad * 0.65f),
                        size = Size(rad * 1.3f, rad * 1.3f)
                    )
                }
            }
        }
    }

    companion object {
        @PublishedApi internal const val KIND_ROOST = 0
        @PublishedApi internal const val KIND_SPARK = 1
        @PublishedApi internal const val KIND_SMOKE = 2
        @PublishedApi internal const val KIND_SPRAY = 3
        @PublishedApi internal const val KIND_AMBIENT = 4
    }
}
