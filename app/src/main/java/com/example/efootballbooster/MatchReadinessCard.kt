package com.example.efootballbooster

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class ReadinessResult(
    val score: Int,
    val badge: String,
    val hint: String,
    val accent: Color
)

@Composable
fun MatchReadinessCard(
    livePingMs: Long?,
    packetLossPct: Int,
    isOffline: Boolean,
    tempC: Float?,
    availableRamGb: Float,
    freeStorageGb: Float,
    selectedMode: String,
    isAmharic: Boolean
) {
    val result = calculateReadiness(
        livePingMs = livePingMs,
        packetLossPct = packetLossPct,
        isOffline = isOffline,
        tempC = tempC,
        availableRamGb = availableRamGb,
        freeStorageGb = freeStorageGb,
        selectedMode = selectedMode,
        isAmharic = isAmharic
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (result.score / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "readinessRing"
    )

    val hotLimit = if (selectedMode == "Cool Mode") 38f else 40f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    result.accent.copy(alpha = 0.55f),
                    Color(0xFF1A314A).copy(alpha = 0.6f),
                    Color(0xFF00E5FF).copy(alpha = 0.25f)
                )
            )
        ),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1624).copy(alpha = 0.94f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Neon Score Gauge
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 7.dp.toPx()
                        val inset = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)

                        drawArc(
                            color = Color(0xFF17283A),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(result.accent.copy(alpha = 0.6f), result.accent, result.accent)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${result.score}%",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (isAmharic) "ውጤት" else "SCORE",
                            color = Color(0xFF7D95AE),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Title, Verdict Badge & Bottleneck Advice
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ModernIcons.ShieldCheck,
                            contentDescription = null,
                            tint = result.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isAmharic) "የጨዋታ ዝግጁነት" else "Match Readiness",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(result.accent.copy(alpha = 0.14f))
                            .border(1.dp, result.accent.copy(alpha = 0.4f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(result.accent, CircleShape)
                        )
                        Text(
                            text = result.badge,
                            color = result.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Text(
                        text = result.hint,
                        color = Color(0xFFB7CAE0),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            // 4 Live Factor Mini-Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReadinessMiniChip(
                    modifier = Modifier.weight(1f),
                    label = "Ping",
                    value = when {
                        isOffline -> "Off"
                        livePingMs == null -> "--"
                        else -> "${livePingMs}ms"
                    },
                    color = when {
                        isOffline || (livePingMs != null && livePingMs > 165) -> Color(0xFFFF5252)
                        livePingMs == null -> Color(0xFF7D95AE)
                        livePingMs <= 85 -> Color(0xFF00E676)
                        else -> Color(0xFFFFD740)
                    }
                )
                ReadinessMiniChip(
                    modifier = Modifier.weight(1f),
                    label = if (isAmharic) "ሙቀት" else "Temp",
                    value = tempC?.let { "%.0f°C".format(it) } ?: "--",
                    color = when {
                        tempC == null -> Color(0xFF7D95AE)
                        tempC >= hotLimit -> Color(0xFFFF5252)
                        tempC >= hotLimit - 3f -> Color(0xFFFFD740)
                        else -> Color(0xFF00E676)
                    }
                )
                ReadinessMiniChip(
                    modifier = Modifier.weight(1f),
                    label = "RAM",
                    value = "%.1fG".format(availableRamGb),
                    color = when {
                        availableRamGb >= 1.8f -> Color(0xFF00E676)
                        availableRamGb >= 1.0f -> Color(0xFFFFD740)
                        else -> Color(0xFFFF5252)
                    }
                )
                ReadinessMiniChip(
                    modifier = Modifier.weight(1f),
                    label = if (isAmharic) "ቦታ" else "Free",
                    value = "%.1fG".format(freeStorageGb),
                    color = when {
                        freeStorageGb >= 5.0f -> Color(0xFF00E676)
                        freeStorageGb >= 3.0f -> Color(0xFFFFD740)
                        else -> Color(0xFFFF5252)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReadinessMiniChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0E1D2E))
            .border(1.dp, Color(0xFF1B3148), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = Color(0xFF7D95AE), fontSize = 9.sp, fontWeight = FontWeight.Medium)
        Text(value, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun calculateReadiness(
    livePingMs: Long?,
    packetLossPct: Int,
    isOffline: Boolean,
    tempC: Float?,
    availableRamGb: Float,
    freeStorageGb: Float,
    selectedMode: String,
    isAmharic: Boolean
): ReadinessResult {
    // 1. Network Score (max 40)
    val netScore = when {
        isOffline -> 0
        livePingMs == null -> 26
        packetLossPct >= 15 -> 8
        livePingMs <= 70 && packetLossPct == 0 -> 40
        livePingMs <= 115 && packetLossPct < 5 -> 33
        livePingMs <= 165 -> 22
        else -> 10
    }

    // 2. Thermal Score (max 25)
    val hotLimit = if (selectedMode == "Cool Mode") 38f else 40f
    val tempScore = when {
        tempC == null -> 20
        tempC < hotLimit - 4f -> 25
        tempC < hotLimit -> 19
        tempC < hotLimit + 3f -> 10
        else -> 3
    }

    // 3. RAM Score (max 20)
    val ramScore = when {
        availableRamGb >= 2.2f -> 20
        availableRamGb >= 1.5f -> 16
        availableRamGb >= 1.0f -> 11
        else -> 5
    }

    // 4. Storage Score (max 15)
    val storageScore = when {
        freeStorageGb >= 6.0f -> 15
        freeStorageGb >= 3.0f -> 11
        freeStorageGb >= 1.5f -> 6
        else -> 2
    }

    val rawTotal = (netScore + tempScore + ramScore + storageScore).coerceIn(0, 100)
    val finalScore = if (isOffline) rawTotal.coerceAtMost(45) else rawTotal

    // Identify primary bottleneck for clear 1-line advice
    val hint = when {
        isOffline -> if (isAmharic) "ኢንተርኔት ጠፍቷል — ዳታ ወይም Wi-Fi አብራ" else "You are offline — turn on 4G or Wi-Fi"
        packetLossPct >= 15 -> if (isAmharic) "ፓኬት እየጠፋ ነው — 4G/Wi-Fi ወይም ቦታ ቀይር" else "High packet loss — switch 4G or Wi-Fi"
        tempC != null && tempC >= hotLimit -> if (isAmharic) "ስልኩ ግሏል — ትንሽ አቀዝቅዘውና ተጫወት" else "Phone is hot — cool down before playing"
        livePingMs != null && livePingMs > 165 -> if (isAmharic) "ፒንግ ከፍተኛ ነው — 4G/LTE Only ሞክር" else "High ping — try switching to 4G/LTE Only"
        freeStorageGb < 3.0f -> if (isAmharic) "ነጻ Storage ቀንሷል — ቢያንስ 3GB አጽዳ" else "Low storage — free up at least 3GB"
        availableRamGb < 1.0f -> if (isAmharic) "ነጻ RAM አንሷል — ከመግባትህ በፊት BOOST ንካ" else "Low RAM — tap BOOST before launching"
        finalScore >= 82 -> if (isAmharic) "ሁሉም ነገር ምርጥ ነው — ኦንላይን ጨዋታ ጀምር!" else "All systems optimal — ready for online match!"
        else -> if (isAmharic) "ለጨዋታ ጥሩ ነው — BOOST ነክተህ መግባት ትችላለህ" else "Good to play — tap BOOST for extra smoothness"
    }

    return when {
        finalScore >= 82 -> ReadinessResult(
            score = finalScore,
            badge = if (isAmharic) "ዝግጁ • READY" else "READY TO PLAY",
            hint = hint,
            accent = Color(0xFF00E676)
        )
        finalScore >= 65 -> ReadinessResult(
            score = finalScore,
            badge = if (isAmharic) "ጥሩ • GOOD" else "GOOD",
            hint = hint,
            accent = Color(0xFF00E5FF)
        )
        finalScore >= 46 -> ReadinessResult(
            score = finalScore,
            badge = if (isAmharic) "ጥንቃቄ • CAUTION" else "CAUTION",
            hint = hint,
            accent = Color(0xFFFFD740)
        )
        else -> ReadinessResult(
            score = finalScore,
            badge = if (isAmharic) "የላግ ስጋት • LAG RISK" else "LAG RISK",
            hint = hint,
            accent = Color(0xFFFF5252)
        )
    }
}
