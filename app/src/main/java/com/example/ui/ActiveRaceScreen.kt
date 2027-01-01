package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.GarageRepository
import com.example.data.TimeAttackRecordStore
import com.example.engine.RetroSoundEngine
import com.example.engine.music
import com.example.game.RoadRashGameEngine
import com.example.model.RaceMode
import com.example.model.TrackTheme
import com.example.ui.controls.ControlLayoutEditor
import com.example.ui.controls.ControlPos
import com.example.ui.controls.ControlTutorialOverlay
import com.example.ui.controls.RaceControl
import com.example.ui.controls.RaceControlLayoutStore
import com.example.ui.controls.RaceTouchControls
import com.example.ui.hud.raceDashboardContentHeightDp
import com.example.ui.renderer.rememberWorldSpriteBundle
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DashLedGreen
import kotlinx.coroutines.isActive

@Composable
internal fun AutoPauseOnWindowLeave(onLeaveForeground: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowInfo = LocalWindowInfo.current
    val currentOnLeave by rememberUpdatedState(onLeaveForeground)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) currentOnLeave()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(windowInfo) {
        var hasHeldFocus = false
        snapshotFlow { windowInfo.isWindowFocused }.collect { focused ->
            if (focused) {
                hasHeldFocus = true
            } else if (hasHeldFocus) {
                currentOnLeave()
            }
        }
    }
}

