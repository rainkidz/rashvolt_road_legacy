package com.example.ui.hud

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.RoadRashGameEngine
import com.example.model.Biker
import com.example.model.CombatAction
import com.example.ui.rememberTrackBackdrop
import com.example.ui.renderer.drawFrontFacingBikerForMirror
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DashBezelDark
import com.example.ui.theme.DashBezelLight
import com.example.ui.theme.DashBezelMid
import com.example.ui.theme.DashFaceplate
import com.example.ui.theme.DashLcdBg
import com.example.ui.theme.DashLcdText
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.DashLedGreenDim
import com.example.ui.theme.DashLedRed
import com.example.ui.theme.DashLedYellow
import com.example.ui.theme.HudBarBackdrop
import com.example.ui.theme.HudBarBorder
import com.example.ui.theme.PressStart2PFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full classic Road Rash bottom dashboard console:
 * 1) 4 symmetrical equal-height status panels with crisp 2-row telemetry:
 *    [PLAYER + PLACE] | [BIKE + HP%] | [TIME + MM:SS] | [RIVAL + STATUS]
 * 2) Lower metallic console: Left Live Rear-View Mirror, Center Arched LED Cluster + Fitted LCD Odometer, Right Live Rear-View Mirror
 */
@Composable
fun ClassicDashboardConsole(
    gameEngine: RoadRashGameEngine,
    frameTickState: State<Float>,
    hudRefreshTick: Int,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val refresh = hudRefreshTick
    val player = gameEngine.playerBiker
    var rival = gameEngine.targetedOpponent
    if (rival == null) {
        var minDz = Float.MAX_VALUE
        val opponents = gameEngine.opponentBikers
        for (i in opponents.indices) {
            val op = opponents[i]
            if (!op.finished) {
                val dz = abs(op.z - player.z)
                if (dz < minDz) {
                    minDz = dz
                    rival = op
                }
            }
        }
    }
    val backdrop = rememberTrackBackdrop(gameEngine.theme)

    val clusterHeight = if (isLandscape) 94.dp else 82.dp
    val mirrorHeight = if (isLandscape) 78.dp else 68.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0xCC0A0C0F), Color(0xF20A0C0F))
                )
            ),
        verticalArrangement = Arrangement.Bottom
    ) {
        // 1. SYMMETRICAL 4-PANEL RETRO STATUS BAR STRIP (Updates at throttled HUD cadence)
        RetroStatusBarStrip(
            player = player,
            playerRank = player.rank,
            playerHealth = player.health,
            playerBikeHealth = player.bikeHealth,
            rival = rival,
            raceTimeSec = gameEngine.hudTimeSeconds().toFloat(),
            raceProgress = (player.z / gameEngine.trackLengthZ).coerceIn(0f, 1f),
            refreshTick = refresh,
            isLandscape = isLandscape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isLandscape) 12.dp else 6.dp)
        )

        Spacer(modifier = Modifier.height(3.dp))

        // 2. LOWER METALLIC CONSOLE: [LEFT MIRROR] [ARCHED SPEED CLUSTER] [RIGHT MIRROR] (60 FPS pure Canvas draw)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(clusterHeight)
                .padding(horizontal = if (isLandscape) 8.dp else 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            LiveRearViewMirror(
                gameEngine = gameEngine,
                backdrop = backdrop,
                frameTickState = frameTickState,
                isLeftMirror = true,
                modifier = Modifier
                    .weight(if (isLandscape) 0.25f else 0.26f)
                    .height(mirrorHeight)
            )

            ArchedSpeedCluster(
                gameEngine = gameEngine,
                frameTickState = frameTickState,
                modifier = Modifier
                    .weight(if (isLandscape) 0.50f else 0.48f)
                    .fillMaxHeight()
            )

            LiveRearViewMirror(
                gameEngine = gameEngine,
                backdrop = backdrop,
                frameTickState = frameTickState,
                isLeftMirror = false,
                modifier = Modifier
                    .weight(if (isLandscape) 0.25f else 0.26f)
                    .height(mirrorHeight)
            )
        }
    }
}

