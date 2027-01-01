package com.example.ui

import com.example.engine.TrackGenerator
import com.example.game.RoadRashGameEngine

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GarageRepository
import com.example.data.TimeAttackRecordStore
import com.example.model.TrackTheme
import com.example.ui.controls.ControlLayoutEditor
import com.example.ui.controls.ControlPos
import com.example.ui.controls.ControlTutorialOverlay
import com.example.ui.controls.RaceControl
import com.example.ui.controls.RaceControlLayoutStore
import com.example.ui.hud.raceDashboardContentHeightDp
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DarkAsphalt
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.PressStart2PFontFamily
import com.example.ui.theme.RetroPanel
import com.example.ui.theme.RetroYellow

@Composable
fun MainMenuScreen(
    garageRepo: GarageRepository,
    onStartSinglePlayer: (TrackTheme) -> Unit,
    onStartTimeAttack: (TrackTheme) -> Unit,
    onOpenGarage: () -> Unit,
    onToggleMute: () -> Unit,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    val profile by garageRepo.profile.collectAsState()
    var showHelpDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showControlEditor by remember { mutableStateOf(false) }
    var showControlTutorial by remember { mutableStateOf(false) }
    BackHandler(enabled = showControlEditor || showControlTutorial || showSettingsDialog || showHelpDialog) {
        when {
            showControlEditor -> showControlEditor = false
            showControlTutorial -> showControlTutorial = false
            showSettingsDialog -> showSettingsDialog = false
            else -> showHelpDialog = false
        }
    }
    var selectedTrack by rememberSaveable { mutableStateOf(TrackTheme.ALPINE_VALLEY) }
    val timeAttackStore = remember(context) { TimeAttackRecordStore(context) }
    LaunchedEffect(timeAttackStore) { timeAttackStore.migrateLegacy() }
    val timeAttackBest by timeAttackStore.bestFlow(selectedTrack).collectAsState(initial = null)
    val timeAttackTop by timeAttackStore.topTimes(selectedTrack).collectAsState(initial = emptyList())
    val tracks = listOf(
        TrackTheme.ALPINE_VALLEY,
        TrackTheme.PACIFIC_COAST,
        TrackTheme.DESERT_CANYON,
        TrackTheme.NEON_TOKYO
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkAsphalt)
    ) {
        // Full-bleed atmospheric Alpine hero background with moody bottom vignette
        Image(
            painter = painterResource(id = R.drawable.img_menu_hero_alpine),
            contentDescription = "Road Rash Alpine Highway Hero Artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x880B0D14),
                            0.28f to Color(0x440B0D14),
                            0.46f to Color(0xEA12111A),
                            1.0f to DarkAsphalt
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Bar: Rider, Cash & Audio/Help
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC141720))
                            .border(1.dp, NeonOrange, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = profile.playerName.uppercase(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = PressStart2PFontFamily
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xCC141720))
                            .border(1.dp, RetroYellow, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$${profile.cash}",
                            color = RetroYellow,
                            fontSize = 12.sp,
                            fontFamily = PressStart2PFontFamily
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB141720))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                            contentDescription = "Mute",
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB141720))
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = { showHelpDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xBB141720))
                            .testTag("help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "Help",
                            tint = CyberCyan
                        )
                    }
                }
            }

            // Hero Title floating cleanly over the Alpine superbike artwork
            Spacer(modifier = Modifier.height(68.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "RASHVOLT",
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = ChakraPetchFontFamily,
                    letterSpacing = 4.sp,
                    color = Color.White
                )
                Text(
                    text = "ROAD LEGACY • HD COMBAT RACER",
                    fontSize = 10.sp,
                    fontFamily = PressStart2PFontFamily,
                    color = RetroYellow,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Gaspol, baku hantam di jalan, dan libas polisi!",
                    fontSize = 13.sp,
                    fontFamily = ChakraPetchFontFamily,
                    color = Color(0xFFD5DCE4)
                )
            }

            // TRACK SELECTION CARDS WITH SCENIC PHOTOREALISTIC THUMBNAILS
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "PILIH SIRKUIT BALAP:",
                    color = Color(0xFFA0A7B4),
                    fontSize = 12.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tracks.forEach { track ->
                        TrackSelectCard(
                            track = track,
                            isSelected = selectedTrack == track,
                            locked = track.ordinal > profile.unlockedThemeOrdinal,
                            onSelect = { selectedTrack = track },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "${selectedTrack.title} â€” ${selectedTrack.subtitle}",
                    color = RetroYellow,
                    fontSize = 12.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // MAIN ACTION BUTTONS
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuBigButton(
                    title = "MULAI BALAPAN (KARIER)",
                    sub = "${selectedTrack.title} - ${RoadRashGameEngine.TOTAL_RIDERS} Pembalap + Polisi",
                    icon = Icons.Default.PlayArrow,
                    bgColor = NeonOrange,
                    textColor = Color.Black,
                    onClick = { onStartSinglePlayer(selectedTrack) },
                    testTag = "start_single_player_button"
                )

                MenuBigButton(
                    title = "TIME ATTACK",
                    sub = buildString {
                        append("${selectedTrack.title} - Kejar waktu, checkpoint +35 dtk")
                        timeAttackBest?.let {
                            append(" - BEST ${TimeAttackRecordStore.formatTime(it)}")
                        }
                    },
                    icon = Icons.Default.Timer,
                    bgColor = CyberCyan,
                    textColor = Color.Black,
                    onClick = { onStartTimeAttack(selectedTrack) },
                    testTag = "start_time_attack_button"
                )

                if (timeAttackTop.size > 1) {
                    Text(
                        text = "TOP 3: " + timeAttackTop.joinToString("  ") {
                            TimeAttackRecordStore.formatTime(it)
                        },
                        color = Color(0xFFA0A7B4),
                        fontSize = 10.sp,
                        fontFamily = ChakraPetchFontFamily,
                        modifier = Modifier.padding(start = 6.dp).testTag("time_attack_leaderboard")
                    )
                }

                MenuBigButton(
                    title = "GARASI, SENJATA & UPGRADE",
                    sub = "Beli Motor Baru, Rantai Besi & Tuning",
                    icon = Icons.Default.Build,
                    bgColor = RetroPanel,
                    textColor = Color.White,
                    borderColor = NeonAmber,
                    onClick = onOpenGarage,
                    testTag = "open_garage_button"
                )
            }

            Text(
                text = "HD Arcade Combat Engine â€¢ Portrait & Landscape Ready",
                color = Color(0xFF6B7280),
                fontSize = 11.sp,
                fontFamily = ChakraPetchFontFamily,
                textAlign = TextAlign.Center
            )
        }

        if (showHelpDialog) {
            HelpModal(onDismiss = { showHelpDialog = false })
        }

        if (showSettingsDialog) {
            SettingsModal(
                onDismiss = { showSettingsDialog = false },
                onOpenControls = {
                    showSettingsDialog = false
                    showControlEditor = true
                },
                onShowTutorial = {
                    showSettingsDialog = false
                    showControlTutorial = true
                }
            )
        }

        if (showControlEditor) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isLandscape = maxWidth > maxHeight
                val dashboardReserve = raceDashboardContentHeightDp(isLandscape).dp
                val positions = remember(isLandscape) {
                    mutableStateMapOf<RaceControl, ControlPos>().apply {
                        putAll(RaceControlLayoutStore.load(context, isLandscape))
                    }
                }
                ControlLayoutEditor(
                    positions = positions,
                    isLandscape = isLandscape,
                    onPersist = { RaceControlLayoutStore.save(context, isLandscape, positions) },
                    onReset = {
                        RaceControlLayoutStore.resetToDefaults(positions, isLandscape)
                        RaceControlLayoutStore.save(context, isLandscape, positions)
                    },
                    onClose = { showControlEditor = false },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = dashboardReserve)
                )
            }
        }

        if (showControlTutorial) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isLandscape = maxWidth > maxHeight
                val dashboardReserve = raceDashboardContentHeightDp(isLandscape).dp
                val positions = remember(isLandscape) {
                    RaceControlLayoutStore.load(context, isLandscape)
                }
                ControlTutorialOverlay(
                    positions = positions,
                    isLandscape = isLandscape,
                    buttonLabel = "MENGERTI",
                    onDismiss = { showControlTutorial = false },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = dashboardReserve)
                )
            }
        }
    }
}

