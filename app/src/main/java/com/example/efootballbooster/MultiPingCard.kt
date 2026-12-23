package com.example.efootballbooster

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.abs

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
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color(0xFF00E5FF).copy(alpha = 0.45f),
                    Color(0xFF1A314A).copy(alpha = 0.6f),
                    Color(0xFF00E676).copy(alpha = 0.18f)
                )
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1624).copy(alpha = 0.92f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with modern vector icon badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF00E5FF).copy(alpha = 0.14f))
                            .border(1.dp, Color(0xFF00E5FF).copy(alpha = 0.3f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ModernIcons.Pulse,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isAmharic) "የኔትወርክ መረጋጋት" else "Network Stability",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isAmharic) "ቀጥታ የDNS Ping መለኪያ" else "Live DNS latency monitor",
                            fontSize = 11.sp,
                            color = Color(0xFF7D95AE)
                        )
                    }
                }

                if (isOffline) {
                    StatusChip(text = "OFFLINE", color = Color(0xFFFF5252))
                } else if (pingHistory.isNotEmpty()) {
                    val last = pingHistory.last()
                    val chipColor = when {
                        last <= 65 -> Color(0xFF00E676)
                        last <= 115 -> Color(0xFF00E5FF)
                        last <= 170 -> Color(0xFFFFD740)
                        else -> Color(0xFFFF5252)
                    }
                    StatusChip(text = "${last} ms", color = chipColor)
                }
            }

            // Glass DNS metric tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DnsTile(
                    modifier = Modifier.weight(1f),
                    title = "Cloudflare",
                    host = "1.1.1.1",
                    pingMs = cfPing,
                    isOffline = isOffline
                )
                DnsTile(
                    modifier = Modifier.weight(1f),
                    title = "Google DNS",
                    host = "8.8.8.8",
                    pingMs = googlePing,
                    isOffline = isOffline
                )
            }

            // Live Glass Graph Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF07111C), Color(0xFF0A192A))
                        )
                    )
                    .border(1.dp, Color(0xFF1A3046), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pingHistory.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.Signal,
                            contentDescription = null,
                            tint = Color(0xFF4C657D),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAmharic) "ግራፉን ለማየት Test Ping ንካ" else "Tap Test Ping to chart stability",
                            color = Color(0xFF6B849E),
                            fontSize = 11.sp
                        )
                    }
                } else {
                    PingStabilityGraph(history = pingHistory)
                }
            }

            // Interpretation Card
            if (isOffline) {
                InterpretationBadge(
                    title = if (isAmharic) "ኦፍላይን (Offline)" else "OFFLINE",
                    subtitle = if (isAmharic) "ኢንተርኔት አልተገናኘም — ዳታ ወይም Wi-Fi አብራ" else "No internet connection detected",
                    meta = null,
                    color = Color(0xFFFF5252)
                )
            } else if (pingHistory.isNotEmpty()) {
                val avgPing = pingHistory.average().toLong()
                val jitter = if (pingHistory.size > 1) {
                    pingHistory.zipWithNext { a, b -> abs(b - a) }.average().toLong()
                } else 0L
                val (badgeTitle, badgeSub, badgeColor) = interpretNetwork(avgPing, jitter, isAmharic)
                InterpretationBadge(
                    title = badgeTitle,
                    subtitle = badgeSub,
                    meta = "${avgPing}ms avg • ${jitter}ms jitter",
                    color = badgeColor
                )
            }

            // Modern Gradient Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (isTesting) listOf(Color(0xFF19586E), Color(0xFF1A6D7E))
                            else listOf(Color(0xFF00B4D8), Color(0xFF00E5FF))
                        )
                    )
                    .clickable(enabled = !isTesting) {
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
                                delay(220)
                            }
                            isTesting = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = ModernIcons.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF04101C),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = if (isTesting) {
                            if (isAmharic) "እየለካ ነው..." else "Testing..."
                        } else {
                            if (isAmharic) "ፒንግ ለካ (Test Ping)" else "Test Ping"
                        },
                        color = if (isTesting) Color.White else Color(0xFF04101C),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.4f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape)
        )
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DnsTile(
    modifier: Modifier = Modifier,
    title: String,
    host: String,
    pingMs: Long?,
    isOffline: Boolean
) {
    val valueText = when {
        isOffline -> "Offline"
        pingMs == null -> "--"
        pingMs < 0 -> "Failed"
        else -> "$pingMs ms"
    }
    val valueColor = when {
        isOffline || (pingMs != null && pingMs < 0) -> Color(0xFFFF5252)
        pingMs == null -> Color(0xFF7D95AE)
        pingMs <= 65 -> Color(0xFF00E676)
        pingMs <= 115 -> Color(0xFF00E5FF)
        pingMs <= 170 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF102033).copy(alpha = 0.7f))
            .border(1.dp, Color(0xFF1E354D), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, color = Color(0xFFDCE8F5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(host, color = Color(0xFF6B849E), fontSize = 10.sp)
            Text(valueText, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun InterpretationBadge(
    title: String,
    subtitle: String,
    meta: String?,
    color: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .border(1.dp, color.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(color, CircleShape)
                )
                Text(
                    text = title,
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
            if (meta != null) {
                Text(
                    text = meta,
                    color = Color(0xFFB7CAE0),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Text(text = subtitle, color = Color(0xFFD0DCE8), fontSize = 11.sp)
    }
}

private fun interpretNetwork(
    avgPing: Long,
    jitter: Long,
    isAmharic: Boolean
): Triple<String, String, Color> {
    val stableText = if (jitter <= 25) {
        if (isAmharic) "የተረጋጋ" else "Stable"
    } else {
        if (isAmharic) "የሚዋዥቅ" else "Unstable"
    }

    return when {
        avgPing <= 65 -> Triple(
            if (isAmharic) "EXCELLENT • እጅግ ጥሩ" else "EXCELLENT",
            if (isAmharic) "ሁኔታ: $stableText • ያለ ላግ ለመጫወት ምርጥ ነው"
            else "$stableText connection • Best for lag-free eFootball",
            Color(0xFF00E676)
        )
        avgPing <= 115 -> Triple(
            if (isAmharic) "GOOD • ጥሩ" else "GOOD",
            if (isAmharic) "ሁኔታ: $stableText • ለኦንላይን ጨዋታ ጥሩ ነው"
            else "$stableText connection • Smooth online gameplay",
            Color(0xFF00E5FF)
        )
        avgPing <= 170 -> Triple(
            if (isAmharic) "FAIR • መካከለኛ" else "FAIR",
            if (isAmharic) "ሁኔታ: $stableText • ትንሽ መዘግየት ሊኖር ይችላል"
            else "$stableText connection • Slight input delay possible",
            Color(0xFFFFD740)
        )
        else -> Triple(
            if (isAmharic) "BAD • ደካማ" else "BAD",
            if (isAmharic) "ሁኔታ: $stableText • 4G/Wi-Fi ወይም ቦታ ቀይር"
            else "$stableText connection • High lag risk, switch 4G/Wi-Fi",
            Color(0xFFFF5252)
        )
    }
}

@Composable
private fun PingStabilityGraph(history: List<Long>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val maxVal = (history.maxOrNull() ?: 120L).coerceAtLeast(120L).toFloat()
        val w = size.width
        val h = size.height
        val padY = 8.dp.toPx()
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        for (i in 1..2) {
            val y = h * i / 3f
            drawLine(
                color = Color(0xFF1E354D).copy(alpha = 0.7f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
        }

        val stepX = if (history.size > 1) w / (history.size - 1) else w
        val linePath = Path()
        val points = mutableListOf<Pair<Offset, Color>>()

        history.forEachIndexed { index, value ->
            val x = if (history.size > 1) index * stepX else w / 2f
            val y = (h - padY) - ((value.toFloat() / maxVal).coerceIn(0f, 1f) * usableH)
            if (index == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)

            val dotColor = when {
                value <= 65 -> Color(0xFF00E676)
                value <= 115 -> Color(0xFF00E5FF)
                value <= 170 -> Color(0xFFFFD740)
                else -> Color(0xFFFF5252)
            }
            points.add(Offset(x, y) to dotColor)
        }

        if (points.size > 1) {
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().first.x, h)
                lineTo(points.first().first.x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.25f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00E5FF), Color(0xFF00E676))
                ),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        points.forEach { (pt, color) ->
            drawCircle(color = color.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = pt)
            drawCircle(color = color, radius = 3.2.dp.toPx(), center = pt)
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
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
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
