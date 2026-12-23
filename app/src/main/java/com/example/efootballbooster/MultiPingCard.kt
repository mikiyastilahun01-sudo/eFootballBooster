package com.example.efootballbooster

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class ServerPingResult(
    val name: String,
    val ip: String,
    val pingMs: Int?
)

@Composable
fun MultiPingCard(strings: AppStrings) {
    val scope = rememberCoroutineScope()
    var isTesting by remember { mutableStateOf(false) }
    var results by remember {
        mutableStateOf(
            listOf(
                ServerPingResult("Cloudflare", "1.1.1.1", null),
                ServerPingResult("Google DNS", "8.8.8.8", null),
                ServerPingResult("Quad9", "9.9.9.9", null)
            )
        )
    }

    val bestServer = results.filter { it.pingMs != null && it.pingMs < 999 }
        .minByOrNull { it.pingMs!! }

    val statusText = when {
        isTesting -> strings.testingPing
        bestServer == null -> "--"
        bestServer.pingMs!! <= 80 -> "Best: ${bestServer.name} (${bestServer.pingMs} ms)"
        bestServer.pingMs <= 130 -> "Moderate (${bestServer.pingMs} ms)"
        else -> "High Lag (${bestServer.pingMs} ms)"
    }

    val statusColor = when {
        bestServer == null -> Color.Gray
        bestServer.pingMs!! <= 80 -> Color(0xFF00E676)
        bestServer.pingMs <= 130 -> Color(0xFFFFD600)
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
                    text = strings.networkStability,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                results.forEach { server ->
                    val isBest = bestServer?.ip == server.ip && server.pingMs != null
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isBest) Color(0xFF00E676).copy(alpha = 0.15f)
                                else Color(0xFF13263A)
                            )
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = server.name,
                            color = if (isBest) Color(0xFF00E676) else Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                server.pingMs == null -> "-- ms"
                                server.pingMs >= 999 -> "Err"
                                else -> "${server.pingMs} ms"
                            },
                            color = if (isBest) Color(0xFF00E676) else Color(0xFF00D2FF),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = {
                    if (!isTesting) {
                        isTesting = true
                        scope.launch {
                            val updated = withContext(Dispatchers.IO) {
                                results.map { server ->
                                    val ms = measureServerPing(server.ip)
                                    server.copy(pingMs = ms)
                                }
                            }
                            results = updated
                            isTesting = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B4D8))
            ) {
                Text(
                    text = if (isTesting) strings.testingPing else strings.testPing,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun measureServerPing(ip: String): Int {
    val samples = mutableListOf<Int>()
    repeat(3) {
        try {
            val start = System.currentTimeMillis()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, 53), 1200)
            }
            samples.add((System.currentTimeMillis() - start).toInt())
        } catch (_: Exception) {}
    }
    return if (samples.isNotEmpty()) samples.average().toInt() else 999
}
