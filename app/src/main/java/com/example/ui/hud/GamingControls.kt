package com.example.ui.hud

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.RoadRashGameEngine
import com.example.model.CombatAction
import com.example.model.WeaponType
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DashBezelDark
import com.example.ui.theme.DashBezelLight
import com.example.ui.theme.DashBezelMid
import com.example.ui.theme.DashFaceplate
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.HealthRed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NitroBlue
import com.example.ui.theme.RetroYellow
import com.example.ui.theme.TextLight
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Custom chamfered sports-cockpit polygon shape so HUD triggers look like sculpted
 * superbike/arcade hardware rather than generic rounded squares.
 */
fun chamferedHudShape(
    cutTopStart: Float = 0.18f,
    cutTopEnd: Float = 0.06f,
    cutBottomStart: Float = 0.06f,
    cutBottomEnd: Float = 0.18f
): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val ts = minOf(w, h) * cutTopStart
    val te = minOf(w, h) * cutTopEnd
    val bs = minOf(w, h) * cutBottomStart
    val be = minOf(w, h) * cutBottomEnd

    moveTo(ts, 0f)
    lineTo(w - te, 0f)
    lineTo(w, te)
    lineTo(w, h - be)
    lineTo(w - be, h)
    lineTo(bs, h)
    lineTo(0f, h - bs)
    lineTo(0f, ts)
    close()
}

/**
 * Left ergonomic steering zone:
 * Curved handlebar Analog Steering Thumb-Pad (supports smooth analog slide + quick edge tap)
 */
@Composable
fun LeftHandlebarControlCluster(
    gameEngine: RoadRashGameEngine,
    isLandscape: Boolean,
    steerValue: Float = gameEngine.effectiveSteerInput,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.alpha(if (abs(steerValue) > 0.05f) 0.45f else 0.14f),
        horizontalAlignment = Alignment.Start
    ) {
        AnalogSteeringThumbPad(
            gameEngine = gameEngine,
            steerValue = steerValue,
            padWidth = if (isLandscape) 240.dp else 196.dp,
            padHeight = if (isLandscape) 86.dp else 74.dp
        )
    }
}

/**
 * Curved handlebar-yoke analog thumb slider.
 * Dragging or tapping anywhere along the arc produces smooth analog steering (-1f..1f)
 * with a glowing thumb puck that curves slightly up at the ends like superbike clip-ons.
 */
