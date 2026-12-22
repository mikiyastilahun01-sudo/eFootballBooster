package com.example.efootballbooster

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.efootballbooster.ui.theme.*
import kotlinx.coroutines.delay

private const val EFOOTBALL_PACKAGE = "jp.konami.pesam"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(onAllowPermission: () -> Unit) {
    val context = LocalContext.current
    var info by remember { mutableStateOf(readDeviceInfo(context)) }

    // Refresh the readings every 2 seconds
    LaunchedEffect(Unit) {
        while (true) {
            info = readDeviceInfo(context)
            delay(2000)
        }
    }

    val hot = (info.tempC ?: 0f) > 40f
    val healthy = !hot && info.network != "Offline"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("eFootball Booster ET", fontWeight = FontWeight.Black) },
                actions = { GlowingDot(if (healthy) NeonGreen else AlertRed) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpaceBlack)
            )
        },
        bottomBar = { BoostButton { launchGame(context, info) } }
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard("Device Health") {
                InfoRow("Phone", info.model)
                InfoRow("RAM free", "%.1f / %.1f GB".format(info.availableGb, info.totalGb))
                // The bar shows how much RAM is in use
                LinearProgressIndicator(
                    progress = { 1f - info.availableGb / info.totalGb },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
                )
                InfoRow(
                    "Battery temperature",
                    info.tempC?.let { "%.1f °C".format(it) } ?: "Unknown",
                    if (hot) AlertRed else NeonGreen
                )
                if (hot) Text("⚠ Too hot. Let your phone cool before playing.", color = AlertRed)
            }

            InfoCard("SIM & Network") {
                val local = info.carrier.startsWith("Ethio") || info.carrier.startsWith("Safaricom")
                InfoRow("Carrier", info.carrier, if (local) NeonBlue else TextPrimary)
                InfoRow(
                    "Connection", info.network,
                    if (info.network == "Offline") AlertRed else NeonGreen
                )
                if (info.network.contains("permission")) {
                    OutlinedButton(onClick = onAllowPermission) { Text("Allow phone access") }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MidnightBlue)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color = TextPrimary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = TextSecondary)
        Text(
            value, Modifier.weight(1f), color = color,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End
        )
    }
}

// A soft halo behind a solid dot
@Composable
private fun GlowingDot(color: Color) {
    Box(
        Modifier.padding(end = 16.dp).size(28.dp)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.7f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
    }
}

@Composable
private fun BoostButton(onClick: () -> Unit) {
    val glow by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "glow"
    )
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().height(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(220.dp).drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        0.6f to NeonBlue.copy(alpha = glow),
                        1f to Color.Transparent
                    )
                )
            }
        )
        Button(onClick, Modifier.size(170.dp), shape = CircleShape) {
            Text(
                "BOOST & LAUNCH\neFOOTBALL",
                textAlign = TextAlign.Center, fontWeight = FontWeight.Black
            )
        }
    }
}

// Quick pre-match check, then open the game (or its Play Store page)
private fun launchGame(context: Context, info: DeviceInfo) {
    val message = when {
        (info.tempC ?: 0f) > 40f -> "Phone is hot, expect lag"
        info.network == "Offline" -> "No internet connection"
        info.availableGb < 1f -> "Low RAM: close other apps"
        else -> "Ready to play!"
    }
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    val intent = context.packageManager.getLaunchIntentForPackage(EFOOTBALL_PACKAGE)
        ?: Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$EFOOTBALL_PACKAGE")
        )
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Could not open eFootball", Toast.LENGTH_SHORT).show()
    }
}
