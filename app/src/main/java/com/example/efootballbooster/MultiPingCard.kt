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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

private val CardDeepBg = Color(0xFF07152C)
private val CardInnerBg = Color(0xFF0A1C3A)
private val ElectricBlue = Color(0xFF00A8FF)
private val NeonCyan = Color(0xFF00E5FF)
private val NeonLime = Color(0xFF4CFF2E)
private val VividGreen = Color(0xFF00E676)
private val MutedSlate = Color(0xFF8AA4C8)

@Composable
fun MultiPingCard(
    strings: AppStrings,
    onPingUpdated: (avgPingMs: Long?, packetLossPct: Int) -> Unit = { _, _ -> },
    onServersUpdated: (euMs: Long?, meMs: Long?) -> Unit = { _, _ -> }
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

    // Auto-Pause when app goes to background or screen locks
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
                    onServersUpdated(eu, me)
                }

                val valid = pingHistory.filter { it > 0 }
                val lossPct = if (totalProbes > 0) (failedProbes * 100) / totalProbes else 0
                onPingUpdated(if (valid.isNotEmpty()) valid.average().toLong() else null, lossPct)

                tick += 1
                delay(1200)
            } else {
                if (!isQuickTesting) {
                    val quick = withContext(Dispatchers.IO) { measureRealPing("1.1.1.1", 53, 1600) }
                    if (quick > 0) {
                        isOffline = false
                        liveBarPing = quick
                        if (cfPing == null) cfPing = quick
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
    val avgPingForBadge = when {
        validPings.isNotEmpty() -> validPings.average().toLong()
        else -> liveBarPing
    }
    val jitterForBadge = if (validPings.size > 1) {
        validPings.zipWithNext { a, b -> abs(b - a) }.average().toLong()
    } else 0L
    val (statusLabel, statusColor) = getStatusBadge(
        avgPing = avgPingForBadge,
        jitter = jitterForBadge,
        lossPct = lossPct,
        isOffline = isOffline,
        isAmharic = isAmharic
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                listOf(
                    NeonCyan.copy(alpha = 0.85f),
                    ElectricBlue.copy(alpha = 0.55f),
                    Color(0xFF0055FF).copy(alpha = 0.65f)
                )
            )
        ),
        colors = CardDefaults.cardColors(containerColor = CardDeepBg.copy(alpha = 0.94f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header matching Esports design
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A2E5C), Color(0xFF071B3B))
                                )
                            )
                            .border(1.4.dp, NeonCyan.copy(alpha = 0.8f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ModernIcons.Pulse,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isAmharic) "የኔትወርክ መረጋጋት" else "Network Stability",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = if (isLiveMode) {
                                if (isAmharic) "ቀጥታ ግራፍ እየለካ ነው..." else "Live monitor active..."
                            } else {
                                if (isAmharic) "ቀጥታ የDNS እና ሰርቨር መለኪያ" else "Live DNS latency monitor"
                            },
                            fontSize = 12.sp,
                            color = if (isLiveMode) NeonLime else MutedSlate
                        )
                    }
                }

                if (isLiveMode) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VividGreen.copy(alpha = 0.16f))
                            .border(1.dp, VividGreen.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(NeonLime, CircleShape)
                        )
                        Text(
                            text = liveBarPing?.let { "LIVE ${it}ms" } ?: "LIVE",
                            color = NeonLime,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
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

            // Cloudflare & Google DNS Provider Tiles (with Cloud + multicolor G + check circle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DnsProviderTile(
                    modifier = Modifier.weight(1f),
                    title = "Cloudflare",
                    host = "1.1.1.1",
                    pingMs = cfPing,
                    isOffline = isOffline,
                    isGoogle = false
                )
                DnsProviderTile(
                    modifier = Modifier.weight(1f),
                    title = "Google DNS",
                    host = "8.8.8.8",
                    pingMs = googlePing,
                    isOffline = isOffline,
                    isGoogle = true
                )
            }

            // Compact Regional Game Server Row (Europe & Middle East)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ServerMiniTile(
                    modifier = Modifier.weight(1f),
                    title = if (isAmharic) "አውሮፓ (EU)" else "Europe (EU)",
                    pingMs = euPing,
                    isOffline = isOffline
                )
                ServerMiniTile(
                    modifier = Modifier.weight(1f),
                    title = if (isAmharic) "መካከለኛ ምስራቅ" else "Middle East",
                    pingMs = mePing,
                    isOffline = isOffline
                )
            }
            // Graph + Right-Side Status Pill (matches design layout)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF061124), Color(0xFF0A1D3D))
                            )
                        )
                        .border(
                            1.dp,
                            if (isLiveMode) VividGreen.copy(alpha = 0.55f) else Color(0xFF173560),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    PingStabilityGraph(
                        history = if (pingHistory.isNotEmpty()) pingHistory else listOf(78L, 64L, 80L, 70L, 62L, 74L, 66L),
                        isPreview = pingHistory.isEmpty()
                    )
                }

                // Side Status Pill: [Signal] Stable [✓]
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.2.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = ModernIcons.Signal,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = statusLabel,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    StatusCheckDot(
                        isGood = !isOffline && (avgPingForBadge == null || avgPingForBadge <= 135) && lossPct < 10,
                        isOffline = isOffline,
                        size = 16.dp
                    )
                }
            }

            // Packet Loss, Spikes & Min/Avg/Max Strip (shown when measurements exist)
            if (totalProbes > 0) {
                val minVal = validPings.minOrNull()?.let { "${it}ms" } ?: "--"
                val avgVal = if (validPings.isNotEmpty()) "${validPings.average().toLong()}ms" else "--"
                val maxVal = validPings.maxOrNull()?.let { "${it}ms" } ?: "--"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricPill(
                        modifier = Modifier.weight(0.85f),
                        label = "Loss",
                        value = "$lossPct%",
                        color = when {
                            lossPct == 0 -> NeonLime
                            lossPct < 10 -> Color(0xFFFFD740)
                            else -> Color(0xFFFF5252)
                        }
                    )
                    MetricPill(
                        modifier = Modifier.weight(0.85f),
                        label = "Spikes",
                        value = "$spikeCount",
                        color = if (spikeCount == 0) NeonCyan else Color(0xFFFFD740)
                    )
                    MetricPill(
                        modifier = Modifier.weight(1.45f),
                        label = "Min / Avg / Max",
                        value = "$minVal / $avgVal / $maxVal",
                        color = Color(0xFFE5F1FF)
                    )
                }
            }

            // Centered subtle prompt under graph
            Text(
                text = when {
                    isOffline -> if (isAmharic) "ኢንተርኔት አልተገናኘም — ዳታ ወይም Wi-Fi አብራ" else "Offline — turn on Mobile Data or Wi-Fi"
                    isLiveMode -> if (isAmharic) "ቀጥታ እየተለካ ነው • ለማቆም Stop ንካ" else "Live monitoring active • Tap Stop to pause"
                    validPings.isNotEmpty() -> "${validPings.average().toLong()}ms avg • ${jitterForBadge}ms jitter • Loss $lossPct%"
                    else -> if (isAmharic) "መረጋጋቱን ለመፈተሽ Test Ping ወይም Live ንካ" else "Tap Test Ping or Live to check stability"
                },
                color = if (isOffline) Color(0xFFFF6E6E) else MutedSlate,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // 2-Mode Buttons: Glowing Blue [Test Ping] + Glowing Green/Red [Live / Stop]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode 1: Quick Test (Blue Esports Pill)
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (isQuickTesting) listOf(Color(0xFF154E78), Color(0xFF1A6FA8))
                                else listOf(Color(0xFF1EA7FF), Color(0xFF007BFF), Color(0xFF00B8FF))
                            )
                        )
                        .border(
                            1.2.dp,
                            NeonCyan.copy(alpha = 0.85f),
                            RoundedCornerShape(14.dp)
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
                                    onServersUpdated(null, null)
                                    isQuickTesting = false
                                    return@launch
                                }
                                isOffline = false
                                totalProbes = 0
                                failedProbes = 0
                                spikeCount = 0
                                pingHistory = emptyList()

                                val (eu, me) = withContext(Dispatchers.IO) {
                                    coroutineScope {
                                        val euJob = async { measureRealPing(SERVER_EUROPE, 443, 2400) }
                                        val meJob = async { measureRealPing(SERVER_MIDDLE_EAST, 443, 2400) }
                                        euJob.await() to meJob.await()
                                    }
                                }
                                euPing = eu
                                mePing = me
                                onServersUpdated(eu, me)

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
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (isQuickTesting) {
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isQuickTesting) {
                                if (isAmharic) "እየለካ..." else "Testing..."
                            } else {
                                if (isAmharic) "Test Ping" else "Test Ping"
                            },
                            color = if (isQuickTesting) Color.White else Color(0xFF04101C),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // Mode 2: Continuous Live Monitor (Green / Red Pill)
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isLiveMode) {
                                Brush.horizontalGradient(listOf(Color(0xFFC62828), Color(0xFFFF3D3D)))
                            } else {
                                Brush.horizontalGradient(listOf(Color(0xFF009E2A), Color(0xFF39E62E)))
                            }
                        )
                        .border(
                            1.2.dp,
                            if (isLiveMode) Color(0xFFFF8A80) else NeonLime.copy(alpha = 0.85f),
                            RoundedCornerShape(14.dp)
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (isLiveMode) {
                                if (isAmharic) "አቁም" else "Stop"
                            } else {
                                if (isAmharic) "ላይቭ" else "Live"
                            },
                            color = if (isLiveMode) Color.White else Color(0xFF04101C),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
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
        isOffline || pingMs == null -> 0.08f
        pingMs <= 55 -> 1.0f
        pingMs <= 85 -> 0.84f
        pingMs <= 125 -> 0.66f
        pingMs <= 170 -> 0.45f
        else -> 0.25f
    }
    val animatedFill by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 450),
        label = "liveNetBar"
    )
    val barBrush = when {
        isOffline || pingMs == null -> Brush.horizontalGradient(listOf(Color(0xFFD50000), Color(0xFFFF5252)))
        pingMs <= 125 -> Brush.horizontalGradient(listOf(NeonLime, VividGreen, NeonCyan))
        pingMs <= 170 -> Brush.horizontalGradient(listOf(Color(0xFFFFB300), Color(0xFFFFEA00)))
        else -> Brush.horizontalGradient(listOf(Color(0xFFD50000), Color(0xFFFF5252)))
    }
    val accentColor = when {
        isOffline || pingMs == null -> Color(0xFFFF5252)
        pingMs <= 85 -> NeonLime
        pingMs <= 125 -> NeonCyan
        pingMs <= 170 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardInnerBg.copy(alpha = 0.85f))
            .border(1.dp, ElectricBlue.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        .background(accentColor, CircleShape)
                )
                Text(
                    text = "LIVE • $transportLabel",
                    color = Color(0xFFE1EEFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = when {
                    isOffline -> if (isAmharic) "ኦፍላይን" else "Offline"
                    pingMs == null -> if (isAmharic) "በመለካት ላይ..." else "Checking..."
                    else -> "${pingMs} ms"
                },
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(Color(0xFF13294B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFill.coerceIn(0.06f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barBrush)
            )
        }
    }
}

