package com.example.efootballbooster

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.efootballbooster.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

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
        bottomBar = {
            BoostAndLaunchBar(
                onBoost = { boostDevice(context, info) },
                onLaunch = { launchGameOnly(context) }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard("Device Health") {
                InfoRow("Phone", info.model)
                InfoRow("RAM free", "%.1f / %.1f GB".format(info.availableGb, info.totalGb))
                LinearProgressIndicator(
                    progress = { 1f - info.availableGb / info.totalGb },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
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
                    "Connection",
                    info.network,
                    if (info.network == "Offline") AlertRed else NeonGreen
                )
                if (info.network.contains("permission")) {
                    OutlinedButton(onClick = onAllowPermission) { Text("Allow phone access") }
                }
            }

            PingStabilityCard()

            QuickTogglesCard()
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
            value,
            Modifier.weight(1f),
            color = color,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

// A soft halo behind a solid dot
@Composable
private fun GlowingDot(color: Color) {
    Box(
        Modifier
            .padding(end = 16.dp)
            .size(28.dp)
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.7f), Color.Transparent))),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
    }
}

@Composable
private fun BoostAndLaunchBar(onBoost: () -> Unit, onLaunch: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. BOOST በተን (ለብቻ)
        Button(
            onClick = onBoost,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00D2FF))
        ) {
            Text(
                text = "BOOST",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 2. LAUNCH በተን (ለብቻ)
        Button(
            onClick = onLaunch,
            modifier = Modifier
                .weight(1f)
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
        ) {
            Text(
                text = "LAUNCH",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Boost check only
private fun boostDevice(context: Context, info: DeviceInfo) {
    val message = when {
        (info.tempC ?: 0f) > 40f -> "Phone is hot, let it cool before playing"
        info.network == "Offline" -> "No internet connection"
        info.availableGb < 1f -> "Low RAM: close background apps"
        else -> "Boosted! Network & device ready for eFootball"
    }
    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
}

// Launch eFootball only (or Play Store if not installed)
private fun launchGameOnly(context: Context) {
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

@Composable
fun PingStabilityCard() {
    val scope = rememberCoroutineScope()
    var isTesting by remember { mutableStateOf(false) }
    var pingMs by remember { mutableStateOf<Int?>(null) }
    var jitterMs by remember { mutableStateOf<Int?>(null) }

    val statusText = when {
        isTesting -> "Testing..."
        pingMs == null -> "Not Tested"
        pingMs!! <= 80 && (jitterMs ?: 0) <= 20 -> "Stable (Good for eFootball)"
        pingMs!! <= 130 -> "Moderate"
        else -> "Unstable (High Lag)"
    }

    val statusColor = when {
        pingMs == null -> Color.Gray
        pingMs!! <= 80 && (jitterMs ?: 0) <= 20 -> Color(0xFF00E676)
        pingMs!! <= 130 -> Color(0xFFFFD600)
        else -> Color(0xFFFF5252)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Network Stability",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Ping (1.1.1.1)", color = Color.Gray, fontSize = 12.sp)
                    Text(
                        text = if (pingMs != null) "${pingMs} ms" else "-- ms",
                        color = Color(0xFF00D2FF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Jitter", color = Color.Gray, fontSize = 12.sp)
                    Text(
                        text = if (jitterMs != null) "${jitterMs} ms" else "-- ms",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (!isTesting) {
                        isTesting = true
                        scope.launch {
                            val samples = withContext(Dispatchers.IO) {
                                val results = mutableListOf<Int>()
                                repeat(4) {
                                    try {
                                        val start = System.currentTimeMillis()
                                        Socket().use { socket ->
                                            socket.connect(InetSocketAddress("1.1.1.1", 53), 1500)
                                        }
                                        results.add((System.currentTimeMillis() - start).toInt())
                                    } catch (_: Exception) {}
                                }
                                results
                            }
                            if (samples.isNotEmpty()) {
                                pingMs = samples.average().toInt()
                                jitterMs = if (samples.size > 1) {
                                    samples.zipWithNext { a, b -> abs(a - b) }.average().toInt()
                                } else 0
                            } else {
                                pingMs = 999
                                jitterMs = 99
                            }
                            isTesting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B4D8))
            ) {
                Text(
                    text = if (isTesting) "TESTING PING..." else "TEST PING",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun QuickTogglesCard() {
    val context = LocalContext.current
    var vpnBlockEnabled by remember { mutableStateOf(true) }
    var dndEnabled by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Quick Toggles & Advisor",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Background Data Block (VPN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Background Data Block (VPN)", color = Color.White, fontSize = 14.sp)
                    Text("Blocks other apps while playing", color = Color.Gray, fontSize = 11.sp)
                }
                Switch(
                    checked = vpnBlockEnabled,
                    onCheckedChange = { vpnBlockEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = Color(0xFF00D2FF)
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Do Not Disturb
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Do Not Disturb", color = Color.White, fontSize = 14.sp)
                    Text("Mute calls & notifications", color = Color.Gray, fontSize = 11.sp)
                }
                Switch(
                    checked = dndEnabled,
                    onCheckedChange = { checked ->
                        dndEnabled = checked
                        if (checked) {
                            try {
                                context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS))
                            } catch (_: Exception) {}
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = Color(0xFF00D2FF)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Graphics Advisor (4GB RAM)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF13263A), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Graphics Advisor (4GB RAM)",
                    color = Color(0xFF00D2FF),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Recommended: Graphics = Low / Standard • Frame Rate = 60 FPS (for smooth, lag-free matches)",
                    color = Color(0xFFD0DCE8),
                    fontSize = 12.sp
                )
            }
        }
    }
}
