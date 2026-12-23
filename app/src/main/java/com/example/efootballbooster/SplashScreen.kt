package com.example.efootballbooster

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.efootballbooster.ui.theme.DeepSpaceBlack
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var startAnim by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var statusText by remember { mutableStateOf("Initializing Engine...") }

    val entryScale by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0.75f,
        animationSpec = tween(600),
        label = "scale"
    )
    val entryAlpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(600),
        label = "alpha"
    )
    val smoothProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(350),
        label = "prog"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        progress = 0.4f
        delay(550)
        statusText = "Checking Network & RAM..."
        progress = 0.8f
        delay(550)
        statusText = "Ready for eFootball ⚡"
        progress = 1f
        delay(500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2444), DeepSpaceBlack),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(entryScale)
                .alpha(entryAlpha)
                .padding(32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00D2FF).copy(alpha = 0.15f))
                    .border(2.dp, Color(0xFF00D2FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "⚡", fontSize = 46.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "eFootball Booster ET",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "MAX PERFORMANCE • LAG FREE",
                color = Color(0xFF00D2FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            LinearProgressIndicator(
                progress = { smoothProgress },
                modifier = Modifier
                    .width(200.dp)
                    .height(5.dp)
                    .clip(CircleShape),
                color = Color(0xFF00E676),
                trackColor = Color(0xFF13263A)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = statusText,
                color = Color(0xFFD0DCE8),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Text(
            text = "v1.0.0 • Developed by Micah Tilahun",
            color = Color.Gray,
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .alpha(entryAlpha)
        )
    }
}
