package com.example.efootballbooster

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SplashLime = Color(0xFF8CFF00)
private val SplashGreen = Color(0xFF64DD17)
private val SplashCyan = Color(0xFF00E5FF)
private val SplashBlue = Color(0xFF007BFF)
private val SplashGoldTop = Color(0xFFFFF176)
private val SplashGoldMid = Color(0xFFFFD600)
private val SplashGoldBot = Color(0xFFFF9100)

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val progress = remember { Animatable(0.06f) }
    val entranceAlpha = remember { Animatable(0f) }
    val entranceScale = remember { Animatable(0.88f) }

    val statusText = remember(progress.value) {
        when {
            progress.value < 0.72f -> "Checking Network & RAM..."
            progress.value < 0.96f -> "Optimizing Boost Engine..."
            else -> "Ready to Play!"
        }
    }

    LaunchedEffect(Unit) {
        entranceAlpha.animateTo(1f, animationSpec = tween(420))
    }
    LaunchedEffect(Unit) {
        entranceScale.animateTo(
            1f,
            animationSpec = tween(550, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 0.68f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
        delay(220)
        progress.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
        delay(200)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020714), Color(0xFF041430), Color(0xFF020816))
                )
            )
    ) {
        // Dynamic diagonal neon gaming streaks & tech lines
        SplashNeonBackground()

        // Center content stack
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .alpha(entranceAlpha.value)
                .scale(entranceScale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing dual-ring + golden bolt logo
            SplashLogoEmblem()

            Spacer(modifier = Modifier.height(16.dp))

            // Esports bold italic title: eFootball / Booster ET
            val titleShadow = Shadow(
                color = Color(0xFF00B0FF).copy(alpha = 0.55f),
                offset = Offset(0f, 3f),
                blurRadius = 18f
            )
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = SplashLime,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("e") }
                    withStyle(
                        SpanStyle(
                            color = Color(0xFFEAF4FF),
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("Football") }
                },
                style = TextStyle(
                    fontSize = 42.sp,
                    letterSpacing = (-0.8).sp,
                    shadow = titleShadow
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = Color(0xFFEAF4FF),
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("Booster ") }
                    withStyle(
                        SpanStyle(
                            color = SplashLime,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic
                        )
                    ) { append("ET") }
                },
                style = TextStyle(
                    fontSize = 40.sp,
                    letterSpacing = (-0.8).sp,
                    shadow = titleShadow
                ),
                modifier = Modifier.offset(y = (-8).dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tagline row: ---- Max Performance • Lag Free ----
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SplashBlue.copy(alpha = 0.35f), SplashCyan)
                            )
                        )
                )
                Text(
                    text = "Max Performance",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(SplashLime, CircleShape)
                )
                Text(
                    text = "Lag Free",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SplashCyan, SplashBlue.copy(alpha = 0.35f))
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Neon Lime Progress Bar
            NeonSplashProgressBar(progress = progress.value)

            Spacer(modifier = Modifier.height(22.dp))

            // Rotating multi-color dot spinner
            NeonDotSpinner()

            Spacer(modifier = Modifier.height(14.dp))

            // Status label
            Text(
                text = statusText,
                color = Color(0xFFE3EEF9),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp
            )
        }
    }
}
@Composable
private fun SplashLogoEmblem() {
    val infiniteTransition = rememberInfiniteTransition(label = "logoPulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseVal"
    )

    Box(
        modifier = Modifier
            .size(152.dp)
            .scale(pulse),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Ambient radial glow behind emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SplashCyan.copy(alpha = 0.28f),
                        SplashBlue.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = w * 0.56f
                ),
                radius = w * 0.56f,
                center = Offset(cx, cy)
            )

            // Tilted dual-swoosh neon rings (Lime left/top + Cyan right/bottom)
            rotate(degrees = -22f, pivot = Offset(cx, cy)) {
                val ovalW = w * 0.80f
                val ovalH = h * 0.72f
                val topLeft = Offset((w - ovalW) / 2f, (h - ovalH) / 2f)
                val arcSize = Size(ovalW, ovalH)

                // Green arc outer glow + core
                drawArc(
                    color = SplashLime.copy(alpha = 0.28f),
                    startAngle = 112f,
                    sweepAngle = 165f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(SplashGreen, SplashLime, Color(0xFFB2FF59), SplashLime)
                    ),
                    startAngle = 116f,
                    sweepAngle = 158f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Cyan arc outer glow + core
                val outerTopLeft = Offset(topLeft.x - 4.dp.toPx(), topLeft.y - 3.dp.toPx())
                val outerSize = Size(ovalW + 8.dp.toPx(), ovalH + 6.dp.toPx())
                drawArc(
                    color = SplashCyan.copy(alpha = 0.30f),
                    startAngle = -68f,
                    sweepAngle = 195f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(SplashCyan, SplashBlue, SplashCyan)
                    ),
                    startAngle = -64f,
                    sweepAngle = 188f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Sharp golden lightning bolt in the center
            val boltPath = Path().apply {
                moveTo(cx + w * 0.12f, cy - h * 0.32f)
                lineTo(cx - w * 0.18f, cy + h * 0.03f)
                lineTo(cx - w * 0.01f, cy + h * 0.03f)
                lineTo(cx - w * 0.13f, cy + h * 0.32f)
                lineTo(cx + w * 0.18f, cy - h * 0.04f)
                lineTo(cx + w * 0.02f, cy - h * 0.04f)
                close()
            }

            // Soft golden halo behind bolt
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(SplashGoldMid.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.32f
                ),
                radius = w * 0.32f,
                center = Offset(cx, cy)
            )
            drawPath(
                path = boltPath,
                brush = Brush.verticalGradient(
                    colors = listOf(SplashGoldTop, SplashGoldMid, SplashGoldBot),
                    startY = cy - h * 0.32f,
                    endY = cy + h * 0.32f
                )
            )
        }
    }
}

