package com.example.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.domain.model.KeyboardThemeConfig
import com.example.domain.model.PatternOverlay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KeyboardBackgroundLayer(
    theme: KeyboardThemeConfig,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // 1. Base Gradient Layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rad = theme.backgroundAngle * (PI / 180.0)
            val dx = cos(rad).toFloat() * size.width
            val dy = sin(rad).toFloat() * size.height
            val start = Offset(size.width * 0.5f - dx * 0.5f, size.height * 0.5f - dy * 0.5f)
            val end = Offset(size.width * 0.5f + dx * 0.5f, size.height * 0.5f + dy * 0.5f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(theme.bgStartColor, theme.bgEndColor),
                    start = start,
                    end = end
                )
            )
        }

        // 2. Optional Custom Photo Background (from Android Photo Picker)
        if (!theme.backgroundImageUri.isNullOrBlank()) {
            AsyncImage(
                model = theme.backgroundImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = theme.backgroundDimAlpha.coerceIn(0f, 0.85f)))
            )
        }

        // 3. Geometric Pattern Overlay
        if (theme.patternOverlay != PatternOverlay.NONE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val patternColor = theme.glideTrailColor.copy(alpha = theme.patternAlpha.coerceIn(0.04f, 0.45f))
                when (theme.patternOverlay) {
                    PatternOverlay.PERSIAN_GEO -> {
                        val cell = 44f
                        val cols = (size.width / cell).toInt() + 2
                        val rows = (size.height / cell).toInt() + 2
                        for (r in 0..rows) {
                            for (c in 0..cols) {
                                val cx = c * cell + if (r % 2 == 1) cell * 0.5f else 0f
                                val cy = r * cell
                                val rad = cell * 0.38f
                                val diamond = Path().apply {
                                    moveTo(cx, cy - rad)
                                    lineTo(cx + rad, cy)
                                    lineTo(cx, cy + rad)
                                    lineTo(cx - rad, cy)
                                    close()
                                }
                                drawPath(diamond, color = patternColor, style = Stroke(width = 1.4f))
                                drawCircle(
                                    color = patternColor.copy(alpha = patternColor.alpha * 0.8f),
                                    radius = rad * 0.25f,
                                    center = Offset(cx, cy),
                                    style = Stroke(width = 1.1f)
                                )
                            }
                        }
                    }

                    PatternOverlay.HEX_GRID -> {
                        val r = 24f
                        val dx = r * 1.732f
                        val dy = r * 1.5f
                        var row = 0
                        var y = 0f
                        while (y < size.height + r) {
                            var x = if (row % 2 == 0) 0f else dx / 2f
                            while (x < size.width + r) {
                                val hex = Path()
                                for (i in 0..5) {
                                    val angle = (60 * i - 30) * PI / 180.0
                                    val px = x + r * cos(angle).toFloat()
                                    val py = y + r * sin(angle).toFloat()
                                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                                }
                                hex.close()
                                drawPath(hex, color = patternColor, style = Stroke(width = 1.2f))
                                x += dx
                            }
                            y += dy
                            row++
                        }
                    }

                    PatternOverlay.DOTS -> {
                        val step = 26f
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(
                                    color = patternColor,
                                    radius = 2.4f,
                                    center = Offset(x, y)
                                )
                                x += step
                            }
                            y += step
                        }
                    }

                    PatternOverlay.WAVES -> {
                        val waveGap = 28f
                        var baseY = 18f
                        while (baseY < size.height + waveGap) {
                            val path = Path()
                            var x = 0f
                            path.moveTo(0f, baseY)
                            while (x <= size.width + 20f) {
                                val y = baseY + sin((x / 72f) * PI).toFloat() * 7f
                                path.lineTo(x, y)
                                x += 14f
                            }
                            drawPath(path, color = patternColor, style = Stroke(width = 1.5f))
                            baseY += waveGap
                        }
                    }

                    PatternOverlay.DIAGONAL_LINES -> {
                        val step = 28f
                        var startX = -size.height
                        while (startX < size.width + size.height) {
                            drawLine(
                                color = patternColor,
                                start = Offset(startX, 0f),
                                end = Offset(startX + size.height, size.height),
                                strokeWidth = 1.3f
                            )
                            startX += step
                        }
                    }

                    PatternOverlay.NONE -> Unit
                }
            }
        }
    }
}

@Composable
fun GlideTrailOverlay(
    points: List<Offset>,
    trailColor: Color,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val outerPath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) / 2f
                val midY = (prev.y + curr.y) / 2f
                quadraticTo(prev.x, prev.y, midX, midY)
            }
            lineTo(points.last().x, points.last().y)
        }

        // Soft outer luminous halo
        drawPath(
            path = outerPath,
            color = trailColor.copy(alpha = 0.25f),
            style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Main vibrant ribbon
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    trailColor.copy(alpha = 0.2f),
                    trailColor.copy(alpha = 0.92f),
                    Color.White.copy(alpha = 0.95f)
                ),
                start = points.first(),
                end = points.last()
            ),
            style = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Leading spark dot
        drawCircle(
            color = Color.White,
            radius = 7f,
            center = points.last()
        )
    }
}
