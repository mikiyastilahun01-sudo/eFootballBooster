package com.example.efootballbooster

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BoostLime = Color(0xFF8CFF00)
private val BoostGreen = Color(0xFF00E676)
private val BoostCyan = Color(0xFF00E5FF)
private val BoostBlue = Color(0xFF007BFF)
private val BoostGoldTop = Color(0xFFFFF176)
private val BoostGoldMid = Color(0xFFFFD600)
private val BoostGoldBot = Color(0xFFFF9100)

@Composable
fun BoostOverlay(
    progress: Int,
    stepText: String,
    isDone: Boolean,
    resultText: String,
    onDismiss: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (progress.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "boostArcProgress"
    )

    val displayPercent = if (isDone) 100 else progress.coerceIn(0, 100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020714), Color(0xFF041430), Color(0xFF020816))
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* block touches behind overlay */ }
    ) {
        // Matching esports neon background streaks
        BoostNeonBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Header (Icon box + eFootball Booster ET)
            Spacer(modifier = Modifier.height(10.dp))
            BoostHeaderBrand()

            // Center Circular Neon Ring with Animated Rocket + %
            BoostCircularGauge(
                progress = animatedProgress,
                percent = displayPercent,
                isDone = isDone
            )

            // Bottom Status & Done Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val activeHeading = if (isDone) "Boost Complete!" else stepText.ifBlank { "Cleaning background apps..." }
                TwoToneStatusText(text = activeHeading)

                // Secondary subtitle with neon green side lines
                Row(
                    modifier = Modifier.fillMaxWidth(0.92f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, BoostLime)
                                )
                            )
                    )
                    Text(
                        text = if (isDone) "Ready for eFootball" else "Optimizing for eFootball...",
                        color = Color(0xFFE3EEF9),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(BoostLime, Color.Transparent)
                                )
                            )
                    )
                }

                if (isDone) {
                    // Result summary pill
                    if (resultText.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(BoostGreen.copy(alpha = 0.14f))
                                .border(1.dp, BoostGreen.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = ModernIcons.ShieldCheck,
                                contentDescription = null,
                                tint = BoostLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = resultText,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Neon Done Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(BoostLime, BoostGreen, BoostCyan)
                                )
                            )
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "DONE",
                            color = Color(0xFF03101C),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun BoostHeaderBrand() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Glowing rounded square mini logo badge
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF04142B))
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(BoostCyan, BoostBlue, BoostCyan)),
                    shape = RoundedCornerShape(16.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            MiniBoltEmblem()
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = BoostLime,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("e") }
                    withStyle(
                        SpanStyle(
                            color = Color(0xFFF0F7FF),
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("Football Booster ") }
                    withStyle(
                        SpanStyle(
                            color = BoostLime,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("ET") }
                },
                style = TextStyle(
                    fontSize = 21.sp,
                    letterSpacing = (-0.4).sp,
                    shadow = Shadow(
                        color = BoostCyan.copy(alpha = 0.45f),
                        offset = Offset(0f, 2f),
                        blurRadius = 12f
                    )
                )
            )
            // Subtle glowing cyan underline
            Box(
                modifier = Modifier
                    .width(210.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, BoostCyan, Color.White.copy(alpha = 0.85f), BoostCyan, Color.Transparent)
                        )
                    )
            )
        }
    }
}

