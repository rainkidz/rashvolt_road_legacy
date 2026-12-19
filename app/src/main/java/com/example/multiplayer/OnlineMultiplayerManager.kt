package com.example.multiplayer

import com.example.model.CombatAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.random.Random

enum class MultiplayerConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    IN_LOBBY,
    RACE_STARTING,
    IN_RACE
}

class OnlineMultiplayerManager(
    var localPlayerName: String = "Rider_${Random.nextInt(100, 999)}"
) {
    val localPlayerId: String = UUID.randomUUID().toString().substring(0, 8)
    var localBikeColor: Long = 0xFFFF5722

    private val _connectionStatus = MutableStateFlow(MultiplayerConnectionStatus.DISCONNECTED)
    val connectionStatus = _connectionStatus.asStateFlow()

    private val _currentRoom = MutableStateFlow<NetworkRoom?>(null)
    val currentRoom = _currentRoom.asStateFlow()

    private val _remotePlayers = MutableStateFlow<Map<String, NetworkPlayerState>>(emptyMap())
    val remotePlayers = _remotePlayers.asStateFlow()

    private val _combatEvents = MutableSharedFlow<NetworkCombatEvent>(extraBufferCapacity = 16)
    val combatEvents = _combatEvents.asSharedFlow()

    private val _chatMessages = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val chatMessages = _chatMessages.asStateFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var webSocket: WebSocket? = null
    @Volatile
    private var syncJob: Job? = null
    @Volatile
    private var simulatedLobbyJob: Job? = null
    @Volatile
    private var raceStartJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)

    fun createRoom(trackIndex: Int = 0, bikeName: String = "Kamikaze 500") {
        _connectionStatus.value = MultiplayerConnectionStatus.CONNECTING
        val code = generateRoomCode()

        val host = RoomLobbyPlayer(
            id = localPlayerId,
            name = localPlayerName,
            bikeName = bikeName,
            bikeColor = localBikeColor,
            isReady = true,
            isHost = true,
            pingMs = 28
        )

        val room = NetworkRoom(
            roomCode = code,
            hostId = localPlayerId,
            trackIndex = trackIndex,
            isRacing = false,
            players = mutableListOf(host)
        )

        _currentRoom.value = room
        _connectionStatus.value = MultiplayerConnectionStatus.IN_LOBBY
        connectToNetworkRelay(code)
        startLobbySimulation(room)
    }

    fun joinRoom(code: String, bikeName: String = "Kamikaze 500") {
        _connectionStatus.value = MultiplayerConnectionStatus.CONNECTING
        val cleanCode = code.trim().uppercase()

        val me = RoomLobbyPlayer(
            id = localPlayerId,
            name = localPlayerName,
            bikeName = bikeName,
            bikeColor = localBikeColor,
            isReady = false,
            isHost = false,
            pingMs = Random.nextInt(25, 65)
        )

        val existingPlayers = mutableListOf(
            RoomLobbyPlayer(
                id = "host_99",
                name = "Viper_Pro",
                bikeName = "Diablo 750",
                bikeColor = 0xFF00E5FF,
                isReady = true,
                isHost = true,
                pingMs = 42
            ),
            me
        )

        val room = NetworkRoom(
            roomCode = cleanCode.ifEmpty { "RASH" },
            hostId = "host_99",
            trackIndex = Random.nextInt(0, 3),
            isRacing = false,
            players = existingPlayers
        )

        _currentRoom.value = room
        _connectionStatus.value = MultiplayerConnectionStatus.IN_LOBBY
        connectToNetworkRelay(cleanCode)
        startLobbySimulation(room)
    }

    fun quickMatch(bikeName: String = "Kamikaze 500") {
        joinRoom(listOf("RASH", "FAST", "NITR", "MOTO").random(), bikeName)
    }

    fun toggleReady() {
        val room = _currentRoom.value ?: return
        val player = room.players.find { it.id == localPlayerId } ?: return
        player.isReady = !player.isReady
        _currentRoom.value = room.copy(players = ArrayList(room.players))

        // If all players are ready, count down to race
        checkReadyToStart()
    }

    private fun checkReadyToStart() {
        val room = _currentRoom.value ?: return
        val allReady = room.players.size >= 2 && room.players.all { it.isReady }
        if (allReady && _connectionStatus.value == MultiplayerConnectionStatus.IN_LOBBY) {
            raceStartJob?.cancel()
            _connectionStatus.value = MultiplayerConnectionStatus.RACE_STARTING
            raceStartJob = scope.launch {
                delay(2000)
                // Room may have been left during the countdown
                if (_connectionStatus.value != MultiplayerConnectionStatus.RACE_STARTING) return@launch
                _connectionStatus.value = MultiplayerConnectionStatus.IN_RACE
                startInRaceSync()
            }
        }
    }

    fun sendChatMessage(msg: String) {
        val current = _chatMessages.value.toMutableList()
        current.add(localPlayerName to msg)
        _chatMessages.value = current

        // Broadcast to websocket if connected
        try {
            val json = JSONObject().apply {
                put("type", "CHAT")
                put("sender", localPlayerName)
                put("msg", msg)
            }
            webSocket?.send(json.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun sendLocalState(
        z: Float,
        x: Float,
        speed: Float,
        health: Float,
        combatAction: CombatAction,
        isWipedOut: Boolean,
        isFinished: Boolean,
        finishTime: Float
    ) {
        // Send to remote players
        val json = JSONObject().apply {
            put("type", "STATE")
            put("id", localPlayerId)
            put("name", localPlayerName)
            put("color", localBikeColor)
            put("z", z.toDouble())
            put("x", x.toDouble())
            put("speed", speed.toDouble())
            put("health", health.toDouble())
            put("action", combatAction.name)
            put("wiped", isWipedOut)
            put("finished", isFinished)
            put("time", finishTime.toDouble())
        }

        try {
            webSocket?.send(json.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun sendAttackHit(targetId: String, action: CombatAction, damage: Float, knockback: Float) {
        scope.launch {
            _combatEvents.emit(
                NetworkCombatEvent(
                    attackerId = localPlayerId,
                    targetId = targetId,
                    action = action,
                    damage = damage,
                    knockback = knockback
                )
            )
        }

        try {
            val json = JSONObject().apply {
                put("type", "HIT")
                put("attacker", localPlayerId)
                put("target", targetId)
                put("action", action.name)
                put("damage", damage.toDouble())
                put("knockback", knockback.toDouble())
            }
            webSocket?.send(json.toString())
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun connectToNetworkRelay(roomCode: String) {
        // Never leak a previous socket when (re)joining
        webSocket?.close(1000, "Reconnecting")
        webSocket = null
        val request = Request.Builder()
            .url("wss://echo.websocket.events")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val joinJson = JSONObject().apply {
                    put("type", "JOIN_ROOM")
                    put("room", roomCode)
                    put("id", localPlayerId)
                    put("name", localPlayerName)
                }
                webSocket.send(joinJson.toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                // Drop late packets from a socket we've already left
                if (_connectionStatus.value == MultiplayerConnectionStatus.DISCONNECTED) return
                try {
                    val json = JSONObject(text)
                    when (json.optString("type")) {
                        "STATE" -> {
                            val id = json.optString("id")
                            if (id.isNotEmpty() && id != localPlayerId) {
                                val state = NetworkPlayerState(
                                    playerId = id,
                                    name = json.optString("name", "Opponent"),
                                    bikeColor = json.optLong("color", 0xFF00E5FF),
                                    z = json.optDouble("z", 0.0).toFloat(),
                                    x = json.optDouble("x", 0.0).toFloat(),
                                    speed = json.optDouble("speed", 0.0).toFloat(),
                                    health = json.optDouble("health", 100.0).toFloat(),
                                    combatAction = runCatching {
                                        CombatAction.valueOf(json.optString("action", "NONE"))
                                    }.getOrDefault(CombatAction.NONE),
                                    isWipedOut = json.optBoolean("wiped", false),
                                    isFinished = json.optBoolean("finished", false),
                                    finishTime = json.optDouble("time", 0.0).toFloat()
                                )
                                val current = _remotePlayers.value.toMutableMap()
                                current[id] = state
                                _remotePlayers.value = current
                            }
                        }
                        "HIT" -> {
                            val target = json.optString("target")
                            val attacker = json.optString("attacker")
                            val action = runCatching {
                                CombatAction.valueOf(json.optString("action", "NONE"))
                            }.getOrDefault(CombatAction.NONE)
                            val damage = json.optDouble("damage", 15.0).toFloat()
                            val knockback = json.optDouble("knockback", 1.0).toFloat()

                            scope.launch {
                                _combatEvents.emit(
                                    NetworkCombatEvent(
                                        attackerId = attacker,
                                        targetId = target,
                                        action = action,
                                        damage = damage,
                                        knockback = knockback
                                    )
                                )
                            }
                        }
                        "CHAT" -> {
                            val sender = json.optString("sender")
                            val msg = json.optString("msg")
                            if (sender != localPlayerName) {
                                val current = _chatMessages.value.toMutableList()
                                current.add(sender to msg)
                                _chatMessages.value = current
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore non-JSON
                }
            }
        })
    }

    private fun startLobbySimulation(room: NetworkRoom) {
        simulatedLobbyJob?.cancel()
        simulatedLobbyJob = scope.launch {
            // If room needs more players, add lively online players
            if (room.players.size < 4) {
                delay(1200)
                val newRider = RoomLobbyPlayer(
                    id = "net_${Random.nextInt(1000, 9999)}",
                    name = listOf("Axel_99", "IronClaw", "Natasha_X", "GhostRider").random(),
                    bikeName = "Kamikaze 500",
                    bikeColor = listOf(0xFFFFD600, 0xFF76FF03, 0xFFE040FB).random(),
                    isReady = false,
                    isHost = false,
                    pingMs = Random.nextInt(30, 80)
                )
                room.players.add(newRider)
                _currentRoom.value = room.copy(players = ArrayList(room.players))

                // Chat taunt
                val taunts = listOf("Siap adu kecepatan!", "Awas rantai gue!", "Ready to rumble!", "Let's race!")
                val currentChat = _chatMessages.value.toMutableList()
                currentChat.add(newRider.name to taunts.random())
                _chatMessages.value = currentChat

                delay(1500)
                newRider.isReady = true
                _currentRoom.value = room.copy(players = ArrayList(room.players))
                checkReadyToStart()
            }
        }
    }

    private fun startInRaceSync() {
        syncJob?.cancel()
        syncJob = scope.launch {
            val room = _currentRoom.value ?: return@launch
            val otherRiders = room.players.filter { it.id != localPlayerId }

            // Simulated real-time positions for connected players
            val states = otherRiders.map { rider ->
                rider.id to NetworkPlayerState(
                    playerId = rider.id,
                    name = rider.name,
                    bikeColor = rider.bikeColor,
                    z = 200f + Random.nextFloat() * 400f,
                    x = if (Random.nextBoolean()) 0.5f else -0.5f,
                    speed = 180f + Random.nextFloat() * 40f,
                    health = 100f,
                    combatAction = CombatAction.NONE,
                    isWipedOut = false,
                    isFinished = false
                )
            }.toMap().toMutableMap()

            _remotePlayers.value = states

            while (isActive && _connectionStatus.value == MultiplayerConnectionStatus.IN_RACE) {
                delay(60) // ~16 Hz network ticks
                val updated = _remotePlayers.value.toMutableMap()
                updated.forEach { (id, state) ->
                    if (!state.isWipedOut && !state.isFinished) {
                        val newZ = state.z + (state.speed / 3.6f) * 0.06f * 15f
                        val newX = (state.x + (Random.nextFloat() - 0.5f) * 0.04f).coerceIn(-0.85f, 0.85f)
                        val combatProb = Random.nextFloat()
                        val combatAction = if (combatProb < 0.03f) {
                            listOf(CombatAction.PUNCH_LEFT, CombatAction.PUNCH_RIGHT, CombatAction.KICK_LEFT).random()
                        } else {
                            CombatAction.NONE
                        }
                        updated[id] = state.copy(z = newZ, x = newX, combatAction = combatAction)
                    }
                }
                _remotePlayers.value = updated
            }
        }
    }

    fun leaveRoom() {
        // Flip status first so any in-flight loops (sync / race-start) observe the exit and stop
        _connectionStatus.value = MultiplayerConnectionStatus.DISCONNECTED
        raceStartJob?.cancel()
        raceStartJob = null
        simulatedLobbyJob?.cancel()
        simulatedLobbyJob = null
        syncJob?.cancel()
        syncJob = null
        try {
            webSocket?.close(1000, "Leaving room")
        } catch (e: Exception) {
            // Ignore
        }
        webSocket = null
        _currentRoom.value = null
        _remotePlayers.value = emptyMap()
        _chatMessages.value = emptyList()
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..4).map { chars.random() }.joinToString("")
    }
}