@Composable
private fun RetroStatusBarStrip(
    player: Biker,
    playerRank: Int,
    playerHealth: Float,
    playerBikeHealth: Float,
    rival: Biker?,
    raceTimeSec: Float,
    raceProgress: Float,
    refreshTick: Int,
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val tick = refreshTick
    val panelHeight = if (isLandscape) 48.dp else 44.dp
    val barHeight = if (isLandscape) 9.dp else 8.dp
    val primaryFont = if (isLandscape) 9.sp else 7.5.sp
    val secondaryFont = if (isLandscape) 8.sp else 6.8.sp

    val playerHpPct = ((playerHealth / player.maxHealth).coerceIn(0f, 1f) * 100f).roundToInt()
    val bikeHpPct = ((playerBikeHealth / player.maxBikeHealth).coerceIn(0f, 1f) * 100f).roundToInt()
    val mins = (raceTimeSec / 60).toInt()
    val secs = (raceTimeSec % 60).toInt()
    val timeStr = String.format("%02d:%02d", mins, secs)

    val rivalHpPct = if (rival != null) ((rival.health / rival.maxHealth).coerceIn(0f, 1f) * 100f).roundToInt() else 0
    val rivalStatusText = when {
        rival == null -> "CLEAR"
        rival.isPolice -> "POLICE $rivalHpPct%"
        abs(rival.z - player.z) < 220f -> "HP $rivalHpPct% DUEL"
        rival.z > player.z -> "HP $rivalHpPct% +${((rival.z - player.z) / 15f).roundToInt()}M"
        else -> "HP $rivalHpPct% -${((player.z - rival.z) / 15f).roundToInt()}M"
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. PLAYER PANEL
        SymmetricalStatusCell(
            barRatio = (playerHealth / player.maxHealth).coerceIn(0f, 1f),
            barOverrideColor = null,
            line1 = player.name.uppercase(),
            line2 = "HP $playerHpPct% • ${formatOrdinal(playerRank)}",
            line1Color = Color.White,
            line2Color = if (playerHpPct > 25) Color(0xFFD5DCE4) else DashLedRed,
            borderColor = if (player.hitReactionTimer > 0f) DashLedRed else HudBarBorder,
            panelHeight = panelHeight,
            barHeight = barHeight,
            primaryFont = primaryFont,
            secondaryFont = secondaryFont,
            modifier = Modifier.weight(1.18f)
        )

        // 2. BIKE DURABILITY PANEL
        SymmetricalStatusCell(
            barRatio = (player.bikeHealth / player.maxBikeHealth).coerceIn(0f, 1f),
            barOverrideColor = null,
            line1 = "BIKE",
            line2 = "$bikeHpPct% OK",
            line1Color = Color.White,
            line2Color = if (bikeHpPct > 40) DashLedGreen else DashLedRed,
            borderColor = HudBarBorder,
            panelHeight = panelHeight,
            barHeight = barHeight,
            primaryFont = primaryFont,
            secondaryFont = secondaryFont,
            modifier = Modifier.weight(0.84f)
        )

        // 3. TIMER & RACE PROGRESS PANEL
        SymmetricalStatusCell(
            barRatio = raceProgress,
            barOverrideColor = CyberCyan,
            line1 = "TIME",
            line2 = timeStr,
            line1Color = Color(0xFFA8B3BC),
            line2Color = DashLedGreen,
            borderColor = HudBarBorder,
            panelHeight = panelHeight,
            barHeight = barHeight,
            primaryFont = primaryFont,
            secondaryFont = secondaryFont,
            centerAlign = true,
            modifier = Modifier.weight(0.84f)
        )

        // 4. TARGETED RIVAL PANEL
        SymmetricalStatusCell(
            barRatio = if (rival != null) (rival.health / rival.maxHealth).coerceIn(0f, 1f) else 0f,
            barOverrideColor = null,
            line1 = rival?.name?.uppercase() ?: "RIVAL",
            line2 = rival?.speechTaunt ?: rivalStatusText,
            line1Color = if (rival?.isPolice == true) Color(0xFFFF8A80) else Color.White,
            line2Color = if (rival?.isPolice == true) DashLedRed else DashLedYellow,
            borderColor = if (rival != null && (rival.isPolice || rival.hitReactionTimer > 0f)) DashLedRed else HudBarBorder,
            panelHeight = panelHeight,
            barHeight = barHeight,
            primaryFont = primaryFont,
            secondaryFont = secondaryFont,
            modifier = Modifier.weight(1.14f)
        )
    }
}