@Composable
private fun TwoToneStatusText(text: String) {
    val trimmed = text.trim()
    val firstSpace = trimmed.indexOf(' ')
    val styled = buildAnnotatedString {
        if (firstSpace > 0 && firstSpace < trimmed.lastIndex) {
            withStyle(
                SpanStyle(
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic
                )
            ) { append(trimmed.substring(0, firstSpace + 1)) }
            withStyle(
                SpanStyle(
                    color = BoostLime,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic
                )
            ) { append(trimmed.substring(firstSpace + 1)) }
        } else {
            withStyle(
                SpanStyle(
                    color = BoostLime,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic
                )
            ) { append(trimmed) }
        }
    }

    Text(
        text = styled,
        style = TextStyle(
            fontSize = 22.sp,
            shadow = Shadow(
                color = BoostLime.copy(alpha = 0.35f),
                offset = Offset(0f, 2f),
                blurRadius = 14f
            )
        ),
        textAlign = TextAlign.Center
    )
}
@Composable
private fun BoostCircularGauge(
    progress: Float,
    percent: Int,
    isDone: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rocketAnim")
    val rocketBob by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val flameScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(220, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame"
    )

    Box(
        modifier = Modifier.size(248.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val ringStroke = 11.dp.toPx()
            val inset = 16.dp.toPx()
            val arcSize = Size(w - inset * 2, h - inset * 2)
            val topLeft = Offset(inset, inset)

            // Dark glowing radial interior
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A244D).copy(alpha = 0.55f),
                        Color(0xFF041024).copy(alpha = 0.82f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.50f
                ),
                radius = w * 0.50f,
                center = Offset(cx, cy)
            )

            // Outer glowing blue-cyan track ring
            drawArc(
                color = BoostCyan.copy(alpha = 0.24f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke * 2.1f)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(BoostCyan, BoostBlue, Color(0xFF0A4DA2), BoostCyan, BoostCyan)
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
            )

            // Active Neon Lime-Green Progress Arc (glow + sharp core)
            val sweep = (progress * 360f).coerceIn(12f, 360f)
            drawArc(
                color = BoostLime.copy(alpha = 0.34f),
                startAngle = -90f,
                sweepAngle = -sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke * 2.2f, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFB2FF59), BoostLime, BoostGreen)
                ),
                startAngle = -90f,
                sweepAngle = -sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = ringStroke + 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Inside the Ring: Rocket + Bold Italic Percentage
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.offset(y = (-4).dp)
        ) {
            RocketVectorCanvas(
                bobPx = if (isDone) 0f else rocketBob,
                flameScale = if (isDone) 1.0f else flameScale
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$percent%",
                style = TextStyle(
                    color = if (isDone) BoostLime else Color(0xFFF2F8FF),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = (-1).sp,
                    shadow = Shadow(
                        color = (if (isDone) BoostLime else BoostCyan).copy(alpha = 0.55f),
                        offset = Offset(0f, 3f),
                        blurRadius = 18f
                    )
                )
            )
        }
    }
}

