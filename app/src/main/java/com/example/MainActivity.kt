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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.data.GarageRepository
import com.example.engine.RetroSoundEngine
import com.example.game.RoadRashGameEngine
import com.example.model.CombatAction
import com.example.model.TrackTheme
import com.example.multiplayer.OnlineMultiplayerManager
import com.example.ui.ActiveRaceScreen
import com.example.ui.GarageScreen
import com.example.ui.MainMenuScreen
import com.example.ui.MultiplayerLobbyScreen
import com.example.ui.theme.DarkAsphalt
import com.example.ui.theme.RoadRashTheme

enum class ScreenState {
    MAIN_MENU,
    GARAGE,
    MULTIPLAYER_LOBBY,
    RACING
}

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: RetroSoundEngine
    private lateinit var garageRepo: GarageRepository
    private lateinit var multiplayerManager: OnlineMultiplayerManager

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
        multiplayerManager = OnlineMultiplayerManager(
            localPlayerName = garageRepo.profile.value.playerName
        )

        setContent {
            RoadRashTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DarkAsphalt
                ) {
                    RoadRashApp(
                        garageRepo = garageRepo,
                        soundEngine = soundEngine,
                        multiplayerManager = multiplayerManager,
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
        if (::multiplayerManager.isInitialized) {
            multiplayerManager.leaveRoom()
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
        activeRaceEngine?.apply {
            keySteerInput = 0f
            keyThrottleInput = false
            keyBrakeInput = false
            keyNitroInput = false
        }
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
                            engine.triggerSmartAttack(isKick = false)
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
    multiplayerManager: OnlineMultiplayerManager,
    onActiveRaceEngineChanged: (RoadRashGameEngine?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentScreen by remember { mutableStateOf(ScreenState.MAIN_MENU) }
    var selectedTrack by remember { mutableStateOf(TrackTheme.ALPINE_VALLEY) }
    var isMultiplayerRace by remember { mutableStateOf(false) }

    val profile by garageRepo.profile.collectAsState()
    val isSoundMuted by soundEngine.isMutedFlow.collectAsState()
    androidx.compose.runtime.LaunchedEffect(profile.playerName) {
        multiplayerManager.localPlayerName = profile.playerName
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "ScreenTransition",
        modifier = modifier
    ) { screen ->
        when (screen) {
            ScreenState.MAIN_MENU -> {
                MainMenuScreen(
                    garageRepo = garageRepo,
                    onStartSinglePlayer = { track ->
                        selectedTrack = track
                        isMultiplayerRace = false
                        currentScreen = ScreenState.RACING
                    },
                    onOpenMultiplayer = {
                        currentScreen = ScreenState.MULTIPLAYER_LOBBY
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

            ScreenState.MULTIPLAYER_LOBBY -> {
                MultiplayerLobbyScreen(
                    multiplayerManager = multiplayerManager,
                    garageRepo = garageRepo,
                    onStartOnlineRace = { track ->
                        selectedTrack = track
                        isMultiplayerRace = true
                        currentScreen = ScreenState.RACING
                    },
                    onBackToMenu = { currentScreen = ScreenState.MAIN_MENU }
                )
            }

            ScreenState.RACING -> {
                ActiveRaceScreen(
                    theme = selectedTrack,
                    garageRepo = garageRepo,
                    soundEngine = soundEngine,
                    multiplayerManager = if (isMultiplayerRace) multiplayerManager else null,
                    onActiveRaceEngineChanged = onActiveRaceEngineChanged,
                    onExitRace = {
                        if (isMultiplayerRace) {
                            // Reset status out of IN_RACE and stop sync jobs / websocket
                            multiplayerManager.leaveRoom()
                        }
                        currentScreen = ScreenState.MAIN_MENU
                    }
                )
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