@Composable
fun AnalogSteeringThumbPad(
    gameEngine: RoadRashGameEngine,
    steerValue: Float = gameEngine.effectiveSteerInput,
    padWidth: Dp,
    padHeight: Dp,
    modifier: Modifier = Modifier
) {
    val currentEngine by rememberUpdatedState(gameEngine)
    var rawSteer by remember(gameEngine) { mutableFloatStateOf(0f) }
    var isEngaged by remember(gameEngine) { mutableStateOf(false) }

    val displayTarget = if (isEngaged) rawSteer else steerValue
    val showEngaged = isEngaged || abs(steerValue) > 0.05f

    val puckDisplaySteer by animateFloatAsState(
        targetValue = displayTarget,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 750f),
        label = "steer_puck"
    )

    DisposableEffect(gameEngine) {
        onDispose {
            currentEngine.steerInput = 0f
        }
    }

    val computeSteer: (Float, Float) -> Float = { x, widthPx ->
        val half = (widthPx * 0.5f).coerceAtLeast(1f)
        val normalized = ((x - half) / (half * 0.64f)).coerceIn(-1f, 1f)
        // Quick initial cornering bite + full edge lock inside bezel margin
        val mag = abs(normalized)
        if (mag < 0.06f) 0f else (sign(normalized) * (0.28f + 0.72f * sqrt(mag))).coerceIn(-1f, 1f)
    }

    Box(
        modifier = modifier
            .size(width = padWidth, height = padHeight)
            .pointerInput(gameEngine) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isEngaged = true
                    rawSteer = computeSteer(down.position.x, size.width.toFloat())
                    currentEngine.steerInput = rawSteer
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val activePointer = event.changes.firstOrNull { it.id == down.id }
                            if (activePointer == null || !activePointer.pressed) {
                                break
                            }
                            rawSteer = computeSteer(activePointer.position.x, size.width.toFloat())
                            currentEngine.steerInput = rawSteer
                            activePointer.consume()
                        }
                    } finally {
                        isEngaged = false
                        rawSteer = 0f
                        currentEngine.steerInput = 0f
                    }
                }
            }
    ) {
        // Accessible semantic/test-tag targets for left & right zones (non-consuming)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .testTag("steer_left_button")
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .testTag("steer_right_button")
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = w * 0.5f
            val baseCenterY = h * 0.56f
            val arcLift = h * 0.16f

            // Curved handlebar yoke chassis path
            val outerArc = Path().apply {
                moveTo(w * 0.03f, h * 0.18f)
                quadraticTo(centerX, h * 0.42f, w * 0.97f, h * 0.18f)
                lineTo(w, h * 0.62f)
                lineTo(w * 0.91f, h * 0.92f)
                quadraticTo(centerX, h * 1.02f, w * 0.09f, h * 0.92f)
                lineTo(0f, h * 0.62f)
                close()
            }

            drawPath(
                path = outerArc,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        DashFaceplate.copy(alpha = 0.78f),
                        DashBezelDark.copy(alpha = 0.84f)
                    )
                )
            )
            drawPath(
                path = outerArc,
                color = if (showEngaged) NeonAmber.copy(alpha = 0.88f) else DashBezelMid.copy(alpha = 0.65f),
                style = Stroke(width = if (showEngaged) 2.2f else 1.5f, join = StrokeJoin.Round)
            )

            // Recessed curved steering groove track
            val trackPath = Path().apply {
                moveTo(w * 0.13f, baseCenterY - arcLift)
                quadraticTo(centerX, baseCenterY + h * 0.10f, w * 0.87f, baseCenterY - arcLift)
            }
            drawPath(
                path = trackPath,
                color = Color.Black.copy(alpha = 0.62f),
                style = Stroke(width = h * 0.24f, cap = StrokeCap.Round)
            )
            drawPath(
                path = trackPath,
                color = DashBezelMid.copy(alpha = 0.35f),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round)
            )

            // Active glowing steer arc from center to thumb puck
            val puckT = (puckDisplaySteer + 1f) * 0.5f // 0..1
            val startX = w * 0.13f
            val endX = w * 0.87f
            val puckX = startX + (endX - startX) * puckT
            // Quadratic curve y evaluation around center
            val u = (puckDisplaySteer).coerceIn(-1f, 1f)
            val puckY = baseCenterY + h * 0.02f - (u * u) * arcLift

            if (abs(puckDisplaySteer) > 0.05f) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(NeonAmber.copy(alpha = 0.25f), NeonAmber.copy(alpha = 0.9f)),
                        startX = minOf(centerX, puckX),
                        endX = maxOf(centerX, puckX)
                    ),
                    start = Offset(centerX, baseCenterY + h * 0.02f),
                    end = Offset(puckX, puckY),
                    strokeWidth = h * 0.13f,
                    cap = StrokeCap.Round
                )
            }

            // Center detent notch + left/right chevrons
            drawLine(
                color = TextLight.copy(alpha = 0.45f),
                start = Offset(centerX, baseCenterY - h * 0.12f),
                end = Offset(centerX, baseCenterY + h * 0.14f),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )

            val leftGlow = if (puckDisplaySteer < -0.15f) NeonAmber else TextLight.copy(alpha = 0.6f)
            val rightGlow = if (puckDisplaySteer > 0.15f) NeonAmber else TextLight.copy(alpha = 0.6f)

            drawChevron(Offset(w * 0.11f, baseCenterY - arcLift), pointingLeft = true, sizePx = h * 0.13f, color = leftGlow)
            drawChevron(Offset(w * 0.17f, baseCenterY - arcLift * 0.72f), pointingLeft = true, sizePx = h * 0.10f, color = leftGlow.copy(alpha = 0.65f))
            drawChevron(Offset(w * 0.89f, baseCenterY - arcLift), pointingLeft = false, sizePx = h * 0.13f, color = rightGlow)
            drawChevron(Offset(w * 0.83f, baseCenterY - arcLift * 0.72f), pointingLeft = false, sizePx = h * 0.10f, color = rightGlow.copy(alpha = 0.65f))

            // Tactile hexagonal-style metallic thumb puck
            val puckR = h * (if (showEngaged) 0.29f else 0.25f)
            if (showEngaged) {
                drawCircle(
                    color = NeonAmber.copy(alpha = 0.34f),
                    radius = puckR * 1.45f,
                    center = Offset(puckX, puckY)
                )
            }
            val puckPath = Path().apply {
                moveTo(puckX - puckR * 0.65f, puckY - puckR)
                lineTo(puckX + puckR * 0.65f, puckY - puckR)
                lineTo(puckX + puckR * 1.05f, puckY)
                lineTo(puckX + puckR * 0.65f, puckY + puckR)
                lineTo(puckX - puckR * 0.65f, puckY + puckR)
                lineTo(puckX - puckR * 1.05f, puckY)
                close()
            }
            drawPath(
                path = puckPath,
                brush = Brush.verticalGradient(
                    colors = listOf(DashBezelLight.copy(alpha = 0.92f), DashBezelMid, DashBezelDark),
                    startY = puckY - puckR,
                    endY = puckY + puckR
                )
            )
            drawPath(
                path = puckPath,
                color = if (showEngaged) NeonAmber else TextLight.copy(alpha = 0.8f),
                style = Stroke(width = 2.2f, join = StrokeJoin.Round)
            )
            // Glowing core dot + grip bars on thumb puck
            drawCircle(
                color = if (showEngaged) NeonAmber else RetroYellow.copy(alpha = 0.75f),
                radius = puckR * 0.26f,
                center = Offset(puckX, puckY)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChevron(
    tip: Offset,
    pointingLeft: Boolean,
    sizePx: Float,
    color: Color
) {
    val dir = if (pointingLeft) 1f else -1f
    val path = Path().apply {
        moveTo(tip.x + dir * sizePx, tip.y - sizePx * 0.7f)
        lineTo(tip.x, tip.y)
        lineTo(tip.x + dir * sizePx, tip.y + sizePx * 0.7f)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
fun ChamferedBrakePedal(
    isActive: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    width: Dp,
    height: Dp,
    inputKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var pressed by remember(inputKey) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "brake_scale"
    )
    val shape = remember {
        chamferedHudShape(cutTopStart = 0.14f, cutTopEnd = 0.34f, cutBottomStart = 0.22f, cutBottomEnd = 0.10f)
    }

    DisposableEffect(inputKey) {
        onDispose { currentOnRelease() }
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .testTag("brake_button")
            .pointerInput(inputKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnPress()
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null || !pointer.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnRelease()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = if (pressed || isActive) {
                        listOf(HealthRed.copy(alpha = 0.42f), DashFaceplate.copy(alpha = 0.85f))
                    } else {
                        listOf(DashFaceplate.copy(alpha = 0.78f), DashBezelDark.copy(alpha = 0.72f))
                    }
                )
            )
            // Angled danger stripes on left caliper edge
            val brakeEngaged = pressed || isActive
            val isCompact = width < 80.dp
            val stripeCount = if (isCompact) 2 else 3
            for (i in 0 until stripeCount) {
                val sx = if (isCompact) w * (0.08f + i * 0.06f) else w * (0.09f + i * 0.075f)
                drawLine(
                    color = HealthRed.copy(alpha = if (brakeEngaged) 0.95f else 0.6f),
                    start = Offset(sx, h * 0.24f),
                    end = Offset(sx - w * 0.04f, h * 0.76f),
                    strokeWidth = if (isCompact) 2.5f else 3f,
                    cap = StrokeCap.Round
                )
            }
            // Outer metallic crimson border outline
            drawRect(
                color = HealthRed.copy(alpha = if (brakeEngaged) 1f else 0.76f),
                style = Stroke(width = if (brakeEngaged) 4f else 2.5f)
            )
        }

        val isCompact = width < 80.dp
        Text(
            text = if (isCompact) "BRK" else "BRAKE",
            color = if (pressed || isActive) TextLight else HealthRed,
            fontSize = when {
                width < 60.dp -> 10.sp
                isCompact -> 11.sp
                else -> 13.sp
            },
            letterSpacing = if (isCompact) 0.8.sp else 1.4.sp,
            maxLines = 1,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(start = if (isCompact) 6.dp else 16.dp)
        )
    }
}

