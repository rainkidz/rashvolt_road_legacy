package com.example.ui.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DashFaceplate
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.PressStart2PFontFamily
import com.example.ui.theme.RetroYellow
import com.example.ui.theme.TextLight

/**
 * One-time (or replayable) walkthrough that reveals where the invisible buttons live.
 * Ghost rings use the player's saved layout so the picture matches their own arrangement.
 */
@Composable
fun ControlTutorialOverlay(
    positions: Map<RaceControl, ControlPos>,
    buttonLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE607090E))
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        positions.forEach { (control, pos) ->
            val sizeDp = RaceControlLayout.sizeDp(control)
            val accent = controlAccent(control)
            Box(
                modifier = Modifier
                    .offset(
                        x = with(density) { (pos.x * widthPx).toDp() } - (sizeDp / 2f).dp,
                        y = with(density) { (pos.y * heightPx).toDp() } - (sizeDp / 2f).dp
                    )
                    .size(sizeDp.dp)
                    .background(accent.copy(alpha = 0.18f), CircleShape)
                    .border(1.5.dp, accent.copy(alpha = 0.9f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = RaceControlLayout.label(control),
                    color = TextLight,
                    fontSize = 10.sp,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .background(DashFaceplate.copy(alpha = 0.96f), RoundedCornerShape(14.dp))
                .border(1.5.dp, RetroYellow.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "KONTROL TERSEMBUNYI",
                color = RetroYellow,
                fontSize = 13.sp,
                fontFamily = PressStart2PFontFamily
            )
            Text(
                text = "Tombol tidak digambar di layar, tapi tetap bisa ditekan di lingkaran ini:",
                color = TextLight.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontFamily = ChakraPetchFontFamily,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            )
            TutorialLine("KIRI / KANAN", "tahan untuk belok. REM ada di bawahnya.")
            TutorialLine("GAS", "tahan di kanan bawah.")
            TutorialLine("NOS", "ketuk 2x untuk nyala, ketuk 2x lagi untuk mati.")
            TutorialLine("PUKUL / TENDANG", "di atas GAS. Saat bawa senjata, PUKUL otomatis menebas senjata.")
            TutorialLine("ATUR POSISI", "Pause atau Pengaturan > ATUR TOMBOL, lalu seret bebas.")
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NeonOrange),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(top = 10.dp)
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = buttonLabel,
                    color = Color.Black,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun TutorialLine(title: String, body: String) {
    Text(
        text = "$title — $body",
        color = TextLight,
        fontSize = 11.sp,
        fontFamily = ChakraPetchFontFamily,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    )
}
