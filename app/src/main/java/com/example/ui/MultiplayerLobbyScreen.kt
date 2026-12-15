package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GarageRepository
import com.example.model.TrackTheme
import com.example.multiplayer.MultiplayerConnectionStatus
import com.example.multiplayer.OnlineMultiplayerManager
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkAsphalt
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.HealthRed
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.RetroPanel
import com.example.ui.theme.RetroYellow

@Composable
fun MultiplayerLobbyScreen(
    multiplayerManager: OnlineMultiplayerManager,
    garageRepo: GarageRepository,
    onStartOnlineRace: (TrackTheme) -> Unit,
    onBackToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connectionStatus by multiplayerManager.connectionStatus.collectAsState()
    val room by multiplayerManager.currentRoom.collectAsState()
    val chatMessages by multiplayerManager.chatMessages.collectAsState()
    val profile by garageRepo.profile.collectAsState()

    var inputRoomCode by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var selectedTrackIndex by remember { mutableIntStateOf(0) }
    val tracks = listOf(
        TrackTheme.ALPINE_VALLEY,
        TrackTheme.PACIFIC_COAST,
        TrackTheme.DESERT_CANYON,
        TrackTheme.NEON_TOKYO
    )

    val currentOnStart by rememberUpdatedState(onStartOnlineRace)
    LaunchedEffect(connectionStatus) {
        if (connectionStatus == MultiplayerConnectionStatus.IN_RACE) {
            currentOnStart(tracks[selectedTrackIndex])
        }
    }
    if (connectionStatus == MultiplayerConnectionStatus.IN_RACE) {
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkAsphalt)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        multiplayerManager.leaveRoom()
                        onBackToMenu()
                    },
                    modifier = Modifier.testTag("lobby_back_button")
                ) {
                    Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "ONLINE MULTIPLAYER",
                            color = NeonOrange,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(imageVector = Icons.Default.Public, contentDescription = "Online", tint = CyberCyan, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "Adu balap & baku hantam motor real-time",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "PREVIEW • lawan disimulasikan (bot), bukan pemain sungguhan",
                        color = NeonAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x33FFB300))
                            .border(1.dp, NeonAmber, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("lobby_preview_badge")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Content: either Room Connect UI or Active Room Lobby
            if (room == null || connectionStatus == MultiplayerConnectionStatus.DISCONNECTED) {
                // Not in room: Quick match or enter code
                JoinOrCreateRoomSection(
                    inputRoomCode = inputRoomCode,
                    onCodeChange = { inputRoomCode = it },
                    onQuickMatch = {
                        val bike = garageRepo.bikeRoster.find { it.id == profile.selectedBikeId }
                        multiplayerManager.quickMatch(bike?.name ?: "Kamikaze 500")
                    },
                    onCreateRoom = {
                        val bike = garageRepo.bikeRoster.find { it.id == profile.selectedBikeId }
                        multiplayerManager.createRoom(selectedTrackIndex, bike?.name ?: "Kamikaze 500")
                    },
                    onJoinCode = {
                        val bike = garageRepo.bikeRoster.find { it.id == profile.selectedBikeId }
                        multiplayerManager.joinRoom(inputRoomCode, bike?.name ?: "Kamikaze 500")
                    }
                )
            } else {
                // Active Room Lobby
                ActiveRoomLobbySection(
                    room = room!!,
                    localPlayerId = multiplayerManager.localPlayerId,
                    connectionStatus = connectionStatus,
                    tracks = tracks,
                    selectedTrackIndex = selectedTrackIndex,
                    onSelectTrack = { selectedTrackIndex = it },
                    chatMessages = chatMessages,
                    chatInput = chatInput,
                    onChatInputChange = { chatInput = it },
                    onSendChat = {
                        if (chatInput.isNotBlank()) {
                            multiplayerManager.sendChatMessage(chatInput.trim())
                            chatInput = ""
                        }
                    },
                    onToggleReady = { multiplayerManager.toggleReady() }
                )
            }
        }
    }
}

