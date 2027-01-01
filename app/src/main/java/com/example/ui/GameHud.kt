package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.RoadRashGameEngine
import com.example.ui.hud.ClassicDashboardConsole
import com.example.ui.hud.chamferedHudShape
import com.example.ui.hud.formatHudClock
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DashBezelMid
import com.example.ui.theme.DashFaceplate
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.DashLedRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.PressStart2PFontFamily
import com.example.ui.theme.RetroYellow
import com.example.ui.theme.TextLight
import kotlin.math.roundToInt

@Composable
fun GameHud(
    gameEngine: RoadRashGameEngine,
    frameTickState: State<Float>,
    hudRefreshTickState: State<Int>,
    isLandscape: Boolean,
    isPaused: Boolean,
    onPauseRace: () -> Unit,
    sprites: com.example.ui.renderer.WorldSpriteBundle? = null,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    // Fixed-height HUD panels must not be clipped by the system font scale.
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        GameHudContent(
            gameEngine = gameEngine,
            frameTickState = frameTickState,
            hudRefreshTickState = hudRefreshTickState,
            isLandscape = isLandscape,
            isPaused = isPaused,
            onPauseRace = onPauseRace,
            sprites = sprites,
            modifier = modifier
        )
    }
}

@Composable
private fun GameHudContent(
    gameEngine: RoadRashGameEngine,
    frameTickState: State<Float>,
    hudRefreshTickState: State<Int>,
    isLandscape: Boolean,
    isPaused: Boolean,
    onPauseRace: () -> Unit,
    sprites: com.example.ui.renderer.WorldSpriteBundle? = null,
    modifier: Modifier = Modifier
) {
    val hudRefreshTick = hudRefreshTickState.value
    val player = gameEngine.playerBiker
    val combatEvents by gameEngine.combatEvents.collectAsState()
    val raceProgress = (player.z / gameEngine.trackLengthZ).coerceIn(0f, 1f)
    val rankText = "P${player.rank.coerceAtLeast(1)}/${RoadRashGameEngine.TOTAL_RIDERS}"
    val clockText = formatHudClock(gameEngine.hudTimeSeconds())
    val playerHpPct = ((player.health / player.maxHealth).coerceIn(0f, 1f) * 100f).roundToInt()
    val bikeHpPct = ((player.bikeHealth / player.maxBikeHealth).coerceIn(0f, 1f) * 100f).roundToInt()

    // Matches exact height of ClassicDashboardConsole
    val topTelemetryShape = remember { chamferedHudShape(cutTopStart = 0.22f, cutTopEnd = 0.08f, cutBottomStart = 0.08f, cutBottomEnd = 0.22f) }
    val utilityBtnShape = remember { chamferedHudShape(cutTopStart = 0.24f, cutTopEnd = 0.24f, cutBottomStart = 0.24f, cutBottomEnd = 0.24f) }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. TACTICAL CHAMFERED TOP TELEMETRY BAR (Preserves panoramic Alpine sky & mountains)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                .padding(horizontal = if (isLandscape) 12.dp else 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(topTelemetryShape)
                    .background(DashFaceplate.copy(alpha = 0.72f))
                    .border(1.2.dp, DashBezelMid.copy(alpha = 0.65f), topTelemetryShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = gameEngine.theme.shortName.uppercase(),
                    color = TextLight,
                    fontSize = 11.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(if (isLandscape) 96.dp else 48.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(raceProgress)
                            .height(6.dp)
                            .background(Brush.horizontalGradient(listOf(DashLedGreen, RetroYellow)))
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "KO ${player.totalKOs}",
                    color = CyberCyan,
                    fontSize = 11.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(topTelemetryShape)
                    .background(DashFaceplate.copy(alpha = 0.72f))
                    .border(1.2.dp, DashBezelMid.copy(alpha = 0.65f), topTelemetryShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = rankText,
                    color = RetroYellow,
                    fontSize = 12.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(DashBezelMid.copy(alpha = 0.65f))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = clockText,
                    color = DashLedGreen,
                    fontSize = 12.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )
                if (isLandscape) {
                    Spacer(modifier = Modifier.width(10.dp))
                    TopHealthMeter(
                        text = "HP $playerHpPct%",
                        ratio = (player.health / player.maxHealth).coerceIn(0f, 1f),
                        color = if (playerHpPct > 25) DashLedGreen else DashLedRed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TopHealthMeter(
                        text = "BIKE $bikeHpPct%",
                        ratio = (player.bikeHealth / player.maxBikeHealth).coerceIn(0f, 1f),
                        color = if (bikeHpPct > 40) DashLedGreen else DashLedRed
                    )
                }
            }

            IconButton(
                onClick = onPauseRace,
                modifier = Modifier
                    .size(48.dp)
                    .clip(utilityBtnShape)
                    .background(DashFaceplate.copy(alpha = 0.78f))
                    .border(1.4.dp, RetroYellow.copy(alpha = 0.75f), utilityBtnShape)
                    .testTag("pause_race_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = "Pause Race",
                    tint = TextLight
                )
            }
        }

        // 1.5 STARTING GRID 3 - 2 - 1 - GO! SEMAPHORE OVERLAY
        val showCountdown = !gameEngine.raceStarted || gameEngine.goBannerTimer > 0f
        if (showCountdown && !isPaused) {
            val isGo = gameEngine.raceStarted
            val stage = gameEngine.countdownStage
            val countdownLabel = if (isGo) "GO!" else stage.coerceIn(1, 3).toString()
            val accentColor = when {
                isGo -> DashLedGreen
                stage == 1 -> RetroYellow
                else -> Color(0xFFFF3D00)
            }
            val gantryShape = remember {
                chamferedHudShape(cutTopStart = 0.16f, cutTopEnd = 0.16f, cutBottomStart = 0.16f, cutBottomEnd = 0.16f)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(top = if (isLandscape) 58.dp else 64.dp)
                    .clip(gantryShape)
                    .background(DashFaceplate.copy(alpha = 0.88f))
                    .border(2.dp, accentColor, gantryShape)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val litRed = !isGo && stage <= 3
                    val litAmber = !isGo && stage <= 1
                    val litGreen = isGo
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (litRed) Color(0xFFFF1744) else Color(0xFF3A1216))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (litAmber) RetroYellow else Color(0xFF3B3009))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (litGreen) DashLedGreen else Color(0xFF0C361B))
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = countdownLabel,
                    color = accentColor,
                    fontSize = if (isLandscape) 34.sp else 38.sp,
                    fontFamily = PressStart2PFontFamily,
                    fontWeight = FontWeight.Black
                )

                if (!isGo) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (gameEngine.effectiveThrottleInput || gameEngine.effectiveNitroInput) {
                            "REVVING!"
                        } else {
                            "HOLD GAS TO REV"
                        },
                        color = if (gameEngine.effectiveThrottleInput || gameEngine.effectiveNitroInput) RetroYellow else TextLight,
                        fontSize = 10.sp,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 2. COMBAT EVENT TICKER (Upper-Center)
        val latestEvent = combatEvents.firstOrNull()
        if (latestEvent != null && System.currentTimeMillis() - latestEvent.timestamp < 1700) {
            val tickerShape = chamferedHudShape(cutTopStart = 0.25f, cutTopEnd = 0.25f, cutBottomStart = 0.25f, cutBottomEnd = 0.25f)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(top = if (isLandscape) 78.dp else 66.dp)
                    .clip(tickerShape)
                    .background(DashFaceplate.copy(alpha = 0.88f))
                    .border(1.5.dp, if (latestEvent.wasKO) RetroYellow else NeonOrange, tickerShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (latestEvent.wasKO) "KNOCKOUT! ${latestEvent.targetName.uppercase()} WIPED OUT!"
                    else "${latestEvent.attackerName.uppercase()} HIT ${latestEvent.targetName.uppercase()}!",
                    color = if (latestEvent.wasKO) RetroYellow else TextLight,
                    fontSize = if (isLandscape) 12.sp else 10.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 3. Translucent white race controls are rendered above the HUD (see ActiveRaceScreen)

        // 5. CLASSIC ROAD RASH BOTTOM DASHBOARD CONSOLE (Anchored directly to bottom safe edge)
        ClassicDashboardConsole(
            gameEngine = gameEngine,
            frameTickState = frameTickState,
            hudRefreshTick = hudRefreshTick,
            isLandscape = isLandscape,
            sprites = sprites,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(DashFaceplate.copy(alpha = 0.94f))
                .windowInsetsPadding(WindowInsets.navigationBars)
        )
    }
}

@Composable
private fun TopHealthMeter(
    text: String,
    ratio: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.width(68.dp)) {
        Text(
            text = text,
            color = TextLight,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(5.dp)
                    .background(color)
            )
        }
    }
}