@Composable
private fun RocketVectorCanvas(bobPx: Float, flameScale: Float) {
    Canvas(modifier = Modifier.size(106.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        translate(left = bobPx * 0.7f, top = -bobPx * 0.7f) {
            rotate(degrees = 45f, pivot = Offset(cx, cy)) {
                // Speed lines trailing behind rocket
                val streakColor = BoostCyan.copy(alpha = 0.25f)
                drawLine(
                    brush = Brush.verticalGradient(listOf(streakColor, Color.Transparent)),
                    start = Offset(cx - w * 0.16f, cy + h * 0.18f),
                    end = Offset(cx - w * 0.16f, cy + h * 0.52f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    brush = Brush.verticalGradient(listOf(BoostLime.copy(alpha = 0.25f), Color.Transparent)),
                    start = Offset(cx + w * 0.16f, cy + h * 0.18f),
                    end = Offset(cx + w * 0.16f, cy + h * 0.50f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Animated exhaust flame
                val flameLen = h * 0.26f * flameScale
                val outerFlame = Path().apply {
                    moveTo(cx - w * 0.08f, cy + h * 0.20f)
                    quadraticTo(cx, cy + h * 0.24f + flameLen, cx + w * 0.08f, cy + h * 0.20f)
                    close()
                }
                drawPath(
                    path = outerFlame,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFFF6D00), Color(0xFFFFAB00), Color(0xFFFFD600))
                    )
                )
                val innerFlame = Path().apply {
                    moveTo(cx - w * 0.045f, cy + h * 0.20f)
                    quadraticTo(cx, cy + h * 0.20f + flameLen * 0.68f, cx + w * 0.045f, cy + h * 0.20f)
                    close()
                }
                drawPath(path = innerFlame, color = Color(0xFFFFF59D))

                // Left & Right metallic blue fins
                val leftFin = Path().apply {
                    moveTo(cx - w * 0.13f, cy + h * 0.04f)
                    lineTo(cx - w * 0.26f, cy + h * 0.21f)
                    lineTo(cx - w * 0.12f, cy + h * 0.18f)
                    close()
                }
                val rightFin = Path().apply {
                    moveTo(cx + w * 0.13f, cy + h * 0.04f)
                    lineTo(cx + w * 0.26f, cy + h * 0.21f)
                    lineTo(cx + w * 0.12f, cy + h * 0.18f)
                    close()
                }
                val finBrush = Brush.verticalGradient(listOf(Color(0xFF4FC3F7), Color(0xFF1565C0)))
                drawPath(path = leftFin, brush = finBrush)
                drawPath(path = rightFin, brush = finBrush)

                // Rocket main white body
                val bodyPath = Path().apply {
                    moveTo(cx, cy - h * 0.34f)
                    cubicTo(
                        cx + w * 0.20f, cy - h * 0.14f,
                        cx + w * 0.18f, cy + h * 0.10f,
                        cx + w * 0.09f, cy + h * 0.20f
                    )
                    lineTo(cx - w * 0.09f, cy + h * 0.20f)
                    cubicTo(
                        cx - w * 0.18f, cy + h * 0.10f,
                        cx - w * 0.20f, cy - h * 0.14f,
                        cx, cy - h * 0.34f
                    )
                    close()
                }
                drawPath(
                    path = bodyPath,
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFE3EEF9), Color(0xFFB0C4D8))
                    )
                )

                // Red nose cone
                val nosePath = Path().apply {
                    moveTo(cx, cy - h * 0.34f)
                    quadraticTo(cx + w * 0.10f, cy - h * 0.22f, cx + w * 0.115f, cy - h * 0.15f)
                    quadraticTo(cx, cy - h * 0.12f, cx - w * 0.115f, cy - h * 0.15f)
                    quadraticTo(cx - w * 0.10f, cy - h * 0.22f, cx, cy - h * 0.34f)
                    close()
                }
                drawPath(
                    path = nosePath,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFF5252), Color(0xFFD50000)))
                )

                // Red center tail fin / collar
                val centerFin = Path().apply {
                    moveTo(cx - w * 0.03f, cy + h * 0.08f)
                    lineTo(cx + w * 0.03f, cy + h * 0.08f)
                    lineTo(cx + w * 0.04f, cy + h * 0.23f)
                    lineTo(cx - w * 0.04f, cy + h * 0.23f)
                    close()
                }
                drawPath(path = centerFin, color = Color(0xFFFF1744))

                // Blue circular porthole window
                val winCenter = Offset(cx, cy - h * 0.02f)
                drawCircle(color = Color(0xFF90A4AE), radius = w * 0.082f, center = winCenter)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF40C4FF), Color(0xFF0D47A1)),
                        center = Offset(winCenter.x - 2f, winCenter.y - 2f),
                        radius = w * 0.07f
                    ),
                    radius = w * 0.064f,
                    center = winCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.75f),
                    radius = w * 0.018f,
                    center = Offset(winCenter.x - w * 0.02f, winCenter.y - w * 0.02f)
                )
            }
        }
    }
}

