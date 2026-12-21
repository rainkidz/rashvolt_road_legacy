package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.data.GarageRepository
import com.example.engine.RetroSoundEngine
import com.example.engine.music
import com.example.game.RoadRashGameEngine
import com.example.model.RaceMode
import com.example.model.TrackTheme
import kotlinx.coroutines.isActive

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

    val profile by garageRepo.profile.collectAsState()
    var raceRunKey by remember { mutableIntStateOf(0) }
    var isMutedState by remember { mutableStateOf(soundEngine.isMuted) }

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

    BackHandler {
        if (isFinished) {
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

    LaunchedEffect(gameEngine, isPaused, isFinished) {
        soundEngine.isPaused = isPaused || isFinished
    }

    // 60 FPS Game Loop (Canvas reads frameTickState in draw phase; text HUD updates at ~10 Hz + instant countdown steps)
    LaunchedEffect(gameEngine, isPaused) {
        if (isPaused) return@LaunchedEffect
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

    CompositionLocalProvider(LocalTrackBackdrop provides trackBackdrop) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val isLandscape = maxWidth > maxHeight
        // Exact bottom dashboard reserve (console height + actual system navigation bar inset)
        val dashboardBottomPx = with(density) {
            (if (isLandscape) 146.dp else 130.dp).toPx()
        } + navBarBottomPx

        key(raceRunKey) {
            // Photorealistic 3D Highway World, Wet Puddles, Dense Pine Scenery & Foreground Player Superbike
            Retro3DCanvas(
                gameEngine = gameEngine,
                frameTickState = frameTickState,
                crtFilterEnabled = profile.crtFilterEnabled,
                dashboardBottomPx = dashboardBottomPx,
                isLandscape = isLandscape,
                modifier = Modifier.fillMaxSize()
            )

            // Symmetrical Classic Dashboard Console, Twin Live Mirrors & Translucent Floating Edge Controls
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
                modifier = Modifier.fillMaxSize()
            )
        }

        // Pause Menu Overlay (Resume, Sound, Restart, Exit Game)
        if (isPaused && !isFinished) {
            PauseMenuDialog(
                trackName = theme.shortName,
                isMuted = isMutedState,
                onResume = { isPaused = false },
                onToggleMute = { isMutedState = soundEngine.toggleMute() },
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
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
    }
}
