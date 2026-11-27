package com.example.ui.keyboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
    // Fast-path: pure solid color with no photo and no pattern (e.g. SwiftKeyPitch)
    if (theme.bgStartColor == theme.bgEndColor &&
        theme.backgroundImageUri.isNullOrBlank() &&
        theme.patternOverlay == PatternOverlay.NONE
    ) {
        Box(modifier = modifier.background(theme.bgStartColor))
        return
    }

    Box(modifier = modifier) {
        // 1. Base Background (solid fast-path OR cached linear gradient)
        if (theme.bgStartColor == theme.bgEndColor) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(theme.bgStartColor)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val rad = theme.backgroundAngle * (PI / 180.0)
                        val dx = cos(rad).toFloat() * size.width
                        val dy = sin(rad).toFloat() * size.height
                        val start = Offset(size.width * 0.5f - dx * 0.5f, size.height * 0.5f - dy * 0.5f)
                        val end = Offset(size.width * 0.5f + dx * 0.5f, size.height * 0.5f + dy * 0.5f)
                        val brush = Brush.linearGradient(
                            colors = listOf(theme.bgStartColor, theme.bgEndColor),
                            start = start,
                            end = end
                        )
                        onDrawBehind { drawRect(brush = brush) }
                    }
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

        // 3. Cached Geometric Pattern Overlay (built once per size/theme, never re-allocated on redraw)
        if (theme.patternOverlay != PatternOverlay.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val patternColor = theme.glideTrailColor.copy(alpha = theme.patternAlpha.coerceIn(0.04f, 0.45f))
                        val combinedPath = Path()
                        val strokeWidth: Float

                        when (theme.patternOverlay) {
                            PatternOverlay.PERSIAN_GEO -> {
                                strokeWidth = 1.4f
                                val cell = 44f
                                val cols = (size.width / cell).toInt() + 2
                                val rows = (size.height / cell).toInt() + 2
                                for (r in 0..rows) {
                                    for (c in 0..cols) {
                                        val cx = c * cell + if (r % 2 == 1) cell * 0.5f else 0f
                                        val cy = r * cell
                                        val rad = cell * 0.38f
                                        combinedPath.moveTo(cx, cy - rad)
                                        combinedPath.lineTo(cx + rad, cy)
                                        combinedPath.lineTo(cx, cy + rad)
                                        combinedPath.lineTo(cx - rad, cy)
                                        combinedPath.close()
                                    }
                                }
                            }

                            PatternOverlay.HEX_GRID -> {
                                strokeWidth = 1.2f
                                val r = 24f
                                val dx = r * 1.732f
                                val dy = r * 1.5f
                                var row = 0
                                var y = 0f
                                while (y < size.height + r) {
                                    var x = if (row % 2 == 0) 0f else dx / 2f
                                    while (x < size.width + r) {
                                        for (i in 0..5) {
                                            val angle = (60 * i - 30) * PI / 180.0
                                            val px = x + r * cos(angle).toFloat()
                                            val py = y + r * sin(angle).toFloat()
                                            if (i == 0) combinedPath.moveTo(px, py) else combinedPath.lineTo(px, py)
                                        }
                                        combinedPath.close()
                                        x += dx
                                    }
                                    y += dy
                                    row++
                                }
                            }

                            PatternOverlay.WAVES -> {
                                strokeWidth = 1.5f
                                val waveGap = 28f
                                var baseY = 18f
                                while (baseY < size.height + waveGap) {
                                    var x = 0f
                                    combinedPath.moveTo(0f, baseY)
                                    while (x <= size.width + 20f) {
                                        val y = baseY + sin((x / 72f) * PI).toFloat() * 7f
                                        combinedPath.lineTo(x, y)
                                        x += 14f
                                    }
                                    baseY += waveGap
                                }
                            }

                            PatternOverlay.DIAGONAL_LINES -> {
                                strokeWidth = 1.3f
                                val step = 28f
                                var startX = -size.height
                                while (startX < size.width + size.height) {
                                    combinedPath.moveTo(startX, 0f)
                                    combinedPath.lineTo(startX + size.height, size.height)
                                    startX += step
                                }
                            }

                            PatternOverlay.DOTS, PatternOverlay.NONE -> {
                                strokeWidth = 1.3f
                            }
                        }

                        val stroke = Stroke(width = strokeWidth)
                        val canvasW = size.width
                        val canvasH = size.height
                        val dotPoints: List<Offset>? = if (theme.patternOverlay == PatternOverlay.DOTS) {
                            buildList {
                                val step = 26f
                                var y = step / 2f
                                while (y < canvasH) {
                                    var x = step / 2f
                                    while (x < canvasW) {
                                        add(Offset(x, y))
                                        x += step
                                    }
                                    y += step
                                }
                            }
                        } else null

                        onDrawBehind {
                            if (dotPoints != null) {
                                for (pt in dotPoints) {
                                    drawCircle(color = patternColor, radius = 2.4f, center = pt)
                                }
                            } else {
                                drawPath(combinedPath, color = patternColor, style = stroke)
                            }
                        }
                    }
            )
        }
    }
}

/**
 * Draw-phase-only Glide Trail overlay: reading [tickProvider] inside Canvas draw scope
 * means 120Hz finger movement NEVER recomposes any composable!
 */
@Composable
fun GlideTrailOverlay(
    points: List<Offset>,
    tickProvider: () -> Int,
    trailColor: Color,
    modifier: Modifier = Modifier
) {
    val outerPath = remember { Path() }
    val haloStroke = remember { Stroke(width = 22f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val coreStroke = remember { Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val haloColor = remember(trailColor) { trailColor.copy(alpha = 0.24f) }
    val ribbonColors = remember(trailColor) {
        listOf(
            trailColor.copy(alpha = 0.2f),
            trailColor.copy(alpha = 0.92f),
            Color.White.copy(alpha = 0.95f)
        )
    }

    Canvas(modifier = modifier) {
        // Subscribe strictly to draw phase invalidations
        val tick = tickProvider()
        if (tick < 0 || points.size < 2) return@Canvas

        outerPath.reset()
        val first = points[0]
        val last = points[points.size - 1]
        outerPath.moveTo(first.x, first.y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) * 0.5f
            val midY = (prev.y + curr.y) * 0.5f
            outerPath.quadraticTo(prev.x, prev.y, midX, midY)
        }
        outerPath.lineTo(last.x, last.y)

        drawPath(path = outerPath, color = haloColor, style = haloStroke)
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(colors = ribbonColors, start = first, end = last),
            style = coreStroke
        )
        drawCircle(color = Color.White, radius = 6.5f, center = last)
    }
}