@Composable
private fun MiniBoltEmblem() {
    Canvas(modifier = Modifier.size(42.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val inset = 4.dp.toPx()
        val arcSize = Size(w - inset * 2, h - inset * 2)
        val topLeft = Offset(inset, inset)

        rotate(degrees = -20f, pivot = Offset(cx, cy)) {
            drawArc(
                color = BoostLime,
                startAngle = 115f,
                sweepAngle = 155f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = BoostCyan,
                startAngle = -65f,
                sweepAngle = 175f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        val boltPath = Path().apply {
            moveTo(cx + w * 0.10f, cy - h * 0.30f)
            lineTo(cx - w * 0.16f, cy + h * 0.03f)
            lineTo(cx - w * 0.01f, cy + h * 0.03f)
            lineTo(cx - w * 0.10f, cy + h * 0.30f)
            lineTo(cx + w * 0.16f, cy - h * 0.03f)
            lineTo(cx + w * 0.01f, cy - h * 0.03f)
            close()
        }
        drawPath(
            path = boltPath,
            brush = Brush.verticalGradient(listOf(BoostGoldTop, BoostGoldMid, BoostGoldBot))
        )
    }
}

@Composable
private fun BoostNeonBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        fun drawNeonStreak(
            start: Offset,
            end: Offset,
            color: Color,
            coreWidth: Float,
            glowWidth: Float
        ) {
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, color.copy(alpha = 0.22f), color.copy(alpha = 0.34f), Color.Transparent),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = glowWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, color, Color.White.copy(alpha = 0.82f), color, Color.Transparent),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = coreWidth,
                cap = StrokeCap.Round
            )
        }

        // Top-left & Top-right streaks
        drawNeonStreak(Offset(-w * 0.10f, h * 0.15f), Offset(w * 0.42f, -h * 0.03f), BoostCyan, 5.dp.toPx(), 24.dp.toPx())
        drawNeonStreak(Offset(-w * 0.06f, h * 0.22f), Offset(w * 0.35f, h * 0.04f), BoostLime, 6.dp.toPx(), 26.dp.toPx())
        drawNeonStreak(Offset(w * 0.58f, h * 0.24f), Offset(w * 1.12f, h * 0.04f), BoostCyan, 5.dp.toPx(), 24.dp.toPx())
        drawNeonStreak(Offset(w * 0.64f, h * 0.38f), Offset(w * 1.12f, h * 0.18f), BoostBlue, 3.dp.toPx(), 16.dp.toPx())

        // Bottom-left & Bottom-right streaks
        drawNeonStreak(Offset(-w * 0.10f, h * 0.88f), Offset(w * 0.38f, h * 0.66f), BoostBlue, 4.dp.toPx(), 20.dp.toPx())
        drawNeonStreak(Offset(-w * 0.05f, h * 1.02f), Offset(w * 0.50f, h * 0.77f), BoostCyan, 5.dp.toPx(), 24.dp.toPx())
        drawNeonStreak(Offset(w * 0.46f, h * 1.04f), Offset(w * 1.12f, h * 0.74f), BoostLime, 6.dp.toPx(), 28.dp.toPx())
        drawNeonStreak(Offset(w * 0.56f, h * 0.90f), Offset(w * 1.12f, h * 0.62f), BoostCyan, 4.dp.toPx(), 20.dp.toPx())

        // Subtle geometric circuit lines
        val circuitTop = Path().apply {
            moveTo(w * 0.45f, h * 0.18f)
            lineTo(w * 0.74f, h * 0.09f)
            lineTo(w * 0.92f, h * 0.09f)
            lineTo(w, h * 0.04f)
        }
        drawPath(path = circuitTop, color = BoostBlue.copy(alpha = 0.28f), style = Stroke(width = 1.4.dp.toPx()))

        val circuitBottom = Path().apply {
            moveTo(0f, h * 0.92f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.76f, h * 0.72f)
            lineTo(w, h * 0.72f)
        }
        drawPath(path = circuitBottom, color = BoostCyan.copy(alpha = 0.24f), style = Stroke(width = 1.4.dp.toPx()))
    }
}
