package com.example.efootballbooster

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

private const val SERVER_EUROPE = "dynamodb.eu-central-1.amazonaws.com"
private const val SERVER_MIDDLE_EAST = "dynamodb.me-central-1.amazonaws.com"
private const val SPIKE_THRESHOLD_MS = 160L

@Composable
fun MultiPingCard(
    strings: AppStrings,
    onPingUpdated: (avgPingMs: Long?, packetLossPct: Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isAmharic = strings.boost.any { it in '\u1200'..'\u137F' }

    var cfPing by remember { mutableStateOf<Long?>(null) }
    var googlePing by remember { mutableStateOf<Long?>(null) }
    var euPing by remember { mutableStateOf<Long?>(null) }
    var mePing by remember { mutableStateOf<Long?>(null) }

    var liveBarPing by remember { mutableStateOf<Long?>(null) }
    var transportLabel by remember { mutableStateOf(getActiveTransportLabel(context, isAmharic)) }
    var isOffline by remember { mutableStateOf(!isDeviceOnline(context)) }

    var isQuickTesting by remember { mutableStateOf(false) }
    var isLiveMode by remember { mutableStateOf(false) }
    var isScreenActive by remember { mutableStateOf(true) }

    var pingHistory by remember { mutableStateOf(listOf<Long>()) }
    var totalProbes by remember { mutableStateOf(0) }
    var failedProbes by remember { mutableStateOf(0) }
    var spikeCount by remember { mutableStateOf(0) }

    // Auto-Pause when user leaves app or locks screen (saves battery & data)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isScreenActive = true
                Lifecycle.Event.ON_STOP -> {
                    isScreenActive = false
                    isLiveMode = false
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Continuous Live Network Bar + Live Graph Loop
    LaunchedEffect(isScreenActive, isLiveMode, isAmharic) {
        if (!isScreenActive) return@LaunchedEffect
        var tick = 0
        while (isActive) {
            transportLabel = getActiveTransportLabel(context, isAmharic)
            val online = isDeviceOnline(context)
            if (!online) {
                isOffline = true
                liveBarPing = null
                onPingUpdated(null, 100)
                if (isLiveMode) {
                    totalProbes += 1
                    failedProbes += 1
                    pingHistory = (pingHistory + -1L).takeLast(18)
                }
                delay(if (isLiveMode) 1400 else 2500)
                continue
            }

            if (isLiveMode) {
                isOffline = false
                val cf = withContext(Dispatchers.IO) { measureRealPing("1.1.1.1", 53, 1600) }
                val sample = if (cf > 0) cf else withContext(Dispatchers.IO) { measureRealPing("8.8.8.8", 53, 1600) }
                cfPing = cf
                totalProbes += 1

                if (sample > 0) {
                    liveBarPing = sample
                    if (sample >= SPIKE_THRESHOLD_MS) spikeCount += 1
                    pingHistory = (pingHistory + sample).takeLast(18)
                } else {
                    failedProbes += 1
                    liveBarPing = null
                    pingHistory = (pingHistory + -1L).takeLast(18)
                }

                // Refresh regional servers every 5 ticks during Live Mode
                if (tick % 5 == 0) {
                    val (eu, me) = withContext(Dispatchers.IO) {
                        coroutineScope {
                            val euJob = async { measureRealPing(SERVER_EUROPE, 443, 2200) }
                            val meJob = async { measureRealPing(SERVER_MIDDLE_EAST, 443, 2200) }
                            euJob.await() to meJob.await()
                        }
                    }
                    euPing = eu
                    mePing = me
                }

                val valid = pingHistory.filter { it > 0 }
                val lossPct = if (totalProbes > 0) (failedProbes * 100) / totalProbes else 0
                onPingUpdated(if (valid.isNotEmpty()) valid.average().toLong() else null, lossPct)

                tick += 1
                delay(1200)
            } else {
                // Idle Live Network Bar (always alive while screen is visible)
                if (!isQuickTesting) {
                    val quick = withContext(Dispatchers.IO) { measureRealPing("1.1.1.1", 53, 1600) }
                    if (quick > 0) {
                        isOffline = false
                        liveBarPing = quick
                        val valid = pingHistory.filter { it > 0 }
                        val avg = if (valid.isNotEmpty()) valid.average().toLong() else quick
                        val loss = if (totalProbes > 0) (failedProbes * 100) / totalProbes else 0
                        onPingUpdated(avg, loss)
                    } else {
                        isOffline = !isDeviceOnline(context)
                        liveBarPing = null
                        if (isOffline) onPingUpdated(null, 100)
                    }
                }
                delay(2600)
            }
        }
    }

    val validPings = pingHistory.filter { it > 0 }
    val lossPct = if (totalProbes > 0) (failedProbes * 100) / totalProbes else 0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color(0xFF00E5FF).copy(alpha = 0.45f),
                    Color(0xFF1A314A).copy(alpha = 0.6f),
                    Color(0xFF00E676).copy(alpha = 0.2f)
                )
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1624).copy(alpha = 0.92f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Card Header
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
                            text = if (isLiveMode) {
                                if (isAmharic) "ቀጥታ ግራፍ በመለካት ላይ..." else "Live monitor running..."
                            } else {
                                if (isAmharic) "ቀጥታ ባር + የሰርቨር Ping" else "Live bar + Server latency"
                            },
                            fontSize = 11.sp,
                            color = if (isLiveMode) Color(0xFF00E676) else Color(0xFF7D95AE)
                        )
                    }
                }

                when {
                    isOffline -> StatusChip(text = "OFFLINE", color = Color(0xFFFF5252))
                    isLiveMode -> StatusChip(
                        text = liveBarPing?.let { "LIVE • ${it}ms" } ?: "LIVE",
                        color = Color(0xFF00E676)
                    )
                    liveBarPing != null -> {
                        val p = liveBarPing!!
                        val chipColor = when {
                            p <= 65 -> Color(0xFF00E676)
                            p <= 115 -> Color(0xFF00E5FF)
                            p <= 165 -> Color(0xFFFFD740)
                            else -> Color(0xFFFF5252)
                        }
                        StatusChip(text = "${p} ms", color = chipColor)
                    }
                }
            }

            // Always-Live Network Bar
            LiveNetworkBar(
                pingMs = liveBarPing,
                isOffline = isOffline,
                transportLabel = transportLabel,
                isAmharic = isAmharic
            )

            // DNS Latency Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PingMiniTile(
                    modifier = Modifier.weight(1f),
                    title = "Cloudflare",
                    sub = "1.1.1.1",
                    pingMs = cfPing,
                    isOffline = isOffline
                )
                PingMiniTile(
                    modifier = Modifier.weight(1f),
                    title = "Google DNS",
                    sub = "8.8.8.8",
                    pingMs = googlePing,
                    isOffline = isOffline
                )
            }

            // eFootball Regional Server Row (Europe & Middle East)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PingMiniTile(
                    modifier = Modifier.weight(1f),
                    title = if (isAmharic) "አውሮፓ (EU)" else "Europe (EU)",
                    sub = "Frankfurt",
                    pingMs = euPing,
                    isOffline = isOffline
                )
                PingMiniTile(
                    modifier = Modifier.weight(1f),
                    title = if (isAmharic) "መካከለኛ ምስራቅ" else "Middle East",
                    sub = "UAE Server",
                    pingMs = mePing,
                    isOffline = isOffline
                )
            }
            // Live Stability Graph Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF07111C), Color(0xFF0A192A))
                        )
                    )
                    .border(
                        1.dp,
                        if (isLiveMode) Color(0xFF00E676).copy(alpha = 0.45f) else Color(0xFF1A3046),
                        RoundedCornerShape(14.dp)
                    )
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
                            text = if (isAmharic) "ግራፉን ለማየት Quick Test ወይም Live ንካ"
                            else "Tap Quick Test or Live to chart ping",
                            color = Color(0xFF6B849E),
                            fontSize = 11.sp
                        )
                    }
                } else {
                    PingStabilityGraph(history = pingHistory)
                }
            }

            // Packet Loss, Spikes & Min/Avg/Max Summary Strip
            if (totalProbes > 0) {
                val minVal = validPings.minOrNull()?.let { "${it}ms" } ?: "--"
                val avgVal = if (validPings.isNotEmpty()) "${validPings.average().toLong()}ms" else "--"
                val maxVal = validPings.maxOrNull()?.let { "${it}ms" } ?: "--"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricPill(
                        modifier = Modifier.weight(1f),
                        label = "Loss",
                        value = "$lossPct%",
                        color = when {
                            lossPct == 0 -> Color(0xFF00E676)
                            lossPct < 10 -> Color(0xFFFFD740)
                            else -> Color(0xFFFF5252)
                        }
                    )
                    MetricPill(
                        modifier = Modifier.weight(1f),
                        label = "Spikes",
                        value = "$spikeCount",
                        color = if (spikeCount == 0) Color(0xFF00E5FF) else Color(0xFFFFD740)
                    )
                    MetricPill(
                        modifier = Modifier.weight(1.35f),
                        label = "Min / Avg / Max",
                        value = "$minVal / $avgVal / $maxVal",
                        color = Color(0xFFDCE8F5)
                    )
                }
            }

            // Graph Interpretation Box
            if (isOffline) {
                InterpretationBadge(
                    title = if (isAmharic) "ኦፍላይን (Offline)" else "OFFLINE",
                    subtitle = if (isAmharic) "ኢንተርኔት አልተገናኘም — ዳታ ወይም Wi-Fi አብራ"
                    else "No internet connection detected",
                    meta = null,
                    color = Color(0xFFFF5252)
                )
            } else if (validPings.isNotEmpty()) {
                val avgPing = validPings.average().toLong()
                val jitter = if (validPings.size > 1) {
                    validPings.zipWithNext { a, b -> abs(b - a) }.average().toLong()
                } else 0L
                val (badgeTitle, badgeSub, badgeColor) = interpretNetwork(avgPing, jitter, lossPct, isAmharic)
                InterpretationBadge(
                    title = badgeTitle,
                    subtitle = badgeSub,
                    meta = "${avgPing}ms avg • ${jitter}ms jitter",
                    color = badgeColor
                )
            }

            // 2-Mode Action Row: Quick Test + Live Monitor (Start / Stop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode 1: Quick Test (3 samples + DNS + Regional Servers)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isQuickTesting) listOf(Color(0xFF19586E), Color(0xFF1A6D7E))
                                else listOf(Color(0xFF00B4D8), Color(0xFF00E5FF))
                            )
                        )
                        .clickable(enabled = !isQuickTesting) {
                            isLiveMode = false
                            scope.launch {
                                isQuickTesting = true
                                if (!isDeviceOnline(context)) {
                                    isOffline = true
                                    cfPing = null
                                    googlePing = null
                                    euPing = null
                                    mePing = null
                                    liveBarPing = null
                                    onPingUpdated(null, 100)
                                    isQuickTesting = false
                                    return@launch
                                }
                                isOffline = false
                                totalProbes = 0
                                failedProbes = 0
                                spikeCount = 0
                                pingHistory = emptyList()

                                // Measure regional game servers concurrently
                                val (eu, me) = withContext(Dispatchers.IO) {
                                    coroutineScope {
                                        val euJob = async { measureRealPing(SERVER_EUROPE, 443, 2400) }
                                        val meJob = async { measureRealPing(SERVER_MIDDLE_EAST, 443, 2400) }
                                        euJob.await() to meJob.await()
                                    }
                                }
                                euPing = eu
                                mePing = me

                                // 3 quick DNS stability samples
                                repeat(3) {
                                    val (cf, gg) = withContext(Dispatchers.IO) {
                                        coroutineScope {
                                            val cfJob = async { measureRealPing("1.1.1.1", 53, 1800) }
                                            val ggJob = async { measureRealPing("8.8.8.8", 53, 1800) }
                                            cfJob.await() to ggJob.await()
                                        }
                                    }
                                    cfPing = cf
                                    googlePing = gg
                                    totalProbes += 1

                                    val best = listOf(cf, gg).filter { it > 0 }.minOrNull()
                                    if (best != null) {
                                        liveBarPing = best
                                        if (best >= SPIKE_THRESHOLD_MS) spikeCount += 1
                                        pingHistory = (pingHistory + best).takeLast(18)
                                    } else {
                                        failedProbes += 1
                                        pingHistory = (pingHistory + -1L).takeLast(18)
                                    }
                                    delay(200)
                                }

                                val valid = pingHistory.filter { it > 0 }
                                if (valid.isEmpty()) {
                                    isOffline = !isDeviceOnline(context)
                                    onPingUpdated(null, 100)
                                } else {
                                    val loss = if (totalProbes > 0) (failedProbes * 100) / totalProbes else 0
                                    onPingUpdated(valid.average().toLong(), loss)
                                }
                                isQuickTesting = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isQuickTesting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = ModernIcons.Bolt,
                                contentDescription = null,
                                tint = Color(0xFF04101C),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isQuickTesting) {
                                if (isAmharic) "እየለካ..." else "Testing..."
                            } else {
                                if (isAmharic) "ፈጣን ፍተሻ" else "Quick Test"
                            },
                            color = if (isQuickTesting) Color.White else Color(0xFF04101C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Mode 2: Continuous Live Graph (Start / Stop)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            if (isLiveMode) {
                                Brush.horizontalGradient(listOf(Color(0xFFD32F2F), Color(0xFFFF5252)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF00B86B), Color(0xFF00E676)))
                            }
                        )
                        .clickable(enabled = !isQuickTesting) {
                            if (isLiveMode) {
                                isLiveMode = false
                            } else {
                                totalProbes = 0
                                failedProbes = 0
                                spikeCount = 0
                                pingHistory = emptyList()
                                isLiveMode = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isLiveMode) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color.White, RoundedCornerShape(2.dp))
                            )
                        } else {
                            Icon(
                                imageVector = ModernIcons.Pulse,
                                contentDescription = null,
                                tint = Color(0xFF04101C),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = if (isLiveMode) {
                                if (isAmharic) "አቁም (Stop)" else "Stop Live"
                            } else {
                                if (isAmharic) "ላይቭ ግራፍ" else "Live Graph"
                            },
                            color = if (isLiveMode) Color.White else Color(0xFF04101C),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun LiveNetworkBar(
    pingMs: Long?,
    isOffline: Boolean,
    transportLabel: String,
    isAmharic: Boolean
) {
    val targetFraction = when {
        isOffline || pingMs == null -> 0.06f
        pingMs <= 55 -> 1.0f
        pingMs <= 85 -> 0.84f
        pingMs <= 125 -> 0.65f
        pingMs <= 170 -> 0.44f
        else -> 0.24f
    }
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 450),
        label = "liveNetBar"
    )
    val barColor = when {
        isOffline || pingMs == null -> Color(0xFFFF5252)
        pingMs <= 75 -> Color(0xFF00E676)
        pingMs <= 125 -> Color(0xFF00E5FF)
        pingMs <= 170 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }
    val qualityLabel = when {
        isOffline -> if (isAmharic) "ኢንተርኔት የለም" else "No Signal"
        pingMs == null -> if (isAmharic) "በመፈተሽ ላይ..." else "Checking..."
        pingMs <= 75 -> if (isAmharic) "እጅግ ፈጣን" else "Strong"
        pingMs <= 125 -> if (isAmharic) "ጥሩ" else "Good"
        pingMs <= 170 -> if (isAmharic) "መካከለኛ" else "Fair"
        else -> if (isAmharic) "ደካማ" else "Weak"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0E1D2E).copy(alpha = 0.78f))
            .border(1.dp, barColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(barColor, CircleShape)
                )
                Text(
                    text = "LIVE BAR • $transportLabel",
                    color = Color(0xFFDCE8F5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (pingMs != null && !isOffline) "$qualityLabel • ${pingMs}ms" else qualityLabel,
                color = barColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Smooth glowing live progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color(0xFF16273A))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill.coerceIn(0.05f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor.copy(alpha = 0.65f), barColor)
                        )
                    )
            )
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
private fun PingMiniTile(
    modifier: Modifier = Modifier,
    title: String,
    sub: String,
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
        pingMs <= 75 -> Color(0xFF00E676)
        pingMs <= 125 -> Color(0xFF00E5FF)
        pingMs <= 175 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF102033).copy(alpha = 0.72f))
            .border(1.dp, Color(0xFF1E354D), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, color = Color(0xFFDCE8F5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(sub, color = Color(0xFF6B849E), fontSize = 10.sp)
            Text(valueText, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun MetricPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0D1C2D))
            .border(1.dp, Color(0xFF1B3148), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = Color(0xFF7D95AE), fontSize = 9.sp, fontWeight = FontWeight.Medium)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    lossPct: Int,
    isAmharic: Boolean
): Triple<String, String, Color> {
    val stableText = if (jitter <= 25 && lossPct == 0) {
        if (isAmharic) "የተረጋጋ" else "Stable"
    } else {
        if (isAmharic) "የሚዋዥቅ" else "Unstable"
    }

    if (lossPct >= 15) {
        return Triple(
            if (isAmharic) "BAD • ፓኬት እየጠፋ ነው ($lossPct%)" else "BAD • HIGH PACKET LOSS ($lossPct%)",
            if (isAmharic) "ጨዋታ ሊቆራረጥ ይችላል — 4G/Wi-Fi ወይም ቦታ ቀይር"
            else "High freeze/disconnect risk — switch 4G or Wi-Fi",
            Color(0xFFFF5252)
        )
    }

    return when {
        avgPing <= 65 && lossPct == 0 -> Triple(
            if (isAmharic) "EXCELLENT • እጅግ ጥሩ" else "EXCELLENT",
            if (isAmharic) "ሁኔታ: $stableText • ያለ ላግ ለመጫወት ምርጥ ነው"
            else "$stableText connection • Best for lag-free eFootball",
            Color(0xFF00E676)
        )
        avgPing <= 115 && lossPct < 5 -> Triple(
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
        val valid = history.filter { it > 0 }
        val maxVal = (valid.maxOrNull() ?: 120L).coerceAtLeast(120L).toFloat()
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
        val validPoints = mutableListOf<Pair<Offset, Color>>()
        val lossOffsets = mutableListOf<Offset>()
        var startedLine = false

        history.forEachIndexed { index, value ->
            val x = if (history.size > 1) index * stepX else w / 2f
            if (value <= 0L) {
                lossOffsets.add(Offset(x, padY + 2f))
                startedLine = false
            } else {
                val y = (h - padY) - ((value.toFloat() / maxVal).coerceIn(0f, 1f) * usableH)
                if (!startedLine) {
                    linePath.moveTo(x, y)
                    startedLine = true
                } else {
                    linePath.lineTo(x, y)
                }
                val dotColor = when {
                    value <= 65 -> Color(0xFF00E676)
                    value <= 115 -> Color(0xFF00E5FF)
                    value <= 165 -> Color(0xFFFFD740)
                    else -> Color(0xFFFF5252)
                }
                validPoints.add(Offset(x, y) to dotColor)
            }
        }

        if (validPoints.size > 1) {
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(validPoints.last().first.x, h)
                lineTo(validPoints.first().first.x, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF00E5FF).copy(alpha = 0.22f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF00E5FF), Color(0xFF00E676))
                ),
                style = Stroke(
                    width = 2.3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        validPoints.forEach { (pt, color) ->
            drawCircle(color = color.copy(alpha = 0.26f), radius = 5.5.dp.toPx(), center = pt)
            drawCircle(color = color, radius = 3.dp.toPx(), center = pt)
        }

        // Draw red X markers for packet loss drops
        val crossSize = 4.dp.toPx()
        lossOffsets.forEach { pt ->
            drawLine(
                color = Color(0xFFFF5252),
                start = Offset(pt.x - crossSize, pt.y - crossSize),
                end = Offset(pt.x + crossSize, pt.y + crossSize),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFF5252),
                start = Offset(pt.x + crossSize, pt.y - crossSize),
                end = Offset(pt.x - crossSize, pt.y + crossSize),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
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
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    } catch (_: Exception) {
        false
    }
}

private fun getActiveTransportLabel(context: Context, isAmharic: Boolean): String {
    return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return if (isAmharic) "ኦፍላይን" else "Offline"
        when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> if (isAmharic) "ሞባይል ዳታ" else "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> if (isAmharic) "ኦፍላይን" else "Offline"
        }
    } catch (_: Exception) {
        if (isAmharic) "ኦፍላይን" else "Offline"
    }
}

private fun measureRealPing(host: String, port: Int = 53, timeoutMs: Int = 2000): Long {
    return try {
        val start = System.currentTimeMillis()
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
        }
        val elapsed = System.currentTimeMillis() - start
        if (elapsed > 0) elapsed else 1L
    } catch (_: Exception) {
        -1L
    }
}