@Composable
private fun JoinOrCreateRoomSection(
    inputRoomCode: String,
    onCodeChange: (String) -> Unit,
    onQuickMatch: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinCode: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RetroPanel)
            .border(2.dp, NeonOrange, RoundedCornerShape(16.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.TwoWheeler,
            contentDescription = "Multiplayer",
            tint = NeonAmber,
            modifier = Modifier.size(54.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "LOBBY MULTIPLAYER",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Black
        )

        Text(
            text = "Balapan dan bertarung melawan biker online di sirkuit jalanan retro!",
            color = Color.Gray,
            fontSize = 13.sp,
            modifier = Modifier.padding(vertical = 6.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Match
        Button(
            onClick = onQuickMatch,
            colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("quick_match_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(imageVector = Icons.Default.Wifi, contentDescription = "Quick Match", tint = Color.Black)
            Spacer(modifier = Modifier.width(8.dp))
            Text("QUICK MATCH (Cari Lawan Cepat)", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Create Room
        Button(
            onClick = onCreateRoom,
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_room_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("BUAT ROOM BARU", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f).height(1.dp).background(Color.DarkGray))
            Text(text = " ATAU GABUNG KODE ", color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(modifier = Modifier.weight(1f).height(1.dp).background(Color.DarkGray))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Room code input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputRoomCode,
                onValueChange = { if (it.length <= 6) onCodeChange(it.uppercase()) },
                placeholder = { Text("KODE ROOM (e.g. RASH)") },
                modifier = Modifier.weight(1f).testTag("room_code_input"),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonAmber,
                    unfocusedBorderColor = Color.DarkGray
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.width(10.dp))

            Button(
                onClick = onJoinCode,
                enabled = inputRoomCode.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RetroYellow),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(54.dp).testTag("join_room_button")
            ) {
                Text("GABUNG", color = Color.Black, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ActiveRoomLobbySection(
    room: com.example.multiplayer.NetworkRoom,
    localPlayerId: String,
    connectionStatus: MultiplayerConnectionStatus,
    tracks: List<TrackTheme>,
    selectedTrackIndex: Int,
    onSelectTrack: (Int) -> Unit,
    chatMessages: List<Pair<String, String>>,
    chatInput: String,
    onChatInputChange: (String) -> Unit,
    onSendChat: () -> Unit,
    onToggleReady: () -> Unit
) {
    val myPlayer = room.players.find { it.id == localPlayerId }
    val isReady = myPlayer?.isReady == true

    Column(modifier = Modifier.fillMaxSize()) {
        // Room Code Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E1B2E))
                .border(1.5.dp, NeonOrange, RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "ROOM CODE", color = NeonAmber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = room.roomCode,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (connectionStatus == MultiplayerConnectionStatus.RACE_STARTING) HealthGreen else CyberCyan)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (connectionStatus == MultiplayerConnectionStatus.RACE_STARTING) "STARTING RACE..." else "CONNECTED (OK)",
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Track Selection Row
        Text(text = "PILIH SIRKUIT BALAP:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tracks.forEachIndexed { idx, track ->
                val isSelected = selectedTrackIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) NeonOrange else RetroPanel)
                        .border(1.5.dp, if (isSelected) Color.White else Color.DarkGray, RoundedCornerShape(8.dp))
                        .clickable { onSelectTrack(idx) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = track.title.split(" ").first(),
                        color = if (isSelected) Color.Black else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Players in Room List
        Text(text = "PEMBALAP TERHUBUNG (${room.players.size}/4):", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(room.players) { p ->
                PlayerLobbyCard(player = p, isSelf = p.id == localPlayerId)
            }

            // Quick Chat Ticker
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "LIVE CHAT & TAUNTS:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            items(chatMessages.takeLast(4)) { (sender, msg) ->
                Text(
                    text = "$sender: $msg",
                    color = if (sender == myPlayer?.name) RetroYellow else CyberCyan,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        // Quick Taunt Chips Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Gaspol!", "Siap kalah?", "Awas rantai!").forEach { taunt ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF26223B))
                        .clickable { onChatInputChange(taunt) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(text = taunt, color = Color.White, fontSize = 11.sp)
                }
            }
        }

        // Chat Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatInput,
                onValueChange = onChatInputChange,
                placeholder = { Text("Ketik pesan / ejekan...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonAmber,
                    unfocusedBorderColor = Color.DarkGray
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onSendChat,
                modifier = Modifier.size(46.dp).clip(CircleShape).background(NeonOrange)
            ) {
                Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.Black)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Ready Button
        Button(
            onClick = onToggleReady,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isReady) HealthGreen else NeonOrange
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("lobby_ready_button"),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = if (isReady) Icons.Default.Check else Icons.Default.HourglassEmpty,
                contentDescription = "Ready",
                tint = Color.Black
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isReady) "SUDAH SIAP! (MENUNGGU LAWAN)" else "KLIK UNTUK SIAP (READY)",
                color = Color.Black,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun PlayerLobbyCard(player: com.example.multiplayer.RoomLobbyPlayer, isSelf: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = RetroPanel),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelf) NeonAmber else Color.DarkGray
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Bike Color Dot
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(player.bikeColor))
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name + if (isSelf) " (YOU)" else "",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (player.isHost) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Default.Star, contentDescription = "Host", tint = RetroYellow, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = "${player.bikeName} • ${player.pingMs}ms",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }

            // Ready Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (player.isReady) HealthGreen else Color(0x66FF1744))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (player.isReady) "READY" else "WAITING",
                    color = if (player.isReady) Color.Black else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