/**
 * Right ergonomic zone:
 * Swept arc of tactical chamfered combat triggers (WPN, PUNCH, KICK) arching cleanly
 * above the compact BRK / NOS / GAS lower thumb row.
 */
@Composable
fun SweptCombatAndThrottleArc(
    gameEngine: RoadRashGameEngine,
    isLandscape: Boolean,
    speedRatio: Float = (gameEngine.playerBiker.speed / gameEngine.playerBiker.maxSpeed).coerceIn(0f, 1.2f),
    nitroRatio: Float = (gameEngine.playerBiker.nitroFuel / 100f).coerceIn(0f, 1f),
    throttleActive: Boolean = gameEngine.effectiveThrottleInput,
    brakeActive: Boolean = gameEngine.effectiveBrakeInput,
    nitroActive: Boolean = gameEngine.playerBiker.isNitroActive || gameEngine.effectiveNitroInput,
    modifier: Modifier = Modifier
) {
    val player = gameEngine.playerBiker
    val hasWeapon = player.weapon != WeaponType.FISTS
    val gasW = if (isLandscape) 82.dp else 68.dp
    val gasH = if (isLandscape) 60.dp else 52.dp
    val nosW = if (isLandscape) 64.dp else 52.dp
    val nosH = if (isLandscape) 50.dp else 48.dp
    val brkW = if (isLandscape) 64.dp else 52.dp
    val brkH = if (isLandscape) 50.dp else 48.dp
    val combatW = if (isLandscape) 56.dp else 52.dp
    val combatH = if (isLandscape) 50.dp else 48.dp

    Column(
        modifier = if (isLandscape) modifier else modifier.alpha(0.78f),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 6.dp)
    ) {
        // Upper swept combat arc (stepped offsets follow right-thumb pivot curve)
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (hasWeapon) {
                val weaponTag = when (player.weapon) {
                    WeaponType.CHAIN -> "CHAIN"
                    WeaponType.BATON -> "BATON"
                    WeaponType.CROWBAR -> "BAR"
                    WeaponType.FISTS -> "WPN"
                }
                TacticalCombatTrigger(
                    icon = Icons.Default.FlashOn,
                    label = weaponTag,
                    accentColor = CyberCyan,
                    shape = remember {
                        chamferedHudShape(cutTopStart = 0.28f, cutTopEnd = 0.08f, cutBottomStart = 0.08f, cutBottomEnd = 0.22f)
                    },
                    onTrigger = { gameEngine.triggerPlayerAttack(CombatAction.WEAPON_ATTACK) },
                    inputKey = gameEngine,
                    modifier = Modifier
                        .offset(y = (-12).dp)
                        .size(width = combatW, height = combatH)
                        .testTag("weapon_button")
                )
            }

            TacticalCombatTrigger(
                icon = Icons.Default.SportsMma,
                label = "PUNCH",
                accentColor = NeonOrange,
                shape = remember {
                    chamferedHudShape(cutTopStart = 0.24f, cutTopEnd = 0.12f, cutBottomStart = 0.10f, cutBottomEnd = 0.22f)
                },
                onTrigger = { gameEngine.triggerSmartAttack(isKick = false) },
                inputKey = gameEngine,
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .size(width = combatW, height = combatH)
                    .testTag("punch_button")
            )

            TacticalCombatTrigger(
                icon = Icons.Default.PanTool,
                label = "KICK",
                accentColor = RetroYellow,
                shape = remember {
                    chamferedHudShape(cutTopStart = 0.14f, cutTopEnd = 0.28f, cutBottomStart = 0.18f, cutBottomEnd = 0.08f)
                },
                onTrigger = { gameEngine.triggerSmartAttack(isKick = true) },
                inputKey = gameEngine,
                modifier = Modifier
                    .size(width = combatW, height = combatH)
                    .testTag("kick_button")
            )
        }

        // Lower thumb base: Compact [BRK] [NOS] [GAS] row anchored for natural right-thumb control
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 5.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ChamferedBrakePedal(
                isActive = brakeActive,
                onPress = { gameEngine.brakeInput = true },
                onRelease = { gameEngine.brakeInput = false },
                width = brkW,
                height = brkH,
                inputKey = gameEngine,
                modifier = Modifier.offset(y = (-4).dp)
            )

            NitroWedgeTrigger(
                nitroRatio = nitroRatio,
                isNitroActive = nitroActive,
                onPress = { gameEngine.nitroInput = true },
                onRelease = { gameEngine.nitroInput = false },
                width = nosW,
                height = nosH,
                inputKey = gameEngine,
                modifier = Modifier.offset(y = (-4).dp)
            )

            SculptedGasTrigger(
                speedRatio = speedRatio,
                isActive = throttleActive,
                onPress = { gameEngine.throttleInput = true },
                onRelease = { gameEngine.throttleInput = false },
                width = gasW,
                height = gasH,
                inputKey = gameEngine
            )
        }
    }
}

