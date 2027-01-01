package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.hud.chamferedHudShape
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DashBezelMid
import com.example.ui.theme.DashFaceplate
import com.example.ui.theme.DashLedGreen
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.PressStart2PFontFamily
import com.example.ui.theme.RetroYellow
import com.example.ui.theme.TextLight

@Composable
fun PauseMenuDialog(
    trackName: String,
    isMuted: Boolean,
    onResume: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenControls: () -> Unit,
    onRestart: () -> Unit,
    onExitGame: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = remember {
        chamferedHudShape(cutTopStart = 0.08f, cutTopEnd = 0.08f, cutBottomStart = 0.08f, cutBottomEnd = 0.08f)
    }
    val btnShape = remember {
        chamferedHudShape(cutTopStart = 0.14f, cutTopEnd = 0.14f, cutBottomStart = 0.14f, cutBottomEnd = 0.14f)
    }
    val blockerInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xA607090E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .clickable(
                interactionSource = blockerInteraction,
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .clip(cardShape)
                .background(DashFaceplate.copy(alpha = 0.96f))
                .border(2.dp, RetroYellow.copy(alpha = 0.85f), cardShape)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "PAUSED",
                color = RetroYellow,
                fontSize = 20.sp,
                fontFamily = PressStart2PFontFamily,
                fontWeight = FontWeight.Black
            )
            Text(
                text = trackName.uppercase(),
                color = CyberCyan,
                fontSize = 11.sp,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 1. RESUME
            Button(
                onClick = onResume,
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DashLedGreen,
                    contentColor = Color.Black
                ),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_resume_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RESUME",
                    fontSize = 14.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black
                )
            }

            // 2. SOUND (ON / MUTED)
            OutlinedButton(
                onClick = onToggleMute,
                shape = btnShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF151B26),
                    contentColor = if (isMuted) NeonOrange else TextLight
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    SolidColor(if (isMuted) NeonOrange else CyberCyan.copy(alpha = 0.75f))
                ),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_sound_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Default.VolumeMute else Icons.Default.VolumeUp,
                        contentDescription = "Sound",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMuted) "SOUND: MUTED" else "SOUND: ON",
                        fontSize = 14.sp,
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3. CONTROL LAYOUT EDITOR
            OutlinedButton(
                onClick = onOpenControls,
                shape = btnShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF151B26),
                    contentColor = CyberCyan
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    SolidColor(CyberCyan.copy(alpha = 0.75f))
                ),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_controls_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Atur Tombol",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ATUR TOMBOL",
                    fontSize = 14.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            // 4. RESTART
            OutlinedButton(
                onClick = onRestart,
                shape = btnShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF151B26),
                    contentColor = RetroYellow
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.5.dp,
                    SolidColor(RetroYellow.copy(alpha = 0.75f))
                ),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Restart",
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RESTART",
                    fontSize = 14.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }

            // 4. EXIT GAME
            Button(
                onClick = onExitGame,
                shape = btnShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonOrange,
                    contentColor = Color.Black
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    SolidColor(DashBezelMid)
                ),
                contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pause_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Exit Game",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "EXIT GAME",
                    fontSize = 14.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
