package com.example.efootballbooster

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

@Composable
fun MultiPingCard(strings: AppStrings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAmharic = strings.boost.any { it in '\u1200'..'\u137F' }

    var cfPing by remember { mutableStateOf<Long?>(null) }
    var googlePing by remember { mutableStateOf<Long?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    var isOffline by remember { mutableStateOf(false) }
    var pingHistory by remember { mutableStateOf(listOf<Long>()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(Color(0xFF00D2FF).copy(alpha = 0.45f), Color(0xFF132A45)))
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0D1B2A))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAmharic) "📈 የኔትወርክ መረጋጋት (Ping)" else "📈 Network Stability (Ping)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (isOffline) {
                    Text(
                        text = "Offline",
                        color = Color(0xFFFF5252),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            PingRow("Cloudflare (1.1.1.1)", cfPing, isOffline)
            PingRow("Google DNS (8.8.8.8)", googlePing, isOffline)

            // Live Network Stability Graph
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .background(Color(0xFF07111D), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pingHistory.isEmpty()) {
                    Text(
                        text = if (isAmharic) "ግራፉን ለማየት Test Ping ንካ" else "Tap Test Ping to view stability graph",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                } else {
                    PingStabilityGraph(history = pingHistory)
                }
            }

            // Graph Interpretation Box (Excellent / Good / Fair / Bad)
            if (isOffline) {
                InterpretationBadge(
                    title = if (isAmharic) "🔴 ኦፍላይን (Offline)" else "🔴 OFFLINE",
                    subtitle = if (isAmharic) "ኢንተርኔት አልተገናኘም — ዳታ ወይም Wi-Fi አብራ" else "No internet connection detected",
                    color = Color(0xFFFF5252)
                )
            } else if (pingHistory.isNotEmpty()) {
                val avgPing = pingHistory.average().toLong()
                val jitter = (pingHistory.maxOrNull() ?: 0L) - (pingHistory.minOrNull() ?: 0L)
                val (badgeTitle, badgeSub, badgeColor) = interpretNetwork(avgPing, jitter, isAmharic)
                InterpretationBadge(title = badgeTitle, subtitle = badgeSub, color = badgeColor)
            }

            Button(
                onClick = {
                    if (!isTesting) {
                        scope.launch {
                            isTesting = true
                            if (!isDeviceOnline(context)) {
                                isOffline = true
                                cfPing = null
                                googlePing = null
                                isTesting = false
                                return@launch
                            }
                            isOffline = false

                            // 3 ተከታታይ ናሙናዎችን ለክቶ ግራፉን በትክክል መሳል
                            repeat(3) {
                                val cf = withContext(Dispatchers.IO) { measureRealPing("1.1.1.1") }
                                val gg = withContext(Dispatchers.IO) { measureRealPing("8.8.8.8") }
                                cfPing = cf
                                googlePing = gg

                                if (cf < 0 && gg < 0) {
                                    isOffline = true
                                    isTesting = false
                                    return@launch
                                } else {
                                    val best = listOf(cf, gg).filter { it > 0 }.minOrNull()
                                    if (best != null) {
                                        pingHistory = (pingHistory + best).takeLast(12)
                                    }
                                }
                                delay(250)
                            }
                            isTesting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00D2FF))
            ) {
                Text(
                    text = if (isTesting) {
                        if (isAmharic) "እየለካ ነው..." else "Testing..."
                    } else {
                        "⚡ Test Ping"
                    },
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun InterpretationBadge(title: String, subtitle: String, color: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = title, color = color, fontSize = 13.sp, fontWeight = FontWeight.Black)
        Text(text = subtitle, color = Color(0xFFD0DCE8), fontSize = 11.sp)
    }
}

private fun interpretNetwork(
    avgPing: Long,
    jitter: Long,
    isAmharic: Boolean
): Triple<String, String, Color> {
    val stableText = if (jitter <= 35) {
        if (isAmharic) "የተረጋጋ" else "Stable"
    } else {
        if (isAmharic) "የሚዋዥቅ" else "Unstable"
    }

    return when {
        avgPing <= 65 -> Triple(
            if (isAmharic) "🟢 EXCELLENT (እጅግ በጣም ጥሩ)" else "🟢 EXCELLENT",
            if (isAmharic) "አማካይ: ${avgPing}ms • ሁኔታ: $stableText • ያለ ላግ ለመጫወት ምርጥ!"
            else "Avg: ${avgPing}ms • $stableText • Best for lag-free eFootball",
            Color(0xFF00E676)
        )
        avgPing <= 115 -> Triple(
            if (isAmharic) "🔵 GOOD (ጥሩ)" else "🔵 GOOD",
            if (isAmharic) "አማካይ: ${avgPing}ms • ሁኔታ: $stableText • ለኦንላይን ጨዋታ ጥሩ ነው"
            else "Avg: ${avgPing}ms • $stableText • Smooth online play",
            Color(0xFF00D2FF)
        )
        avgPing <= 170 -> Triple(
            if (isAmharic) "🟡 FAIR (መካከለኛ)" else "🟡 FAIR",
            if (isAmharic) "አማካይ: ${avgPing}ms • ሁኔታ: $stableText • ትንሽ መዘግየት ሊኖር ይችላል"
            else "Avg: ${avgPing}ms • $stableText • Slight delay possible",
            Color(0xFFFFD740)
        )
        else -> Triple(
            if (isAmharic) "🔴 BAD (ደካማ)" else "🔴 BAD",
            if (isAmharic) "አማካይ: ${avgPing}ms • ሁኔታ: $stableText • 4G/Wi-Fi ቀይር ወይም ቦታ ቀይር"
            else "Avg: ${avgPing}ms • $stableText • High lag risk, switch 4G/Wi-Fi",
            Color(0xFFFF5252)
        )
    }
}

@Composable
private fun PingRow(label: String, pingMs: Long?, isOffline: Boolean) {
    val valueText = when {
        isOffline -> "Offline"
        pingMs == null -> "--"
        pingMs < 0 -> "Failed"
        else -> "$pingMs ms"
    }
    val valueColor = when {
        isOffline || (pingMs != null && pingMs < 0) -> Color(0xFFFF5252)
        pingMs == null -> Color.Gray
        pingMs <= 65 -> Color(0xFF00E676)
        pingMs <= 115 -> Color(0xFF00D2FF)
        pingMs <= 170 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color(0xFFB0C4DE), fontSize = 13.sp)
        Text(valueText, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PingStabilityGraph(history: List<Long>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val maxVal = (history.maxOrNull() ?: 120L).coerceAtLeast(120L).toFloat()
        val w = size.width
        val h = size.height

        for (i in 1..2) {
            val y = h * i / 3f
            drawLine(
                color = Color(0xFF1A2D42),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val stepX = if (history.size > 1) w / (history.size - 1) else w
        val path = Path()

        history.forEachIndexed { index, value ->
            val x = if (history.size > 1) index * stepX else w / 2f
            val y = h - ((value.toFloat() / maxVal).coerceIn(0f, 1f) * (h - 14f)) - 7f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)

            val dotColor = when {
                value <= 65 -> Color(0xFF00E676)
                value <= 115 -> Color(0xFF00D2FF)
                value <= 170 -> Color(0xFFFFD740)
                else -> Color(0xFFFF5252)
            }
            drawCircle(color = dotColor, radius = 3.5.dp.toPx(), center = Offset(x, y))
        }

        if (history.size > 1) {
            drawPath(
                path = path,
                color = Color(0xFF00D2FF),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

private fun isDeviceOnline(context: Context): Boolean {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))
    } catch (_: Exception) {
        false
    }
}

private fun measureRealPing(host: String): Long {
    return try {
        val start = System.currentTimeMillis()
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, 53), 2000)
        }
        val elapsed = System.currentTimeMillis() - start
        if (elapsed > 0) elapsed else 1L
    } catch (_: Exception) {
        -1L
    }
}
