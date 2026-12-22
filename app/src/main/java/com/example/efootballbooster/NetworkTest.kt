package com.example.efootballbooster

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.efootballbooster.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

private const val SERVER = "1.1.1.1"
private const val PING_COUNT = 5
private val Amber = Color(0xFFF59E0B)

// Sends ONE ping. Returns the time in ms, or null if the packet was lost.
// Dispatchers.IO runs this in the background so the screen never freezes.
private suspend fun pingOnce(): Float? = withContext(Dispatchers.IO) {
    try {
        // -c 1 = one packet, -W 2 = wait at most 2 seconds
        val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", SERVER)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        process.waitFor()
        // A reply line looks like: "... time=48.3 ms"
        Regex("time=([0-9.]+)").find(output)?.groupValues?.get(1)?.toFloatOrNull()
    } catch (e: java.io.IOException) {
        null
    }
}

@Composable
fun NetworkTestCard() {
    val scope = rememberCoroutineScope()
    // One entry per ping sent; null means lost
    var samples by remember { mutableStateOf(listOf<Float?>()) }
    var running by remember { mutableStateOf(false) }

    val replies = samples.filterNotNull()
    val ping = if (replies.isEmpty()) null else replies.average().toFloat()
    // Jitter = average change between one reply and the next
    val jitter = if (replies.size < 2) null
    else replies.zipWithNext { a, b -> abs(b - a) }.average().toFloat()
    val loss = if (samples.isEmpty()) 0
    else (samples.size - replies.size) * 100 / samples.size

    val progress by animateFloatAsState(samples.size / PING_COUNT.toFloat(), label = "progress")

    Card(
        Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MidnightBlue)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Network Stability", fontSize = 18.sp, fontWeight = FontWeight.Bold)

            if (samples.isNotEmpty() || running) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
                Result("Ping", ping?.let { "${it.roundToInt()} ms" } ?: "--")
                Result("Jitter", jitter?.let { "${it.roundToInt()} ms" } ?: "--")
                Result("Packet loss", "$loss%")
            }

            // Show the verdict only when all pings are finished
            if (!running && samples.size == PING_COUNT) {
                val (text, color) = when {
                    ping == null -> "UNSTABLE: No replies from server" to AlertRed
                    loss > 0 || ping > 100f -> "UNSTABLE: High Lag Risk" to AlertRed
                    ping >= 60f -> "MODERATE: Playable, slight delay possible" to Amber
                    else -> "STABLE: Ready for eFootball" to NeonGreen
                }
                Text(text, color = color, fontWeight = FontWeight.Black)
            }

            Button(
                onClick = {
                    running = true
                    samples = emptyList()
                    scope.launch {
                        repeat(PING_COUNT) {
                            samples = samples + pingOnce() // UI updates after each ping
                            delay(300)
                        }
                        running = false
                    }
                },
                enabled = !running,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (running) "Testing ${samples.size}/$PING_COUNT…"
                    else "Test Network Stability"
                )
            }
        }
    }
}

@Composable
private fun Result(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = TextSecondary)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
