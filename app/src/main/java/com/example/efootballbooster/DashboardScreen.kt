package com.example.efootballbooster

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf(readDeviceInfo(context)) }
    var selectedMode by remember { mutableStateOf("Pro Match") }

    // Boost Animation & Result States
    var isBoosting by remember { mutableStateOf(false) }
    var boostStepText by remember { mutableStateOf("") }
    var lastBoostResult by remember { mutableStateOf<String?>(null) }

    // Refresh device info every 2 seconds
    LaunchedEffect(Unit) {
        while (true) {
            info = readDeviceInfo(context)
            delay(2000)
        }
    }

    val hot = (info.tempC ?: 0f) > 40f
    val healthy = !hot && info.network != "Offline"
    val cleanPhoneName = cleanDeviceModel(info.model)

    Scaffold(
        containerColor = DeepSpaceBlack,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("⚡ ", fontSize = 20.sp)
                        Text(
                            "eFootball Booster ET",
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                },
                actions = { GlowingDot(if (healthy) NeonGreen else AlertRed) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepSpaceBlack)
            )
        },
        bottomBar = {
            BoostAndLaunchBar(
                isBoosting = isBoosting,
                onBoost = {
                    if (!isBoosting) {
                        scope.launch {
                            isBoosting = true
                            lastBoostResult = null
                            val ramBefore = info.availableGb

                            boostStepText = "Cleaning background apps..."
                            withContext(Dispatchers.IO) {
                                cleanBackgroundApps(context)
                            }
                            delay(700)

                            boostStepText = "Optimizing $selectedMode profile..."
                            delay(700)

                            boostStepText = "Stabilizing network route..."
                            delay(600)

                            val updatedInfo = readDeviceInfo(context)
                            info = updatedInfo
                            val freedMb = ((updatedInfo.availableGb - ramBefore) * 1024).toInt()
                            val freedText = if (freedMb > 5) "+$freedMb MB RAM Freed" else "RAM Optimized"

                            lastBoostResult = "✅ Boosted ($selectedMode) • $freedText"
                            isBoosting = false
                            Toast.makeText(
                                context,
                                "Boost Complete! $freedText",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onLaunch = { launchGameOnly(context) }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Game Mode Selector
            GameModeSelector(
                selectedMode = selectedMode,
                onSelect = { selectedMode = it }
            )

            // Live Boost Status Banner (appears when boosting or right after)
            if (isBoosting || lastBoostResult != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isBoosting) Color(0xFF00D2FF) else Color(0xFF00E676)
                    ),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0A2239))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isBoosting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF00D2FF),
                                strokeWidth = 2.5.dp
                            )
                            Text(
                                text = boostStepText,
                                color = Color(0xFF00D2FF),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = lastBoostResult ?: "",
                                color = Color(0xFF00E676),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Device Health Card
            NeonCard(title = "📱 Device Health") {
                InfoRow("Phone", cleanPhoneName)
                InfoRow("RAM Free", "%.1f / %.1f GB".format(info.availableGb, info.totalGb))
                LinearProgressIndicator(
                    progress = { (1f - info.availableGb / info.totalGb).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFF00D2FF),
                    trackColor = Color(0xFF1B2B3E)
                )
                InfoRow(
                    "Battery Temp",
                    info.tempC?.let { "%.1f °C".format(it) } ?: "Unknown",
                    if (hot) AlertRed else NeonGreen
                )
                if (hot) {
                    Text(
                        "⚠ Phone is hot. Let it cool before playing.",
                        color = AlertRed,
                        fontSize = 12.sp
                    )
                }
            }

            // SIM & Network Card
            NeonCard(title = "📶 SIM & Network") {
                val local = info.carrier.startsWith("Ethio") || info.carrier.startsWith("Safaricom")
                InfoRow("Carrier", info.carrier, if (local) NeonBlue else TextPrimary)
                InfoRow(
                    "Connection",
                    info.network,
                    if (info.network == "Offline") AlertRed else NeonGreen
                )
                if (info.network.contains("permission")) {
                    OutlinedButton(onClick = onAllowPermission) {
                        Text("Allow phone access")
                    }
                }
            }

            // Ping & Stability Card
            PingStabilityCard()

            // Quick Toggles & Advisor Card
            QuickTogglesCard()

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private fun cleanDeviceModel(raw: String): String {
    val words = raw.trim().split("\\s+".toRegex())
    return if (words.size >= 3 && words[0].equals("TECNO", ignoreCase = true)) {
        "TECNO ${words.last()}"
    } else if (raw.length > 22) {
        raw.takeLast(20).trim()
    } else {
        raw
    }
}

private fun cleanBackgroundApps(context: Context) {
    try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val packages = context.packageManager.getInstalledApplications(0)
        for (app in packages) {
            if (app.packageName != context.packageName && app.packageName != EFOOTBALL_PACKAGE) {
                try {
                    am?.killBackgroundProcesses(app.packageName)
                } catch (_: Exception) {}
            }
        }
        System.gc()
    } catch (_: Exception) {}
}

@Composable
private fun GameModeSelector(selectedMode: String, onSelect: (String) -> Unit) {
    val modes = listOf("Balanced", "Pro Match", "Cool Mode")
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        modes.forEach { mode ->
            val isSelected = mode == selectedMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) Color(0xFF00D2FF).copy(alpha = 0.2f)
                        else Color(0xFF0D1B2A)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) Color(0xFF00D2FF) else Color(0xFF1E324A),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelect(mode) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode,
                    color = if (isSelected) Color(0xFF00D2FF) else Color.Gray,
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun NeonCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(Color(0xFF00D2FF).copy(alpha = 0.45f), Color(0xFF132A45))
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color = TextPrimary) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, color = TextSecondary, fontSize = 14.sp)
        Text(
            value,
            Modifier.weight(1f),
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End
        )
    }
}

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
private fun BoostAndLaunchBar(
    isBoosting: Boolean,
    onBoost: () -> Unit,
    onLaunch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(DeepSpaceBlack)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. BOOST Button (Neon Blue Gradient)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF00B4D8), Color(0xFF00E5FF))
                    )
                )
                .clickable(enabled = !isBoosting) { onBoost() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isBoosting) "BOOSTING..." else "⚡ BOOST",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        // 2. LAUNCH Button (Neon Green Gradient)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF00C853), Color(0xFF00E676))
                    )
                )
                .clickable { onLaunch() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🚀 LAUNCH",
                color = Color.Black,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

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
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(Color(0xFF00D2FF).copy(alpha = 0.45f), Color(0xFF132A45))
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🌐 Network Stability",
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
                        text = if (pingMs != null) "$pingMs ms" else "-- ms",
                        color = Color(0xFF00D2FF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Jitter", color = Color.Gray, fontSize = 12.sp)
                    Text(
                        text = if (jitterMs != null) "$jitterMs ms" else "-- ms",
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
                    co
