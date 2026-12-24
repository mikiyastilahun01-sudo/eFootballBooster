package com.example.efootballbooster

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom 2026 Esports vector icon set.
 * Zero extra Gradle dependencies (keeps APK small and builds fast).
 */
object ModernIcons {

    val Bolt: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bolt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(13f, 2f)
                lineTo(4f, 14f)
                lineTo(11.5f, 14f)
                lineTo(10.5f, 22f)
                lineTo(20f, 10f)
                lineTo(12.5f, 10f)
                close()
            }
        }.build()
    }

    val Play: ImageVector by lazy {
        ImageVector.Builder(
            name = "Play",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.4f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7.5f, 18.5f)
                close()
            }
        }.build()
    }

    val MoreVert: ImageVector by lazy {
        ImageVector.Builder(
            name = "MoreVert",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                circle(12f, 5.5f, 1.75f)
                circle(12f, 12f, 1.75f)
                circle(12f, 18.5f, 1.75f)
            }
        }.build()
    }

    val Home: ImageVector by lazy {
        strokeIcon("Home") {
            moveTo(3.5f, 11.2f)
            lineTo(12f, 3.8f)
            lineTo(20.5f, 11.2f)
            moveTo(6f, 9.8f)
            lineTo(6f, 19.8f)
            lineTo(18f, 19.8f)
            lineTo(18f, 9.8f)
            moveTo(10f, 19.8f)
            lineTo(10f, 14.5f)
            lineTo(14f, 14.5f)
            lineTo(14f, 19.8f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            circle(12f, 12f, 3f)
            circle(12f, 12f, 6.6f)
            moveTo(12f, 5.4f); lineTo(12f, 2.8f)
            moveTo(12f, 18.6f); lineTo(12f, 21.2f)
            moveTo(5.4f, 12f); lineTo(2.8f, 12f)
            moveTo(18.6f, 12f); lineTo(21.2f, 12f)
            moveTo(16.7f, 7.3f); lineTo(18.5f, 5.5f)
            moveTo(7.3f, 16.7f); lineTo(5.5f, 18.5f)
            moveTo(7.3f, 7.3f); lineTo(5.5f, 5.5f)
            moveTo(16.7f, 16.7f); lineTo(18.5f, 18.5f)
        }
    }

    val Heart: ImageVector by lazy {
        strokeIcon("Heart", width = 2.1f) {
            moveTo(12f, 20f)
            curveTo(6.5f, 16.2f, 3.5f, 12.8f, 3.5f, 8.8f)
            curveTo(3.5f, 5.8f, 5.8f, 4f, 8.3f, 4f)
            curveTo(10.1f, 4f, 11.4f, 5f, 12f, 6.4f)
            curveTo(12.6f, 5f, 13.9f, 4f, 15.7f, 4f)
            curveTo(18.2f, 4f, 20.5f, 5.8f, 20.5f, 8.8f)
            curveTo(20.5f, 12.8f, 17.5f, 16.2f, 12f, 20f)
            close()
        }
    }

    val Phone: ImageVector by lazy {
        strokeIcon("Phone") {
            rectPath(6.5f, 2.8f, 17.5f, 21.2f, 2.2f)
            moveTo(10.5f, 18.2f)
            lineTo(13.5f, 18.2f)
        }
    }

    val Scale: ImageVector by lazy {
        strokeIcon("Scale") {
            moveTo(12f, 4f); lineTo(12f, 20f)
            moveTo(8f, 20f); lineTo(16f, 20f)
            moveTo(5f, 7.5f); lineTo(19f, 7.5f)
            moveTo(5f, 7.5f); lineTo(3f, 13.5f); lineTo(7f, 13.5f); close()
            moveTo(19f, 7.5f); lineTo(17f, 13.5f); lineTo(21f, 13.5f); close()
        }
    }

    val Rocket: ImageVector by lazy {
        ImageVector.Builder(
            name = "Rocket",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath(width = 1.9f) {
                moveTo(14.5f, 4.5f)
                curveTo(17.5f, 4f, 19.8f, 4.2f, 19.8f, 4.2f)
                curveTo(19.8f, 4.2f, 20f, 6.5f, 19.5f, 9.5f)
                curveTo(18.8f, 12.8f, 15.5f, 16f, 12.5f, 17.5f)
                lineTo(6.5f, 11.5f)
                curveTo(8f, 8.5f, 11.2f, 5.2f, 14.5f, 4.5f)
                close()
                moveTo(8.5f, 9.5f); lineTo(4.5f, 10.5f); lineTo(6.5f, 13.5f)
                moveTo(14.5f, 15.5f); lineTo(13.5f, 19.5f); lineTo(10.5f, 17.5f)
                moveTo(5.8f, 15.2f); lineTo(3.8f, 20.2f); lineTo(8.8f, 18.2f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(14.8f, 9.2f, 1.35f)
            }
        }.build()
    }

    val Cloud: ImageVector by lazy {
        strokeIcon("Cloud", width = 2.0f) {
            moveTo(7.2f, 18f)
            lineTo(17.2f, 18f)
            curveTo(19.6f, 18f, 21.2f, 16.3f, 21.2f, 14.2f)
            curveTo(21.2f, 12.2f, 19.7f, 10.6f, 17.8f, 10.4f)
            curveTo(17.3f, 7.6f, 14.9f, 5.8f, 12.1f, 5.8f)
            curveTo(9.5f, 5.8f, 7.4f, 7.6f, 6.9f, 10f)
            curveTo(4.6f, 10.3f, 3f, 12.1f, 3f, 14.3f)
            curveTo(3f, 16.4f, 4.8f, 18f, 7.2f, 18f)
            close()
        }
    }

    val Crown: ImageVector by lazy {
        ImageVector.Builder(
            name = "Crown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 17.5f)
                lineTo(5f, 8.5f)
                lineTo(9.2f, 12.2f)
                lineTo(12f, 6.5f)
                lineTo(14.8f, 12.2f)
                lineTo(19f, 8.5f)
                lineTo(20.5f, 17.5f)
                close()
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check", width = 2.4f) {
            moveTo(5.5f, 12.5f)
            lineTo(10f, 17f)
            lineTo(18.8f, 7.5f)
        }
    }
    val Globe: ImageVector by lazy {
        strokeIcon("Globe") {
            circle(12f, 12f, 9f)
            moveTo(3f, 12f)
            lineTo(21f, 12f)
            moveTo(12f, 3f)
            curveTo(15.2f, 6.5f, 15.2f, 17.5f, 12f, 21f)
            moveTo(12f, 3f)
            curveTo(8.8f, 6.5f, 8.8f, 17.5f, 12f, 21f)
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            moveTo(20f, 12f)
            arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
            moveTo(17.6f, 2.8f)
            lineTo(17.6f, 6.5f)
            lineTo(13.9f, 6.5f)
        }
    }

    val Send: ImageVector by lazy {
        strokeIcon("Send") {
            moveTo(21f, 3f)
            lineTo(10f, 14f)
            moveTo(21f, 3f)
            lineTo(14.5f, 21f)
            lineTo(10f, 14f)
            lineTo(3f, 9.5f)
            close()
        }
    }

    val Lightbulb: ImageVector by lazy {
        strokeIcon("Lightbulb") {
            moveTo(12f, 3f)
            arcTo(6f, 6f, 0f, false, true, 16.2f, 13.3f)
            quadTo(15f, 14.5f, 15f, 16f)
            lineTo(9f, 16f)
            quadTo(9f, 14.5f, 7.8f, 13.3f)
            arcTo(6f, 6f, 0f, false, true, 12f, 3f)
            moveTo(9.5f, 18.5f)
            lineTo(14.5f, 18.5f)
            moveTo(10.5f, 21f)
            lineTo(13.5f, 21f)
        }
    }

    val Share: ImageVector by lazy {
        strokeIcon("Share") {
            circle(18f, 5.5f, 2.5f)
            circle(6f, 12f, 2.5f)
            circle(18f, 18.5f, 2.5f)
            moveTo(8.2f, 10.7f)
            lineTo(15.8f, 6.8f)
            moveTo(8.2f, 13.3f)
            lineTo(15.8f, 17.2f)
        }
    }

    val Info: ImageVector by lazy {
        ImageVector.Builder(
            name = "Info",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(12f, 11.2f)
                lineTo(12f, 16.2f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 7.8f, 1.15f)
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        strokeIcon("Shield") {
            moveTo(12f, 2.5f)
            lineTo(19.5f, 5.5f)
            lineTo(19.5f, 11.5f)
            curveTo(19.5f, 16.5f, 16.2f, 19.8f, 12f, 21.5f)
            curveTo(7.8f, 19.8f, 4.5f, 16.5f, 4.5f, 11.5f)
            lineTo(4.5f, 5.5f)
            close()
        }
    }

    val ShieldCheck: ImageVector by lazy {
        strokeIcon("ShieldCheck") {
            moveTo(12f, 2.5f)
            lineTo(19.5f, 5.5f)
            lineTo(19.5f, 11.5f)
            curveTo(19.5f, 16.5f, 16.2f, 19.8f, 12f, 21.5f)
            curveTo(7.8f, 19.8f, 4.5f, 16.5f, 4.5f, 11.5f)
            lineTo(4.5f, 5.5f)
            close()
            moveTo(8.8f, 12f)
            lineTo(11f, 14.2f)
            lineTo(15.4f, 9.6f)
        }
    }

    val Wifi: ImageVector by lazy {
        ImageVector.Builder(
            name = "Wifi",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                moveTo(3.9f, 10.4f)
                arcTo(11.5f, 11.5f, 0f, false, true, 20.1f, 10.4f)
                moveTo(6.3f, 12.8f)
                arcTo(8f, 8f, 0f, false, true, 17.7f, 12.8f)
                moveTo(8.8f, 15.3f)
                arcTo(4.5f, 4.5f, 0f, false, true, 15.2f, 15.3f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 18.5f, 1.35f)
            }
        }.build()
    }

    val Signal: ImageVector by lazy {
        strokeIcon("Signal", width = 2.2f) {
            moveTo(4.2f, 19f)
            lineTo(4.2f, 15f)
            moveTo(9.4f, 19f)
            lineTo(9.4f, 12f)
            moveTo(14.6f, 19f)
            lineTo(14.6f, 8.5f)
            moveTo(19.8f, 19f)
            lineTo(19.8f, 5f)
        }
    }

    val Pulse: ImageVector by lazy {
        strokeIcon("Pulse") {
            moveTo(2.5f, 12.5f)
            lineTo(6.5f, 12.5f)
            lineTo(9.2f, 5.5f)
            lineTo(14.5f, 18.5f)
            lineTo(17.5f, 12.5f)
            lineTo(21.5f, 12.5f)
        }
    }

    val Cpu: ImageVector by lazy {
        strokeIcon("Cpu") {
            rectPath(6.8f, 6.8f, 17.2f, 17.2f, 2f)
            rectPath(10f, 10f, 14f, 14f, 0.8f)
            moveTo(9.5f, 3.8f); lineTo(9.5f, 6.8f)
            moveTo(14.5f, 3.8f); lineTo(14.5f, 6.8f)
            moveTo(9.5f, 17.2f); lineTo(9.5f, 20.2f)
            moveTo(14.5f, 17.2f); lineTo(14.5f, 20.2f)
            moveTo(3.8f, 9.5f); lineTo(6.8f, 9.5f)
            moveTo(3.8f, 14.5f); lineTo(6.8f, 14.5f)
            moveTo(17.2f, 9.5f); lineTo(20.2f, 9.5f)
            moveTo(17.2f, 14.5f); lineTo(20.2f, 14.5f)
        }
    }

    val Storage: ImageVector by lazy {
        ImageVector.Builder(
            name = "Storage",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                rectPath(3.5f, 5f, 20.5f, 19f, 2.5f)
                moveTo(3.5f, 13.5f)
                lineTo(20.5f, 13.5f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(7.8f, 16.3f, 1.05f)
                circle(11.3f, 16.3f, 1.05f)
            }
        }.build()
    }

    val Temp: ImageVector by lazy {
        ImageVector.Builder(
            name = "Temp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                moveTo(10f, 5f)
                arcTo(2f, 2f, 0f, false, true, 14f, 5f)
                lineTo(14f, 14.1f)
                arcTo(3.5f, 3.5f, 0f, true, true, 10f, 14.1f)
                close()
                moveTo(12f, 9.5f)
                lineTo(12f, 16f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 17f, 1.5f)
            }
        }.build()
    }

    val Moon: ImageVector by lazy {
        strokeIcon("Moon") {
            moveTo(20f, 14.2f)
            arcTo(8.2f, 8.2f, 0f, true, true, 9.8f, 4f)
            arcTo(7.4f, 7.4f, 0f, false, false, 20f, 14.2f)
            close()
        }
    }

    val Target: ImageVector by lazy {
        ImageVector.Builder(
            name = "Target",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                circle(12f, 12f, 7.5f)
                moveTo(12f, 2.5f); lineTo(12f, 5.5f)
                moveTo(12f, 18.5f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(5.5f, 12f)
                moveTo(18.5f, 12f); lineTo(21.5f, 12f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 12f, 2.1f)
            }
        }.build()
    }

    val Gamepad: ImageVector by lazy {
        ImageVector.Builder(
            name = "Gamepad",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                moveTo(6.5f, 7f)
                lineTo(17.5f, 7f)
                curveTo(20.5f, 7f, 22f, 10f, 21.5f, 15.5f)
                curveTo(21.2f, 18f, 19.2f, 19f, 17.5f, 17.5f)
                lineTo(15.5f, 15.5f)
                lineTo(8.5f, 15.5f)
                lineTo(6.5f, 17.5f)
                curveTo(4.8f, 19f, 2.8f, 18f, 2.5f, 15.5f)
                curveTo(2f, 10f, 3.5f, 7f, 6.5f, 7f)
                close()
                moveTo(7.5f, 10f); lineTo(7.5f, 13f)
                moveTo(6f, 11.5f); lineTo(9f, 11.5f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(15.4f, 10.7f, 0.95f)
                circle(17.6f, 12.2f, 0.95f)
            }
        }.build()
    }

    val Gauge: ImageVector by lazy {
        ImageVector.Builder(
            name = "Gauge",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            strokePath {
                moveTo(4.9f, 18.5f)
                arcTo(8f, 8f, 0f, true, true, 19.1f, 18.5f)
                moveTo(12f, 15f)
                lineTo(16f, 10.5f)
            }
            path(fill = SolidColor(Color.White)) {
                circle(12f, 15f, 1.4f)
            }
        }.build()
    }

    val Flame: ImageVector by lazy {
        strokeIcon("Flame") {
            moveTo(12f, 2.5f)
            curveTo(15f, 6.5f, 19f, 9f, 19f, 13.8f)
            arcTo(7f, 7f, 0f, false, true, 5f, 13.8f)
            curveTo(5f, 10.8f, 7f, 8.8f, 8.5f, 7.3f)
            curveTo(8.5f, 9.5f, 9.8f, 10.2f, 10.8f, 10.2f)
            curveTo(9.8f, 7.6f, 10.5f, 4.5f, 12f, 2.5f)
            close()
        }
    }

    val Snowflake: ImageVector by lazy {
        strokeIcon("Snowflake") {
            moveTo(12f, 3f); lineTo(12f, 21f)
            moveTo(4.2f, 7.5f); lineTo(19.8f, 16.5f)
            moveTo(19.8f, 7.5f); lineTo(4.2f, 16.5f)
            moveTo(9.8f, 5.2f); lineTo(12f, 6.6f); lineTo(14.2f, 5.2f)
            moveTo(9.8f, 18.8f); lineTo(12f, 17.4f); lineTo(14.2f, 18.8f)
        }
    }

    val Clean: ImageVector by lazy {
        strokeIcon("Clean") {
            moveTo(4.5f, 7f); lineTo(19.5f, 7f)
            moveTo(9f, 7f); lineTo(9f, 4.5f); lineTo(15f, 4.5f); lineTo(15f, 7f)
            moveTo(6.8f, 7f); lineTo(7.8f, 20f); lineTo(16.2f, 20f); lineTo(17.2f, 7f)
            moveTo(10.3f, 11f); lineTo(10.6f, 16f)
            moveTo(13.7f, 11f); lineTo(13.4f, 16f)
        }
    }

    private fun ImageVector.Builder.strokePath(
        width: Float = 1.9f,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) { block() }
    }

    private fun strokeIcon(
        name: String,
        width: Float = 1.9f,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply { strokePath(width, block) }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        close()
    }

    private fun PathBuilder.rectPath(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        r: Float
    ) {
        moveTo(left + r, top)
        lineTo(right - r, top)
        quadTo(right, top, right, top + r)
        lineTo(right, bottom - r)
        quadTo(right, bottom, right - r, bottom)
        lineTo(left + r, bottom)
        quadTo(left, bottom, left, bottom - r)
        lineTo(left, top + r)
        quadTo(left, top, left + r, top)
        close()
    }
}