@Composable
private fun NeonSplashProgressBar(progress: Float) {
    val clamped = progress.coerceIn(0.05f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .height(20.dp)
            .clip(CircleShape)
            .background(Color(0xFF061A38).copy(alpha = 0.92f))
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    listOf(SplashCyan.copy(alpha = 0.7f), SplashBlue, SplashCyan.copy(alpha = 0.8f))
                ),
                shape = CircleShape
            )
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF9EFF00), SplashLime, SplashGreen)
                    )
                )
        ) {
            // Subtle glossy top highlight
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.42f)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.32f))
            )
        }
    }
}

@Composable
private fun NeonDotSpinner() {
    val infiniteTransition = rememberInfiniteTransition(label = "dotSpinner")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )

    val dotColors = listOf(
        SplashLime,
        Color(0xFF76FF03),
        Color(0xFF00E676),
        SplashCyan,
        Color(0xFF00B0FF),
        SplashBlue,
        Color(0xFF1565C0),
        Color(0xFF3949AB)
    )

    Canvas(modifier = Modifier.size(44.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val ringRadius = 15.dp.toPx()
        val dotRadius = 3.2.dp.toPx()

        rotate(degrees = rotation, pivot = center) {
            dotColors.forEachIndexed { index, color ->
                val angleRad = (index * (360.0 / dotColors.size) - 90.0) * (PI / 180.0)
                val x = center.x + (ringRadius * cos(angleRad)).toFloat()
                val y = center.y + (ringRadius * sin(angleRad)).toFloat()

                drawCircle(
                    color = color.copy(alpha = 0.28f),
                    radius = dotRadius * 1.65f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = color,
                    radius = dotRadius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
private fun SplashNeonBackground() {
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
                    listOf(Color.Transparent, color.copy(alpha = 0.22f), color.copy(alpha = 0.35f), Color.Transparent),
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
                    listOf(Color.Transparent, color, Color.White.copy(alpha = 0.85f), color, Color.Transparent),
                    start = start,
                    end = end
                ),
                start = start,
                end = end,
                strokeWidth = coreWidth,
                cap = StrokeCap.Round
            )
        }

        // Top-left glowing diagonal streaks
        drawNeonStreak(Offset(-w * 0.1f, h * 0.16f), Offset(w * 0.42f, -h * 0.03f), SplashCyan, 5.dp.toPx(), 24.dp.toPx())
        drawNeonStreak(Offset(-w * 0.05f, h * 0.24f), Offset(w * 0.36f, h * 0.05f), SplashLime, 6.dp.toPx(), 28.dp.toPx())
        drawNeonStreak(Offset(-w * 0.1f, h * 0.32f), Offset(w * 0.28f, h * 0.15f), SplashBlue, 3.dp.toPx(), 16.dp.toPx())

        // Top-right glowing diagonal streaks
        drawNeonStreak(Offset(w * 0.62f, h * 0.26f), Offset(w * 1.12f, h * 0.02f), SplashLime, 5.dp.toPx(), 24.dp.toPx())
        drawNeonStreak(Offset(w * 0.56f, h * 0.34f), Offset(w * 1.10f, h * 0.10f), SplashCyan, 6.dp.toPx(), 28.dp.toPx())
        drawNeonStreak(Offset(w * 0.70f, h * 0.42f), Offset(w * 1.12f, h * 0.22f), SplashBlue, 2.5.dp.toPx(), 14.dp.toPx())

        // Bottom-left glowing diagonal streaks
        drawNeonStreak(Offset(-w * 0.12f, h * 0.88f), Offset(w * 0.36f, h * 0.65f), SplashBlue, 4.dp.toPx(), 22.dp.toPx())
        drawNeonStreak(Offset(-w * 0.06f, h * 1.02f), Offset(w * 0.52f, h * 0.76f), SplashCyan, 5.dp.toPx(), 24.dp.toPx())

        // Bottom-right glowing diagonal streaks
        drawNeonStreak(Offset(w * 0.48f, h * 1.05f), Offset(w * 1.12f, h * 0.76f), SplashLime, 6.dp.toPx(), 28.dp.toPx())
        drawNeonStreak(Offset(w * 0.56f, h * 0.92f), Offset(w * 1.12f, h * 0.64f), SplashCyan, 4.dp.toPx(), 20.dp.toPx())

        // Subtle geometric esports circuit lines
        val techPathTop = Path().apply {
            moveTo(0f, h * 0.11f)
            lineTo(w * 0.72f, h * 0.11f)
            lineTo(w * 0.86f, h * 0.04f)
            lineTo(w, h * 0.04f)
        }
        drawPath(
            path = techPathTop,
            color = SplashBlue.copy(alpha = 0.26f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        val techPathBottom = Path().apply {
            moveTo(0f, h * 0.94f)
            lineTo(w * 0.22f, h * 0.85f)
            lineTo(w * 0.52f, h * 0.85f)
            lineTo(w * 0.76f, h * 0.74f)
            lineTo(w, h * 0.74f)
        }
        drawPath(
            path = techPathBottom,
            color = SplashCyan.copy(alpha = 0.24f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Subtle dark center vignette so logo & text stay super legible
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF030B1A).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w / 2f, h * 0.48f),
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = Offset(w / 2f, h * 0.48f)
        )
    }
}