@Composable
private fun SymmetricalStatusCell(
    barRatio: Float,
    barOverrideColor: Color?,
    line1: String,
    line2: String,
    line1Color: Color,
    line2Color: Color,
    borderColor: Color,
    panelHeight: androidx.compose.ui.unit.Dp,
    barHeight: androidx.compose.ui.unit.Dp,
    primaryFont: androidx.compose.ui.unit.TextUnit,
    secondaryFont: androidx.compose.ui.unit.TextUnit,
    centerAlign: Boolean = false,
    modifier: Modifier = Modifier
) {
    val fillColor = barOverrideColor ?: when {
        barRatio > 0.45f -> DashLedGreen
        barRatio > 0.22f -> DashLedYellow
        else -> DashLedRed
    }

    Column(
        modifier = modifier
            .height(panelHeight)
            .clip(RoundedCornerShape(3.dp))
            .background(HudBarBackdrop)
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = if (centerAlign) Alignment.CenterHorizontally else Alignment.Start
    ) {
        // Uniform top indicator bar across all 4 cards
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(Color(0xFF1D221E))
                .border(0.8.dp, Color(0xFF0A0C0B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(barRatio.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(fillColor)
            )
        }

        // Line 1 (Primary Label)
        Text(
            text = line1,
            color = line1Color,
            fontSize = primaryFont,
            lineHeight = primaryFont * 1.15f,
            fontFamily = PressStart2PFontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = if (centerAlign) TextAlign.Center else TextAlign.Start
        )

        // Line 2 (Secondary Telemetry)
        Text(
            text = line2,
            color = line2Color,
            fontSize = secondaryFont,
            lineHeight = secondaryFont * 1.15f,
            fontFamily = PressStart2PFontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = if (centerAlign) TextAlign.Center else TextAlign.Start
        )
    }
}

/**
 * Curved metallic Road Rash speedometer console with:
 * - Vertical climbing RPM LED bars (green -> yellow -> red)
 * - 3-digit 7-segment glowing green LED speedometer
 * - Horizontal Nitro/Boost LED bar
 * - Precision Canvas-rendered white-backlit digital LCD odometer (never clips!)
 */
@Composable
private fun ArchedSpeedCluster(
    gameEngine: RoadRashGameEngine,
    frameTickState: State<Float>,
    modifier: Modifier = Modifier
) {
    val outerArch = remember { Path() }
    val innerArch = remember { Path() }

    Canvas(modifier = modifier) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTickState.value

        val player = gameEngine.playerBiker
        val speedKmh = player.speed.toInt().coerceIn(0, 999)
        val rpmRatio = (player.speed / player.maxSpeed).coerceIn(0f, 1.2f)
        val nitroRatio = (player.nitroFuel / 100f).coerceIn(0f, 1f)
        val isNitroActive = player.isNitroActive
        val distanceKm = (player.z / 1500f).coerceAtLeast(0f)

        val w = size.width
        val h = size.height

        // Outer arched metallic hood silhouette
        outerArch.rewind()
        outerArch.moveTo(0f, h)
        outerArch.lineTo(w * 0.05f, h * 0.34f)
        outerArch.quadraticTo(w * 0.14f, h * 0.03f, w * 0.34f, h * 0.02f)
        outerArch.lineTo(w * 0.66f, h * 0.02f)
        outerArch.quadraticTo(w * 0.86f, h * 0.03f, w * 0.95f, h * 0.34f)
        outerArch.lineTo(w, h)
        outerArch.close()

        drawPath(
            path = outerArch,
            brush = Brush.verticalGradient(
                colors = listOf(DashBezelLight, DashBezelMid, DashBezelDark),
                startY = 0f,
                endY = h
            )
        )
        drawPath(outerArch, color = Color(0xFF0B0D10), style = Stroke(width = 2.2f))

        // Recessed dark instrument faceplate inside metallic arch
        val padX = w * 0.055f
        val padTop = h * 0.11f
        innerArch.rewind()
        innerArch.moveTo(padX, h)
        innerArch.lineTo(w * 0.095f, h * 0.38f)
        innerArch.quadraticTo(w * 0.17f, padTop, w * 0.35f, padTop)
        innerArch.lineTo(w * 0.65f, padTop)
        innerArch.quadraticTo(w * 0.83f, padTop, w * 0.905f, h * 0.38f)
        innerArch.lineTo(w - padX, h)
        innerArch.close()
        drawPath(
            path = innerArch,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF1A1E24), DashFaceplate, Color(0xFF090B0E)),
                startY = padTop,
                endY = h
            )
        )
        drawPath(innerArch, color = Color(0x55FFFFFF), style = Stroke(width = 1.5f))

        // A. LEFT: Vertical Climbing RPM Bar Graph (8 bars: green -> yellow -> red)
        val rpmCols = 8
        val rpmStartX = w * 0.105f
        val rpmAreaW = w * 0.21f
        val rpmBottomY = h * 0.87f
        val rpmMaxH = h * 0.56f
        val colGap = rpmAreaW / rpmCols
        val colW = colGap * 0.64f
        val activeCols = (rpmRatio.coerceIn(0f, 1.05f) * rpmCols).roundToInt()

        for (c in 0 until rpmCols) {
            val frac = (c + 1f) / rpmCols.toFloat()
            val barH = rpmMaxH * (0.28f + 0.72f * frac)
            val barX = rpmStartX + c * colGap
            val isLit = c < activeCols
            val barColor = when {
                c >= rpmCols - 1 -> if (isLit) DashLedRed else Color(0xFF331111)
                c >= rpmCols - 3 -> if (isLit) DashLedYellow else Color(0xFF332D10)
                else -> if (isLit) DashLedGreen else DashLedGreenDim
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(barX, rpmBottomY - barH),
                size = Size(colW, barH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }

        // B. TOP-CENTER: Glowing Green 7-Segment LED Speedometer (3 digits)
        val speedStr = speedKmh.coerceIn(0, 999).toString().padStart(3, ' ')
        val digitW = w * 0.085f
        val digitH = h * 0.36f
        val digitGap = w * 0.024f
        val totalSpeedW = digitW * 3 + digitGap * 2
        val speedStartX = w * 0.50f - totalSpeedW * 0.5f + w * 0.015f
        val speedTopY = h * 0.18f

        drawRoundRect(
            color = Color(0xFF0A0F0B),
            topLeft = Offset(speedStartX - 5f, speedTopY - 4f),
            size = Size(totalSpeedW + 10f, digitH + 8f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF2B352D),
            topLeft = Offset(speedStartX - 5f, speedTopY - 4f),
            size = Size(totalSpeedW + 10f, digitH + 8f),
            cornerRadius = CornerRadius(4f, 4f),
            style = Stroke(width = 1.2f)
        )

        for (d in 0 until 3) {
            val ch = speedStr[d]
            val dx = speedStartX + d * (digitW + digitGap)
            drawSevenSegmentDigit(
                digit = ch,
                topLeft = Offset(dx, speedTopY),
                size = Size(digitW, digitH),
                litColor = DashLedGreen,
                dimColor = DashLedGreenDim
            )
        }

        // C. BOTTOM-CENTER: Horizontal Nitro / Boost Segmented LED Bar (12 segments)
        val segCount = 12
        val boostStartX = w * 0.34f
        val boostW = w * 0.35f
        val boostY = h * 0.68f
        val boostH = h * 0.17f
        val segStep = boostW / segCount
        val segW = segStep * 0.68f
        val litSegs = (nitroRatio * segCount).roundToInt()

        for (i in 0 until segCount) {
            val sx = boostStartX + i * segStep
            val isLit = i < litSegs
            val col = when {
                isNitroActive && isLit -> CyberCyan
                i >= segCount - 3 -> if (isLit) DashLedYellow else Color(0xFF332D10)
                else -> if (isLit) DashLedGreen else DashLedGreenDim
            }
            drawRoundRect(
                color = col,
                topLeft = Offset(sx, boostY),
                size = Size(segW, boostH),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }

        // D. BOTTOM-RIGHT: Recessed White-Backlit Digital LCD Odometer (Precision-fitted vector digits!)
        val lcdX = w * 0.72f
        val lcdY = h * 0.63f
        val lcdW = w * 0.185f
        val lcdH = h * 0.24f
        drawRoundRect(
            color = Color(0xFF2D3338),
            topLeft = Offset(lcdX - 2f, lcdY - 2f),
            size = Size(lcdW + 4f, lcdH + 4f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = DashLcdBg,
            topLeft = Offset(lcdX, lcdY),
            size = Size(lcdW, lcdH),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Render 3 crisp 7-segment LCD digits + decimal dot (e.g., "02.4") centered cleanly inside LCD box
        val tenths = ((distanceKm.coerceIn(0f, 99.9f)) * 10f).roundToInt()
        val d1 = ((tenths / 100) % 10).digitToChar()
        val d2 = ((tenths / 10) % 10).digitToChar()
        val d3 = (tenths % 10).digitToChar()

        val lcdPadX = lcdW * 0.10f
        val lcdPadY = lcdH * 0.18f
        val innerW = lcdW - lcdPadX * 2f
        val innerH = lcdH - lcdPadY * 2f
        val miniW = innerW * 0.24f
        val miniGap = innerW * 0.08f
        val dotSpace = innerW * 0.12f

        val xD1 = lcdX + lcdPadX
        val xD2 = xD1 + miniW + miniGap
        val xDot = xD2 + miniW + dotSpace * 0.45f
        val xD3 = xD2 + miniW + dotSpace
        val lcdDim = Color(0xFFCFD6CE)

        drawSevenSegmentDigit(d1, Offset(xD1, lcdY + lcdPadY), Size(miniW, innerH), DashLcdText, lcdDim, strokeScale = 0.20f)
        drawSevenSegmentDigit(d2, Offset(xD2, lcdY + lcdPadY), Size(miniW, innerH), DashLcdText, lcdDim, strokeScale = 0.20f)
        drawCircle(DashLcdText, radius = (innerH * 0.09f).coerceAtLeast(1.2f), center = Offset(xDot, lcdY + lcdPadY + innerH * 0.90f))
        drawSevenSegmentDigit(d3, Offset(xD3, lcdY + lcdPadY), Size(miniW, innerH), DashLcdText, lcdDim, strokeScale = 0.20f)
    }
}

/**
 * Live Rear-View Mirror showing the reversed highway behind the player, mountain horizon,
 * wet puddles, and real-time approaching rivals/police bikes (front-facing with glowing headlights).
 */
@Composable
private fun LiveRearViewMirror(
    gameEngine: RoadRashGameEngine,
    backdrop: ImageBitmap,
    frameTickState: State<Float>,
    isLeftMirror: Boolean,
    modifier: Modifier = Modifier
) {
    val roadPath = remember { Path() }
    val approachingBehind = remember { ArrayList<Biker>(8) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
            .background(DashBezelDark)
            .padding(2.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTickState.value

            val player = gameEngine.playerBiker
            val theme = gameEngine.theme

            approachingBehind.clear()
            var threatClose = false
            val opponents = gameEngine.opponentBikers
            for (i in opponents.indices) {
                val op = opponents[i]
                val relZ = op.z - player.z
                val sideMatches = if (isLeftMirror) (op.x <= player.x + 0.35f) else (op.x >= player.x - 0.35f)
                if (relZ in -1200f..-15f && sideMatches && op.combatAction != CombatAction.WIPEOUT) {
                    approachingBehind.add(op)
                    if (abs(relZ) < 380f) threatClose = true
                }
            }
            if (approachingBehind.size > 1) {
                approachingBehind.sortBy { it.z }
            }

            val w = size.width
            val h = size.height
            val horizonY = h * 0.45f

            drawImage(
                image = backdrop,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(backdrop.width, backdrop.height),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(w.roundToInt().coerceAtLeast(1), (horizonY + 8f).roundToInt().coerceAtLeast(1))
            )

            drawRect(
                color = Color(theme.groundColor),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )

            val vanishX = w * (if (isLeftMirror) 0.58f else 0.42f) - player.x * w * 0.14f
            val roadBottomHalfW = w * 0.62f
            val roadTopHalfW = w * 0.08f
            roadPath.rewind()
            roadPath.moveTo(vanishX - roadTopHalfW, horizonY)
            roadPath.lineTo(vanishX + roadTopHalfW, horizonY)
            roadPath.lineTo(w * 0.5f + roadBottomHalfW, h)
            roadPath.lineTo(w * 0.5f - roadBottomHalfW, h)
            roadPath.close()
            drawPath(roadPath, Color(theme.roadDark))

            if (theme.hasPuddles) {
                val mirrorPuddleT = ((player.z * 0.008f) % 1f)
                val py = horizonY + (h - horizonY) * (0.25f + mirrorPuddleT * 0.72f)
                val pw = w * (0.14f + mirrorPuddleT * 0.28f)
                val ph = h * (0.04f + mirrorPuddleT * 0.09f)
                drawOval(
                    color = Color(theme.puddleSkyColor).copy(alpha = (0.34f * (1f - mirrorPuddleT * 0.4f)).coerceIn(0.1f, 0.35f)),
                    topLeft = Offset(vanishX - pw * 0.65f, py - ph * 0.5f),
                    size = Size(pw, ph)
                )
            }

            val dashPhase = ((player.z * 0.015f) % 1f)
            for (step in 0..4) {
                val t = ((step + dashPhase) / 5f).coerceIn(0.05f, 0.98f)
                val yTop = horizonY + (h - horizonY) * (t * t)
                val yBot = horizonY + (h - horizonY) * ((t + 0.11f).coerceAtMost(1f)).let { it * it }
                val cx = vanishX + (w * 0.5f - vanishX) * t
                val lw = (1.5f + t * 3.5f)
                drawRect(
                    color = Color(theme.centerLineColor),
                    topLeft = Offset(cx - lw * 0.5f, yTop),
                    size = Size(lw, (yBot - yTop).coerceAtLeast(1f))
                )
            }

            for (i in approachingBehind.indices) {
                val op = approachingBehind[i]
                val distBehind = (player.z - op.z).coerceIn(15f, 1200f)
                val depthRatio = (1f - (distBehind / 1200f)).coerceIn(0.08f, 1f)
                val perspective = depthRatio * depthRatio
                val bikeY = horizonY + (h - horizonY) * (0.22f + perspective * 0.78f)
                val dxRel = (op.x - player.x).coerceIn(-1.2f, 1.2f)
                val bikeX = (w * 0.5f + dxRel * w * (0.28f + perspective * 0.35f)).coerceIn(w * 0.14f, w * 0.86f)
                val bikeScale = (0.22f + perspective * 0.78f) * (h / 92f)

                drawFrontFacingBikerForMirror(
                    biker = op,
                    x = bikeX,
                    y = bikeY,
                    scale = bikeScale
                )
            }

            drawLine(
                color = Color(0x28FFFFFF),
                start = Offset(w * 0.08f, 0f),
                end = Offset(w * 0.34f, h),
                strokeWidth = w * 0.14f
            )

            // Draw bezel border directly in draw phase so threat flash never triggers recomposition
            val borderColor = if (threatClose && ((System.currentTimeMillis() / 220) % 2 == 0L)) DashLedRed else DashBezelLight
            drawRect(
                color = borderColor,
                topLeft = Offset.Zero,
                size = Size(w, h),
                style = Stroke(width = 3.5f)
            )
        }
    }
}

private fun DrawScope.drawSevenSegmentDigit(
    digit: Char,
    topLeft: Offset,
    size: Size,
    litColor: Color,
    dimColor: Color,
    strokeScale: Float = 0.17f
) {
    val mask = when (digit) {
        '0' -> 0b1111110
        '1' -> 0b0110000
        '2' -> 0b1101101
        '3' -> 0b1111001
        '4' -> 0b0110011
        '5' -> 0b1011011
        '6' -> 0b1011111
        '7' -> 0b1110000
        '8' -> 0b1111111
        '9' -> 0b1111011
        else -> 0b0000000
    }

    val x = topLeft.x
    val y = topLeft.y
    val w = size.width
    val h = size.height
    val midY = y + h * 0.5f
    val stroke = (w * strokeScale).coerceIn(1.5f, 6f)
    val pad = stroke * 0.6f

    fun segColor(bit: Int) = if ((mask and (1 shl bit)) != 0) litColor else dimColor

    drawLine(segColor(6), Offset(x + pad, y + stroke * 0.5f), Offset(x + w - pad, y + stroke * 0.5f), stroke, StrokeCap.Round)
    drawLine(segColor(5), Offset(x + w - stroke * 0.5f, y + pad), Offset(x + w - stroke * 0.5f, midY - pad), stroke, StrokeCap.Round)
    drawLine(segColor(4), Offset(x + w - stroke * 0.5f, midY + pad), Offset(x + w - stroke * 0.5f, y + h - pad), stroke, StrokeCap.Round)
    drawLine(segColor(3), Offset(x + pad, y + h - stroke * 0.5f), Offset(x + w - pad, y + h - stroke * 0.5f), stroke, StrokeCap.Round)
    drawLine(segColor(2), Offset(x + stroke * 0.5f, midY + pad), Offset(x + stroke * 0.5f, y + h - pad), stroke, StrokeCap.Round)
    drawLine(segColor(1), Offset(x + stroke * 0.5f, y + pad), Offset(x + stroke * 0.5f, midY - pad), stroke, StrokeCap.Round)
    drawLine(segColor(0), Offset(x + pad, midY), Offset(x + w - pad, midY), stroke, StrokeCap.Round)
}

private fun formatOrdinal(rank: Int): String = when (rank) {
    1 -> "1ST"
    2 -> "2ND"
    3 -> "3RD"
    else -> "${rank}TH"
}