@Composable
private fun TacticalCombatTrigger(
    icon: ImageVector,
    label: String,
    accentColor: Color,
    shape: Shape,
    onTrigger: () -> Unit,
    inputKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    var pressed by remember(inputKey) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 1000f),
        label = "combat_trigger"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (pressed) {
                        listOf(accentColor.copy(alpha = 0.45f), DashFaceplate.copy(alpha = 0.90f))
                    } else {
                        listOf(DashFaceplate.copy(alpha = 0.78f), DashBezelDark.copy(alpha = 0.72f))
                    }
                )
            )
            .pointerInput(inputKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnTrigger()
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null || !pointer.pressed) break
                        }
                    } finally {
                        pressed = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawLine(
                color = accentColor.copy(alpha = if (pressed) 1f else 0.85f),
                start = Offset(w * 0.18f, 3f),
                end = Offset(w * 0.82f, 3f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                color = accentColor.copy(alpha = if (pressed) 0.95f else 0.58f),
                topLeft = Offset(1.5f, 1.5f),
                size = Size(w - 3f, h - 3f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = if (pressed) 2.8f else 1.6f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (pressed) TextLight else accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                color = TextLight.copy(alpha = 0.94f),
                fontSize = 8.sp,
                letterSpacing = 0.7.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun NitroWedgeTrigger(
    nitroRatio: Float,
    isNitroActive: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    width: Dp,
    height: Dp,
    inputKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var pressed by remember(inputKey) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 950f),
        label = "nos_scale"
    )
    val shape = remember {
        chamferedHudShape(cutTopStart = 0.30f, cutTopEnd = 0.08f, cutBottomStart = 0.12f, cutBottomEnd = 0.22f)
    }

    DisposableEffect(inputKey) {
        onDispose { currentOnRelease() }
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .testTag("nitro_button")
            .pointerInput(inputKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnPress()
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null || !pointer.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnRelease()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val activeColor = if (isNitroActive) CyberCyan else NitroBlue
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (pressed || isNitroActive) {
                        listOf(CyberCyan.copy(alpha = 0.42f), DashFaceplate.copy(alpha = 0.88f))
                    } else {
                        listOf(DashFaceplate.copy(alpha = 0.78f), DashBezelDark.copy(alpha = 0.74f))
                    }
                )
            )
            // Live Nitro Fuel micro-gauge along the bottom edge
            val barW = (w * 0.74f) * nitroRatio
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.13f, h * 0.75f),
                size = Size(w * 0.74f, h * 0.12f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            if (barW > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(w * 0.13f, h * 0.75f),
                    size = Size(barW, h * 0.12f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
            drawRect(
                color = activeColor.copy(alpha = if (pressed || isNitroActive) 1f else 0.72f),
                style = Stroke(width = if (pressed || isNitroActive) 3.5f else 2f)
            )
        }

        Text(
            text = "NOS",
            color = if (pressed || isNitroActive) TextLight else activeColor,
            fontSize = 13.sp,
            letterSpacing = 1.2.sp,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
}

@Composable
private fun SculptedGasTrigger(
    speedRatio: Float,
    isActive: Boolean,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    width: Dp,
    height: Dp,
    inputKey: Any = Unit,
    modifier: Modifier = Modifier
) {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var pressed by remember(inputKey) { mutableStateOf(false) }
    val gasEngaged = pressed || isActive
    val scale by animateFloatAsState(
        targetValue = if (gasEngaged) 0.94f else 1f,
        animationSpec = spring(stiffness = 950f),
        label = "gas_scale"
    )
    val shape = remember {
        chamferedHudShape(cutTopStart = 0.34f, cutTopEnd = 0.10f, cutBottomStart = 0.10f, cutBottomEnd = 0.18f)
    }

    DisposableEffect(inputKey) {
        onDispose { currentOnRelease() }
    }

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .testTag("throttle_button")
            .pointerInput(inputKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    currentOnPress()
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val pointer = event.changes.firstOrNull { it.id == down.id }
                            if (pointer == null || !pointer.pressed) break
                        }
                    } finally {
                        pressed = false
                        currentOnRelease()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (gasEngaged) {
                        listOf(HealthGreen.copy(alpha = 0.40f), DashFaceplate.copy(alpha = 0.88f))
                    } else {
                        listOf(DashFaceplate.copy(alpha = 0.80f), DashBezelDark.copy(alpha = 0.74f))
                    }
                )
            )
            // Traction / RPM grip bars on right edge
            val litBars = (speedRatio.coerceIn(0f, 1f) * 3f).toInt()
            for (i in 0..2) {
                val by = h * (0.24f + i * 0.22f)
                val barCol = if (gasEngaged || (2 - i) < litBars) DashLedGreen else HealthGreen.copy(alpha = 0.35f)
                drawLine(
                    color = barCol,
                    start = Offset(w * 0.76f, by),
                    end = Offset(w * 0.90f, by - h * 0.06f),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
            drawRect(
                color = HealthGreen.copy(alpha = if (gasEngaged) 1f else 0.78f),
                style = Stroke(width = if (gasEngaged) 4f else 2.2f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(end = 10.dp)
        ) {
            Text(
                text = "GAS",
                color = if (gasEngaged) TextLight else HealthGreen,
                fontSize = 15.sp,
                letterSpacing = 1.4.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Black
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "THROTTLE",
                color = TextLight.copy(alpha = 0.68f),
                fontSize = 7.sp,
                letterSpacing = 0.8.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