@Composable
private fun DnsProviderTile(
    modifier: Modifier = Modifier,
    title: String,
    host: String,
    pingMs: Long?,
    isOffline: Boolean,
    isGoogle: Boolean
) {
    val subText = when {
        isOffline -> "Offline"
        pingMs != null && pingMs > 0 -> "$host • ${pingMs}ms"
        pingMs != null && pingMs < 0 -> "Failed"
        else -> host
    }
    val isGood = !isOffline && (pingMs == null || pingMs > 0)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CardInnerBg.copy(alpha = 0.92f))
            .border(1.dp, Color(0xFF1B3D6E), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isGoogle) {
            GoogleGLogo(modifier = Modifier.size(26.dp))
        } else {
            Icon(
                imageVector = ModernIcons.Cloud,
                contentDescription = null,
                tint = ElectricBlue,
                modifier = Modifier.size(26.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subText,
                color = if (isOffline || (pingMs != null && pingMs < 0)) Color(0xFFFF6E6E) else MutedSlate,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        StatusCheckDot(
            isGood = isGood,
            isOffline = isOffline || (pingMs != null && pingMs < 0),
            size = 18.dp
        )
    }
}

@Composable
private fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeW = size.width * 0.20f
        val inset = strokeW / 2f
        val arcSize = Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(inset, inset)
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 212f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 136f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 46f,
            sweepAngle = 94f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        // Blue (right) + horizontal crossbar
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -6f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(cx, cy),
            end = Offset(size.width - inset * 0.4f, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

@Composable
private fun StatusCheckDot(
    isGood: Boolean,
    isOffline: Boolean,
    size: androidx.compose.ui.unit.Dp
) {
    val bg = when {
        isOffline -> Color(0xFFFF5252)
        isGood -> Color(0xFF2FE53E)
        else -> Color(0xFFFFD740)
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        if (!isOffline) {
            Icon(
                imageVector = ModernIcons.Check,
                contentDescription = null,
                tint = Color(0xFF041418),
                modifier = Modifier.size(size * 0.68f)
            )
        }
    }
}

@Composable
private fun ServerMiniTile(
    modifier: Modifier = Modifier,
    title: String,
    pingMs: Long?,
    isOffline: Boolean
) {
    val valueText = when {
        isOffline -> "Offline"
        pingMs == null -> "--"
        pingMs < 0 -> "Failed"
        else -> "${pingMs} ms"
    }
    val valueColor = when {
        isOffline || (pingMs != null && pingMs < 0) -> Color(0xFFFF5252)
        pingMs == null -> MutedSlate
        pingMs <= 105 -> NeonLime
        pingMs <= 155 -> NeonCyan
        pingMs <= 200 -> Color(0xFFFFD740)
        else -> Color(0xFFFF5252)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF081833))
            .border(1.dp, Color(0xFF16325C), RoundedCornerShape(11.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Color(0xFFCDE0F8),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = valueText,
            color = valueColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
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
            .background(Color(0xFF081730))
            .border(1.dp, Color(0xFF16325C), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = MutedSlate, fontSize = 9.sp, fontWeight = FontWeight.Medium)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PingStabilityGraph(
    history: List<Long>,
    isPreview: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val valid = history.filter { it > 0 }
        val maxVal = (valid.maxOrNull() ?: 120L).coerceAtLeast(120L).toFloat()
        val w = size.width
        val h = size.height
        val padY = 8.dp.toPx()
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        // Subtle grid lines matching Esports graph
        val gridColor = Color(0xFF193763).copy(alpha = 0.55f)
        for (i in 1..2) {
            val y = h * i / 3f
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
        for (i in 1..4) {
            val x = w * i / 5f
            drawLine(gridColor.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
        }

        val stepX = if (history.size > 1) w / (history.size - 1) else w
        val linePath = Path()
        val validPoints = mutableListOf<Pair<Offset, Color>>()
        val lossOffsets = mutableListOf<Offset>()
        var startedLine = false
        val alphaFactor = if (isPreview) 0.55f else 1f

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
                    isPreview -> NeonCyan
                    value <= 70 -> NeonCyan
                    value <= 125 -> VividGreen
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
                    colors = listOf(NeonCyan.copy(alpha = 0.28f * alphaFactor), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = NeonCyan.copy(alpha = alphaFactor),
                style = Stroke(
                    width = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        validPoints.forEach { (pt, color) ->
            drawCircle(color = color.copy(alpha = 0.32f * alphaFactor), radius = 6.dp.toPx(), center = pt)
            drawCircle(color = color.copy(alpha = alphaFactor), radius = 3.2.dp.toPx(), center = pt)
        }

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

private fun getStatusBadge(
    avgPing: Long?,
    jitter: Long,
    lossPct: Int,
    isOffline: Boolean,
    isAmharic: Boolean
): Pair<String, Color> {
    return when {
        isOffline -> (if (isAmharic) "ኦፍላይን" else "Offline") to Color(0xFFFF5252)
        lossPct >= 15 -> (if (isAmharic) "ደካማ" else "Loss") to Color(0xFFFF5252)
        avgPing == null -> (if (isAmharic) "ዝግጁ" else "Ready") to NeonCyan
        avgPing <= 115 && jitter <= 30 && lossPct < 5 -> (if (isAmharic) "የተረጋጋ" else "Stable") to Color(0xFF2FE53E)
        avgPing <= 165 -> (if (isAmharic) "መካከለኛ" else "Fair") to Color(0xFFFFD740)
        else -> (if (isAmharic) "ላግ" else "High") to Color(0xFFFF5252)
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