@Composable
private fun TrackSelectCard(
    track: TrackTheme,
    isSelected: Boolean,
    locked: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbRes = when (track) {
        TrackTheme.ALPINE_VALLEY -> R.drawable.img_bg_alpine_valley
        TrackTheme.PACIFIC_COAST -> R.drawable.img_bg_pacific_coast
        TrackTheme.DESERT_CANYON -> R.drawable.img_bg_desert_canyon
        TrackTheme.NEON_TOKYO -> R.drawable.img_bg_neon_tokyo
    }

    Box(
        modifier = modifier
            .height(74.dp)
            .testTag("track_card_${track.name}")
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) DashLedGreen else Color(0xFF3A3F4B),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = !locked) { onSelect() }
    ) {
        Image(
            painter = painterResource(id = thumbRes),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x22000000), Color(0xCC0D1016))
                    )
                )
        )
        if (locked) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Terkunci",
                    tint = NeonAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = track.shortName.uppercase(),
                color = if (isSelected) DashLedGreen else Color.White,
                fontSize = 11.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = if (locked) "TERKUNCI" else "${TrackGenerator.raceDistanceMeters(track) / 1000} km",
                color = if (locked) NeonAmber else RetroYellow,
                fontSize = 10.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MenuBigButton(
    title: String,
    sub: String,
    icon: ImageVector,
    bgColor: Color,
    textColor: Color,
    borderColor: Color? = null,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (borderColor != null) Modifier.border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = textColor,
                    modifier = Modifier.size(28.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = title,
                        color = textColor,
                        fontSize = 15.sp,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = sub,
                        color = if (textColor == Color.Black) Color(0xFF212930) else Color(0xFFADB5BD),
                        fontSize = 11.sp,
                        fontFamily = ChakraPetchFontFamily
                    )
                }
            }

            Text(
                text = "â–¶",
                color = textColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun HelpModal(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD000000))
            .clickable { onDismiss() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RetroPanel),
            border = androidx.compose.foundation.BorderStroke(2.dp, NeonOrange),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CARA BERMAIN",
                    color = NeonOrange,
                    fontSize = 15.sp,
                    fontFamily = PressStart2PFontFamily
                )

                Spacer(modifier = Modifier.height(14.dp))

                HelpItem(title = "Kemudi & Gas", desc = "Lingkaran putih transparan adalah tombol berikon. Stik kiri: geser kiri/kanan untuk belok, tarik ke bawah untuk rem. Tahan ikon panah ganda di kanan untuk melaju; ketuk 2x cepat tombol yang sama untuk NOS.")
                HelpItem(title = "Pukulan & Tendangan", desc = "Ketuk ikon sarung tangan (PUKUL) atau ikon tendangan (TENDANG) saat sejajar dengan rival. Saat membawa senjata, PUKUL otomatis menebas senjata.")
                HelpItem(title = "Spion Belakang Live", desc = "Pantau kaca spion kanan-kiri di dashboard bawah untuk melihat rival atau polisi yang menyusul.")
                HelpItem(title = "Ketahanan Motor (BIKE)", desc = "Hindari tabrakan lalu lintas agar bar BIKE tetap hijau; upgrade Armor di Garasi untuk daya tahan ekstra.")
                HelpItem(title = "Nitro NOS", desc = "NOS ada di tombol gas yang sama: ketuk 2x cepat untuk nyala selama bahan bakar tersedia; ketuk 2x lagi untuk mati.")
                HelpItem(title = "Atur Posisi Tombol", desc = "Pause atau Pengaturan > ATUR TOMBOL, lalu seret tombol sesuai jempol Anda.")

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        "MENGERTI & MAIN",
                        color = Color.Black,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsModal(
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit,
    onShowTutorial: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD000000))
            .clickable { onDismiss() }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RetroPanel),
            border = androidx.compose.foundation.BorderStroke(2.dp, CyberCyan),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "PENGATURAN",
                    color = CyberCyan,
                    fontSize = 15.sp,
                    fontFamily = PressStart2PFontFamily
                )
                Text(
                    text = "Tombol balapan tampil putih transparan. Atur posisinya agar pas dengan jempol Anda.",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    fontFamily = ChakraPetchFontFamily,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onOpenControls,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ATUR TOMBOL",
                        color = Color.Black,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Black
                    )
                }
                Button(
                    onClick = onShowTutorial,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF151B26)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = "LIHAT TUTORIAL KONTROL",
                        color = RetroYellow,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(
                        text = "TUTUP",
                        color = Color.Black,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpItem(title: String, desc: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = title,
            color = RetroYellow,
            fontSize = 13.sp,
            fontFamily = ChakraPetchFontFamily,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = desc,
            color = Color.LightGray,
            fontSize = 11.sp,
            fontFamily = ChakraPetchFontFamily
        )
    }
}
