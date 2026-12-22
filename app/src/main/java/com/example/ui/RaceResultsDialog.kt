package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TimeAttackRecordStore
import com.example.game.RoadRashGameEngine
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.RetroYellow
import kotlin.math.roundToInt

@Composable
fun RaceResultsDialog(
    gameEngine: RoadRashGameEngine,
    onRematch: () -> Unit,
    onReturnMenu: () -> Unit,
    timeAttackBestSec: Float? = null,
    timeAttackIsNewBest: Boolean = false,
    modifier: Modifier = Modifier
) {
    val player = gameEngine.playerBiker
    val payout = gameEngine.calculatePayout()
    val dnfReason = gameEngine.dnfReason

    val rankTitle = when {
        gameEngine.isBusted -> "BUSTED BY POLICE!"
        dnfReason != null -> "DNF - $dnfReason"
        player.rank == 1 -> "1ST PLACE - WINNER!"
        player.rank == 2 -> "2ND PLACE - PODIUM!"
        player.rank == 3 -> "3RD PLACE - PODIUM!"
        else -> "${player.rank}TH PLACE - FINISHED"
    }

    val rankColor = when {
        gameEngine.isBusted -> Color(0xFFFF3D57)
        dnfReason != null -> NeonOrange
        player.rank == 1 -> RetroYellow
        player.rank == 2 -> Color(0xFFCFD8DC)
        player.rank == 3 -> Color(0xFFCD7F32)
        else -> NeonOrange
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF012111A))
                .border(2.5.dp, rankColor, RoundedCornerShape(16.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Trophy",
                    tint = rankColor,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = rankTitle,
                    color = rankColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Black
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Stats grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCard(label = "TIME", value = String.format("%.1fs", player.finishTimeSec), color = Color.White)
                    StatCard(label = "TOTAL KOS", value = "${player.totalKOs}", color = CyberCyan)
                    val topSpeed = maxOf(player.topSpeedReached, player.peakSpeedReached)
                    StatCard(label = "TOP SPEED", value = "${(if (topSpeed > 0f) topSpeed else player.maxSpeed).roundToInt()}", color = NeonAmber)
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (timeAttackBestSec != null) {
                    Text(
                        text = if (timeAttackIsNewBest) {
                            "NEW BEST: ${TimeAttackRecordStore.formatTime(timeAttackBestSec)}"
                        } else {
                            "BEST: ${TimeAttackRecordStore.formatTime(timeAttackBestSec)}"
                        },
                        color = if (timeAttackIsNewBest) RetroYellow else CyberCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Cash Rewards Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E1B2E))
                        .border(1.dp, NeonOrange, RoundedCornerShape(10.dp))
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "PRIZE PURSE & BOUNTY",
                                color = NeonAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Hadiah $${payout.prize} + KO $${payout.koBonus} - Denda $${payout.fines} - Servis $${payout.repair}",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "${if (payout.net >= 0) "+" else "-"}$${kotlin.math.abs(payout.net)}",
                            color = if (payout.net >= 0) RetroYellow else NeonOrange,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReturnMenu,
                        modifier = Modifier.weight(1f).testTag("results_menu_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("MAIN MENU", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                        modifier = Modifier.weight(1f).testTag("results_rematch_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Rematch", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("RACE AGAIN", color = Color.Black, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = color, fontSize = 18.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
    }
}