@Composable
fun ActiveRaceScreen(
    theme: TrackTheme,
    raceMode: RaceMode = RaceMode.CAREER,
    garageRepo: GarageRepository,
    soundEngine: RetroSoundEngine,
    onActiveRaceEngineChanged: (RoadRashGameEngine?) -> Unit = {},
    onExitRace: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Back pauses the race (opens pause menu) instead of discarding progress
    var isPaused by remember { mutableStateOf(false) }
    var showControlEditor by remember { mutableStateOf(false) }

    val profile by garageRepo.profile.collectAsState()
    var raceRunKey by remember { mutableIntStateOf(0) }
    var isMutedState by remember { mutableStateOf(soundEngine.isMuted) }
    val context = LocalContext.current
    var showControlTutorial by remember(raceRunKey) {
        mutableStateOf(!RaceControlLayoutStore.tutorialSeen(context))
    }
    val dismissControlTutorial = {
        RaceControlLayoutStore.markTutorialSeen(context)
        showControlTutorial = false
    }

    val gameEngine = remember(theme, raceMode, raceRunKey) {
        RoadRashGameEngine(
            theme = theme,
            playerProfile = profile,
            soundEngine = soundEngine,
            raceMode = raceMode
        )
    }

    val isFinished by gameEngine.raceFinished.collectAsState()
    val trackBackdrop = rememberTrackBackdrop(theme)
    val sprites = rememberWorldSpriteBundle(selectedBikeId = profile.selectedBikeId)
    val isLoadingSprites = sprites == null
    val timeAttackStore = remember(context) { TimeAttackRecordStore(context) }

    AutoPauseOnWindowLeave {
        if (!isFinished) {
            isMutedState = soundEngine.isMuted
            isPaused = true
        }
    }

    BackHandler {
        if (showControlEditor) {
            showControlEditor = false
        } else if (showControlTutorial) {
            dismissControlTutorial()
        } else if (isFinished) {
            onExitRace()
        } else if (isPaused) {
            isPaused = false
        } else {
            isMutedState = soundEngine.isMuted
            isPaused = true
        }
    }
    val frameTickState = remember(raceRunKey) { mutableFloatStateOf(0f) }
    val hudRefreshTickState = remember(raceRunKey) { mutableIntStateOf(0) }
    var resultsRecorded by remember(raceRunKey) { mutableStateOf(false) }
    var timeAttackBestSec by remember(raceRunKey) { mutableStateOf<Float?>(null) }
    var timeAttackIsNewBest by remember(raceRunKey) { mutableStateOf(false) }

    DisposableEffect(gameEngine) {
        gameEngine.resetAllInputs()
        onActiveRaceEngineChanged(gameEngine)
        soundEngine.isPaused = false
        soundEngine.startEngineSound()
        onDispose {
            gameEngine.resetAllInputs()
            gameEngine.dispose()
            soundEngine.isPaused = false
            onActiveRaceEngineChanged(null)
            soundEngine.stopEngineSound()
        }
    }

    DisposableEffect(theme) {
        soundEngine.startMusic(theme.music)
        onDispose { soundEngine.stopMusic() }
    }

    LaunchedEffect(gameEngine, isPaused, isFinished, showControlTutorial, isLoadingSprites) {
        soundEngine.isPaused = isPaused || isFinished || showControlTutorial || isLoadingSprites
    }

    // 60 FPS Game Loop (Canvas reads frameTickState in draw phase; text HUD updates at ~10 Hz + instant countdown steps)
    LaunchedEffect(gameEngine, isPaused, showControlTutorial, isLoadingSprites) {
        if (isPaused || showControlTutorial || isLoadingSprites) return@LaunchedEffect
        var lastTimeNano = 0L
        var smoothedDt = 1f / 60f
        var hudAccumulator = 0f
        var prevStage = gameEngine.countdownStage
        var prevStarted = gameEngine.raceStarted
        while (isActive) {
            withFrameNanos { now ->
                if (lastTimeNano == 0L) {
                    lastTimeNano = now
                    return@withFrameNanos
                }
                val rawDt = ((now - lastTimeNano) / 1_000_000_000f).coerceIn(0.004f, 0.040f)
                lastTimeNano = now
                smoothedDt += (rawDt - smoothedDt) * 0.45f
                val dt = smoothedDt.coerceIn(0.004f, 0.036f)

                gameEngine.update(dt)
                frameTickState.floatValue += dt
                hudAccumulator += dt
                val stageChanged = prevStage != gameEngine.countdownStage || prevStarted != gameEngine.raceStarted
                if (stageChanged || hudAccumulator >= 0.095f) {
                    prevStage = gameEngine.countdownStage
                    prevStarted = gameEngine.raceStarted
                    hudAccumulator = 0f
                    hudRefreshTickState.intValue++
                }
            }
        }
    }

    LaunchedEffect(gameEngine, isFinished) {
        if (isFinished && !resultsRecorded) {
            if (raceMode == RaceMode.TIME_ATTACK) {
                if (gameEngine.dnfReason == null) {
                    timeAttackIsNewBest =
                        timeAttackStore.record(theme, gameEngine.playerBiker.finishTimeSec)
                    timeAttackBestSec = timeAttackStore.load(theme)
                }
                resultsRecorded = true
                return@LaunchedEffect
            }
            val payout = gameEngine.calculatePayout()
            garageRepo.recordRaceResult(
                rank = gameEngine.playerBiker.rank,
                kos = gameEngine.playerBiker.totalKOs,
                cashDelta = payout.net,
                dnf = gameEngine.dnfReason != null,
                theme = theme
            )
            resultsRecorded = true
        }
    }

    val density = LocalDensity.current
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val view = LocalView.current
    DisposableEffect(view) {
        val previousKeepScreenOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previousKeepScreenOn }
    }

    CompositionLocalProvider(LocalTrackBackdrop provides trackBackdrop) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val isLandscape = maxWidth > maxHeight
        // Exact bottom dashboard reserve (compact console height + actual system navigation bar inset)
        val dashboardBottomPx = with(density) {
            raceDashboardContentHeightDp(isLandscape).dp.toPx()
        } + navBarBottomPx
        // Controls, tutorial and layout editor share the safe playfield above the dashboard
        val controlLayerModifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(bottom = with(density) { dashboardBottomPx.toDp() })
        val controlPositions = remember(isLandscape) {
            mutableStateMapOf<RaceControl, ControlPos>().apply {
                putAll(RaceControlLayoutStore.load(context, isLandscape))
            }
        }

        key(raceRunKey) {
            // Photorealistic 3D Highway World, Wet Puddles, Dense Pine Scenery & Foreground Player Superbike
            Retro3DCanvas(
                gameEngine = gameEngine,
                frameTickState = frameTickState,
                crtFilterEnabled = profile.crtFilterEnabled,
                dashboardBottomPx = dashboardBottomPx,
                isLandscape = isLandscape,
                sprites = sprites,
                modifier = Modifier.fillMaxSize()
            )

            // Classic Dashboard Console & top telemetry; translucent white controls sit above it
            GameHud(
                gameEngine = gameEngine,
                frameTickState = frameTickState,
                hudRefreshTickState = hudRefreshTickState,
                isLandscape = isLandscape,
                isPaused = isPaused,
                onPauseRace = {
                    if (!isFinished) {
                        isMutedState = soundEngine.isMuted
                        isPaused = true
                    }
                },
                sprites = sprites,
                modifier = Modifier.fillMaxSize()
            )

            if (!isLoadingSprites && !isPaused && !isFinished && !showControlTutorial && !showControlEditor) {
                RaceTouchControls(
                    gameEngine = gameEngine,
                    positions = controlPositions,
                    isLandscape = isLandscape,
                    modifier = controlLayerModifier
                )
            }
        }

        if (isLoadingSprites) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD080B10)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = DashLedGreen,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "LOADING ${theme.shortName.uppercase()}...",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        letterSpacing = 1.5.sp,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (showControlTutorial && !isLoadingSprites) {
            ControlTutorialOverlay(
                positions = controlPositions,
                isLandscape = isLandscape,
                buttonLabel = "MULAI BALAPAN",
                onDismiss = dismissControlTutorial,
                modifier = controlLayerModifier
            )
        }

        // Pause Menu Overlay (Resume, Sound, Restart, Exit Game)
        if (isPaused && !isFinished && !showControlEditor) {
            PauseMenuDialog(
                trackName = theme.shortName,
                isMuted = isMutedState,
                onResume = { isPaused = false },
                onToggleMute = { isMutedState = soundEngine.toggleMute() },
                onOpenControls = {
                    gameEngine.resetAllInputs()
                    showControlEditor = true
                },
                onRestart = {
                    soundEngine.isPaused = false
                    isPaused = false
                    resultsRecorded = false
                    raceRunKey++
                },
                onExitGame = {
                    soundEngine.isPaused = false
                    isPaused = false
                    onExitRace()
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }

        if (showControlEditor) {
            ControlLayoutEditor(
                positions = controlPositions,
                isLandscape = isLandscape,
                onPersist = { RaceControlLayoutStore.save(context, isLandscape, controlPositions) },
                onReset = {
                    RaceControlLayoutStore.resetToDefaults(controlPositions, isLandscape)
                    RaceControlLayoutStore.save(context, isLandscape, controlPositions)
                },
                onClose = { showControlEditor = false },
                modifier = controlLayerModifier
            )
        }

        // Race Finish Podium Dialog
        if (isFinished) {
            RaceResultsDialog(
                gameEngine = gameEngine,
                onRematch = {
                    soundEngine.isPaused = false
                    resultsRecorded = false
                    isPaused = false
                    raceRunKey++
                },
                onReturnMenu = onExitRace,
                timeAttackBestSec = if (gameEngine.dnfReason == null) timeAttackBestSec else null,
                timeAttackIsNewBest = timeAttackIsNewBest,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
    }
}
