package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GarageRepository
import com.example.engine.RetroSoundEngine
import com.example.game.RoadRashGameEngine
import com.example.model.CombatAction
import com.example.model.RaceMode
import com.example.model.TrackTheme
import com.example.ui.ActiveRaceScreen
import com.example.ui.GarageScreen
import com.example.ui.MainMenuScreen
import com.example.ui.theme.DarkAsphalt
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.RoadRashTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect

enum class ScreenState {
    MAIN_MENU,
    GARAGE,
    RACING
}

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: RetroSoundEngine
    private lateinit var garageRepo: GarageRepository

    private var activeRaceEngine: RoadRashGameEngine? = null
    private var keyLeftAHeld = false
    private var keyLeftDpadHeld = false
    private var keyRightDHeld = false
    private var keyRightDpadHeld = false
    private var keyUpWHeld = false
    private var keyUpDpadHeld = false
    private var keyDownSHeld = false
    private var keyDownDpadHeld = false
    private var keyShiftLeftHeld = false
    private var keyShiftRightHeld = false
    private var keyNitroNHeld = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        soundEngine = RetroSoundEngine(applicationContext)
        garageRepo = GarageRepository(applicationContext)

        setContent {
            RoadRashTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkAsphalt
                ) {
                    RoadRashApp(
                        garageRepo = garageRepo,
                        soundEngine = soundEngine,
                        onActiveRaceEngineChanged = { engine ->
                            clearHeldRaceKeys()
                            activeRaceEngine = engine
                        }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        clearHeldRaceKeys()
        if (::soundEngine.isInitialized) {
            soundEngine.stopEngineSound()
        }
    }

    override fun onResume() {
        super.onResume()
        // onPause() releases the AudioTrack; bring the engine loop back if we return to a live race.
        // The loop itself stays silent (and idles cheaply) while the race is paused or sound is muted,
        // so un-pausing / un-muting later resumes audio without needing another restart.
        val engine = activeRaceEngine
        if (::soundEngine.isInitialized && engine != null && !engine.raceFinished.value) {
            soundEngine.startEngineSound()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        clearHeldRaceKeys()
        if (::soundEngine.isInitialized) {
            soundEngine.release()
        }
    }

    private fun clearHeldRaceKeys() {
        keyLeftAHeld = false
        keyLeftDpadHeld = false
        keyRightDHeld = false
        keyRightDpadHeld = false
        keyUpWHeld = false
        keyUpDpadHeld = false
        keyDownSHeld = false
        keyDownDpadHeld = false
        keyShiftLeftHeld = false
        keyShiftRightHeld = false
        keyNitroNHeld = false
        activeRaceEngine?.resetAllInputs()
    }

    private fun syncHeldKeysToEngine(engine: RoadRashGameEngine) {
        val left = keyLeftAHeld || keyLeftDpadHeld
        val right = keyRightDHeld || keyRightDpadHeld
        engine.keySteerInput = (if (right) 1f else 0f) + (if (left) -1f else 0f)
        engine.keyThrottleInput = keyUpWHeld || keyUpDpadHeld
        engine.keyBrakeInput = keyDownSHeld || keyDownDpadHeld
        engine.keyNitroInput = keyShiftLeftHeld || keyShiftRightHeld || keyNitroNHeld
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val engine = activeRaceEngine
        if (engine != null && !engine.raceFinished.value) {
            val action = event.action
            if (action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP) {
                val isDown = action == KeyEvent.ACTION_DOWN
                val handled = when (event.keyCode) {
                    KeyEvent.KEYCODE_A -> {
                        keyLeftAHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        keyLeftDpadHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_D -> {
                        keyRightDHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        keyRightDpadHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_W -> {
                        keyUpWHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        keyUpDpadHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_S -> {
                        keyDownSHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        keyDownDpadHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_SHIFT_LEFT -> {
                        keyShiftLeftHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                        keyShiftRightHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_N -> {
                        keyNitroNHeld = isDown
                        syncHeldKeysToEngine(engine)
                        true
                    }
                    KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_J, KeyEvent.KEYCODE_Z -> {
                        if (isDown && event.repeatCount == 0) {
                            engine.triggerPunch()
                        }
                        true
                    }
                    KeyEvent.KEYCODE_K, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_ENTER -> {
                        if (isDown && event.repeatCount == 0) {
                            engine.triggerSmartAttack(isKick = true)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_L, KeyEvent.KEYCODE_C -> {
                        if (isDown && event.repeatCount == 0) {
                            engine.triggerPlayerAttack(CombatAction.WEAPON_ATTACK)
                        }
                        true
                    }
                    else -> false
                }
                if (handled) return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
fun RoadRashApp(
    garageRepo: GarageRepository,
    soundEngine: RetroSoundEngine,
    onActiveRaceEngineChanged: (RoadRashGameEngine?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentScreen by rememberSaveable { mutableStateOf(ScreenState.MAIN_MENU) }
    var selectedTrack by rememberSaveable { mutableStateOf(TrackTheme.ALPINE_VALLEY) }
    var selectedMode by rememberSaveable { mutableStateOf(RaceMode.CAREER) }
    val isSoundMuted by soundEngine.isMutedFlow.collectAsState()
    var saveError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(garageRepo) {
        garageRepo.saveErrors.collect { saveError = it }
    }
    LaunchedEffect(saveError) {
        val message = saveError ?: return@LaunchedEffect
        delay(6_000)
        if (saveError == message) saveError = null
    }

    Box(modifier = modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "ScreenTransition",
        modifier = Modifier.fillMaxSize()
    ) { screen ->
        when (screen) {
            ScreenState.MAIN_MENU -> {
                MainMenuScreen(
                    garageRepo = garageRepo,
                    onStartSinglePlayer = { track ->
                        selectedTrack = track
                        selectedMode = RaceMode.CAREER
                        currentScreen = ScreenState.RACING
                    },
                    onStartTimeAttack = { track ->
                        selectedTrack = track
                        selectedMode = RaceMode.TIME_ATTACK
                        currentScreen = ScreenState.RACING
                    },
                    onOpenGarage = {
                        currentScreen = ScreenState.GARAGE
                    },
                    onToggleMute = { soundEngine.toggleMute() },
                    isMuted = isSoundMuted
                )
            }

            ScreenState.GARAGE -> {
                GarageScreen(
                    garageRepo = garageRepo,
                    onBackToMenu = { currentScreen = ScreenState.MAIN_MENU }
                )
            }

            ScreenState.RACING -> {
                ActiveRaceScreen(
                    theme = selectedTrack,
                    raceMode = selectedMode,
                    garageRepo = garageRepo,
                    soundEngine = soundEngine,
                    onActiveRaceEngineChanged = onActiveRaceEngineChanged,
                    onExitRace = {
                        currentScreen = ScreenState.MAIN_MENU
                    }
                )
            }
        }
    }

    saveError?.let { message ->
        SaveErrorBanner(
            message = message,
            onDismiss = { saveError = null },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
    }
}

@Composable
private fun SaveErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
            .widthIn(max = 480.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xF01A1114))
            .border(1.5.dp, NeonOrange, RoundedCornerShape(10.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .testTag("save_error_banner")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            TextButton(onClick = onDismiss) {
                Text("TUTUP", color = NeonOrange, fontWeight = FontWeight.Black, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Road Rash 3D Combat: $name", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    RoadRashTheme { Greeting("Retro Racer") }
}

