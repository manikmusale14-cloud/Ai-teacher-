package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.TopicBackgroundTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed context-aware animated background sitting behind the Smart TV and गुरुताई AI.
 * Transitions smoothly with Crossfade whenever the explanation topic changes.
 */
@Composable
fun TopicAnimatedBackground(
    theme: TopicBackgroundTheme,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "topic_bg_anim")
    val flowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "flow"
    )
    val slowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ken_burns"
    )
    val orbitDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
        label = "orbit"
    )

    Crossfade(
        targetState = theme,
        animationSpec = tween(650),
        modifier = modifier,
        label = "topic_bg_crossfade"
    ) { activeTheme ->
        when (activeTheme) {
            TopicBackgroundTheme.EVAPORATION,
            TopicBackgroundTheme.WATER_CYCLE ->
                WaterCycleAnimatedBackdrop(flowPhase, slowPhase, isEvaporationFocus = activeTheme == TopicBackgroundTheme.EVAPORATION)

            TopicBackgroundTheme.SOLAR_SYSTEM ->
                SpaceAnimatedBackdrop(orbitDeg, slowPhase)

            TopicBackgroundTheme.PLANT_NATURE ->
                NaturePhotosynthesisBackdrop(flowPhase, slowPhase)

            TopicBackgroundTheme.HISTORY_FORT ->
                SahyadriFortBackdrop(flowPhase, slowPhase)

            TopicBackgroundTheme.DAY_NIGHT ->
                DayNightBackdrop(orbitDeg, flowPhase)

            TopicBackgroundTheme.MATH_BOARD ->
                MathBoardBackdrop(flowPhase, slowPhase)

            TopicBackgroundTheme.FLASHCARD_PLAY ->
                PlayfulFlashcardBackdrop(flowPhase, slowPhase)

            TopicBackgroundTheme.STORY_SKY ->
                StoryTwilightBackdrop(flowPhase, slowPhase)

            TopicBackgroundTheme.CLASSROOM_WARM ->
                WarmClassroomBackdrop(flowPhase, slowPhase)
        }
    }
}

@Composable
private fun WarmClassroomBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_classroom_bg),
            contentDescription = "Classroom background",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val zoom = 1.03f + slowPhase * 0.05f
                    scaleX = zoom
                    scaleY = zoom
                    translationX = (slowPhase - 0.5f) * 14f
                }
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Soft warm ambient dust motes
            val motes = listOf(0.15f to 0.25f, 0.42f to 0.18f, 0.72f to 0.30f, 0.85f to 0.65f, 0.28f to 0.72f)
            motes.forEachIndexed { idx, (fx, fy) ->
                val driftY = ((flowPhase + idx * 0.2f) % 1f) * size.height * 0.12f
                drawCircle(
                    color = Color(0xFFFFF3C4).copy(alpha = 0.28f),
                    radius = size.minDimension * 0.015f,
                    center = Offset(size.width * fx, (size.height * fy - driftY).coerceAtLeast(8f))
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFFFF8EE).copy(alpha = 0.22f),
                            Color(0xFFFFF8EE).copy(alpha = 0.45f)
                        )
                    )
                )
        )
    }
}

@Composable
private fun WaterCycleAnimatedBackdrop(
    flowPhase: Float,
    slowPhase: Float,
    isEvaporationFocus: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = if (isEvaporationFocus) {
                        listOf(Color(0xFF0288D1), Color(0xFF4FC3F7), Color(0xFFB3E5FC))
                    } else {
                        listOf(Color(0xFF0D47A1), Color(0xFF1E88E5), Color(0xFF81D4FA))
                    }
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f

            // Glowing rotating sun (top right)
            val sunCenter = Offset(w * 0.86f, h * 0.20f)
            drawCircle(Color(0xFFFFF176).copy(alpha = 0.22f), radius = 26f * u, center = sunCenter)
            drawCircle(Color(0xFFFFEB3B).copy(alpha = 0.88f), radius = 14f * u, center = sunCenter)
            for (i in 0 until 8) {
                val angle = (i * 45.0 + flowPhase * 45.0) * PI / 180.0
                val inner = 17f * u
                val outer = 24f * u + (slowPhase * 2f * u)
                drawLine(
                    color = Color(0xFFFFF59D).copy(alpha = 0.72f),
                    start = Offset(sunCenter.x + (cos(angle) * inner).toFloat(), sunCenter.y + (sin(angle) * inner).toFloat()),
                    end = Offset(sunCenter.x + (cos(angle) * outer).toFloat(), sunCenter.y + (sin(angle) * outer).toFloat()),
                    strokeWidth = (1.6f * u).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }

            // Moving fluffy cloud cluster drifting across the sky
            val cloudOffset = (slowPhase - 0.5f) * w * 0.09f
            val cloudPositions = listOf(w * 0.18f + cloudOffset to h * 0.18f, w * 0.56f - cloudOffset * 0.6f to h * 0.14f)
            cloudPositions.forEachIndexed { idx, (cx, cy) ->
                val scale = if (idx == 0) 1.05f else 0.85f
                drawCircle(Color.White.copy(alpha = 0.65f), 11f * u * scale, Offset(cx, cy))
                drawCircle(Color.White.copy(alpha = 0.72f), 13.5f * u * scale, Offset(cx + 12f * u * scale, cy - 3f * u * scale))
                drawCircle(Color.White.copy(alpha = 0.62f), 10f * u * scale, Offset(cx + 24f * u * scale, cy))
            }

            // Rising animated wavy evaporation vapor streams, particles & upward arrow heads
            for (i in 0..5) {
                val baseX = w * (0.14f + i * 0.14f)
                val progress = (flowPhase + i * 0.17f) % 1f
                val startY = h * 0.82f - progress * h * 0.52f
                val path = Path().apply {
                    moveTo(baseX, startY + 14f * u)
                    cubicTo(
                        baseX - 6f * u, startY + 7f * u,
                        baseX + 6f * u, startY + 2f * u,
                        baseX, startY - 6f * u
                    )
                }
                val alpha = (1f - kotlin.math.abs(progress - 0.5f) * 2f).coerceIn(0f, 1f) * 0.82f
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = alpha),
                    style = Stroke(width = (1.8f * u).coerceAtLeast(2.2f), cap = StrokeCap.Round)
                )
                // Crisp upward arrow head showing evaporation flow
                val arrowTipY = startY - 10f * u
                val arrowPath = Path().apply {
                    moveTo(baseX - 3.6f * u, arrowTipY + 4.5f * u)
                    lineTo(baseX, arrowTipY)
                    lineTo(baseX + 3.6f * u, arrowTipY + 4.5f * u)
                }
                drawPath(
                    path = arrowPath,
                    color = Color(0xFFFFF59D).copy(alpha = alpha),
                    style = Stroke(width = (1.6f * u).coerceAtLeast(2f), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = Color(0xFFE1F5FE).copy(alpha = alpha),
                    radius = 2.4f * u,
                    center = Offset(baseX, arrowTipY - 2f * u)
                )
            }

            // Rotating cycle flow ring behind the stage
            val ringCenter = Offset(w * 0.52f, h * 0.48f)
            val ringR = 26f * u
            drawArc(
                color = Color.White.copy(alpha = 0.20f),
                startAngle = flowPhase * 360f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(ringCenter.x - ringR, ringCenter.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = (1.8f * u).coerceAtLeast(2f), cap = StrokeCap.Round)
            )
            drawArc(
                color = Color(0xFFFFF59D).copy(alpha = 0.22f),
                startAngle = flowPhase * 360f + 180f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(ringCenter.x - ringR, ringCenter.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = (1.8f * u).coerceAtLeast(2f), cap = StrokeCap.Round)
            )

            // Gentle falling raindrops under left cloud
            for (r in 0..6) {
                val rx = w * 0.13f + cloudOffset + r * 5.2f * u
                val dropProgress = (flowPhase * 1.4f + r * 0.14f) % 1f
                val ry = h * 0.24f + dropProgress * h * 0.52f
                drawLine(
                    color = Color(0xFFE1F5FE).copy(alpha = 0.72f),
                    start = Offset(rx, ry),
                    end = Offset(rx - 1.5f * u, ry + 6.5f * u),
                    strokeWidth = (1.3f * u).coerceAtLeast(1.8f),
                    cap = StrokeCap.Round
                )
            }

            // Rolling ocean waves at bottom
            val waveY = h * 0.80f
            val wavePath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, waveY)
                val segments = 12
                for (i in 0..segments) {
                    val x = w * i / segments
                    val y = waveY + sin(i * 0.9f + flowPhase * 2f * PI.toFloat()) * 4f * u
                    lineTo(x, y)
                }
                lineTo(w, h)
                close()
            }
            drawPath(wavePath, color = Color(0xFF01579B).copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun SpaceAnimatedBackdrop(orbitDeg: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A237E), Color(0xFF0B1026), Color(0xFF050714))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f

            // Twinkling stars
            val stars = listOf(
                0.08f to 0.14f, 0.22f to 0.08f, 0.36f to 0.22f, 0.52f to 0.10f, 0.74f to 0.15f,
                0.90f to 0.26f, 0.12f to 0.62f, 0.44f to 0.78f, 0.82f to 0.74f, 0.66f to 0.58f,
                0.94f to 0.86f, 0.26f to 0.88f
            )
            stars.forEachIndexed { i, (sx, sy) ->
                val twinkle = 0.35f + 0.65f * ((sin(orbitDeg * PI / 60.0 + i * 1.4).toFloat() + 1f) * 0.5f)
                drawCircle(
                    color = Color.White.copy(alpha = twinkle),
                    radius = (1.1f + (i % 3) * 0.55f) * u,
                    center = Offset(w * sx, h * sy)
                )
            }

            // Orbit arcs behind teacher & TV
            val center = Offset(w * 0.45f, h * 0.5f)
            val rx = w * 0.44f
            val ry = h * 0.38f
            drawOval(
                color = Color(0xFF64B5F6).copy(alpha = 0.18f),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2, ry * 2),
                style = Stroke(width = (1f * u).coerceAtLeast(1.2f))
            )

            // Gently moving glowing planet
            val rad = orbitDeg * PI / 180.0
            val px = center.x + (cos(rad) * rx).toFloat()
            val py = center.y + (sin(rad) * ry).toFloat()
            drawCircle(Color(0xFFFFB74D).copy(alpha = 0.24f), radius = 10f * u, center = Offset(px, py))
            drawCircle(Color(0xFFFFA726), radius = 5.5f * u, center = Offset(px, py))

            // Subtle nebula glow
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF7C4DFF).copy(alpha = 0.18f + slowPhase * 0.08f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.25f),
                    radius = w * 0.35f
                )
            )
        }
    }
}

@Composable
private fun NaturePhotosynthesisBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFB3E5FC), Color(0xFFE8F5E9), Color(0xFFA5D6A7))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f

            // Angled golden sunlight beams
            for (i in 0..2) {
                val startX = w * (0.72f + i * 0.10f)
                val rayPath = Path().apply {
                    moveTo(startX, 0f)
                    lineTo(startX + 8f * u, 0f)
                    lineTo(startX - 24f * u, h)
                    lineTo(startX - 36f * u, h)
                    close()
                }
                drawPath(rayPath, color = Color(0xFFFFF59D).copy(alpha = 0.18f + slowPhase * 0.08f))
            }

            // Soft rolling meadow hills
            val hill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.78f)
                quadraticTo(w * 0.25f, h * 0.66f, w * 0.55f, h * 0.78f)
                quadraticTo(w * 0.82f, h * 0.86f, w, h * 0.72f)
                lineTo(w, h)
                close()
            }
            drawPath(hill, color = Color(0xFF43A047).copy(alpha = 0.45f))

            // Rising oxygen bubbles / sparkles
            for (i in 0..6) {
                val progress = (flowPhase + i * 0.14f) % 1f
                val bx = w * (0.10f + i * 0.13f) + sin(progress * 6f + i) * 3f * u
                val by = h * 0.85f - progress * h * 0.70f
                drawCircle(
                    color = Color.White.copy(alpha = (1f - progress) * 0.6f),
                    radius = (2.2f + (i % 2)) * u,
                    center = Offset(bx, by)
                )
            }
        }
    }
}

@Composable
private fun SahyadriFortBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFE65100), Color(0xFFFF9800), Color(0xFFFFE0B2))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f

            // Glowing sunrise disc
            drawCircle(
                color = Color(0xFFFFF59D).copy(alpha = 0.42f + slowPhase * 0.12f),
                radius = 30f * u,
                center = Offset(w * 0.52f, h * 0.42f)
            )

            // Distant Sahyadri mountain range with Ken Burns drift
            val shift = (slowPhase - 0.5f) * 8f * u
            val farHills = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.66f)
                lineTo(w * 0.22f + shift, h * 0.52f)
                lineTo(w * 0.44f + shift, h * 0.62f)
                lineTo(w * 0.68f + shift, h * 0.48f)
                lineTo(w, h * 0.66f)
                lineTo(w, h)
                close()
            }
            drawPath(farHills, color = Color(0xFF6D4C41).copy(alpha = 0.45f))

            // Soaring birds
            for (b in 0..2) {
                val bx = (w * (0.20f + b * 0.18f) + flowPhase * w * 0.22f) % w
                val by = h * (0.18f + b * 0.07f) + sin(flowPhase * 12f + b) * 2f * u
                val wing = 4f * u
                val birdPath = Path().apply {
                    moveTo(bx - wing, by)
                    quadraticTo(bx - wing * 0.4f, by - wing * 0.7f, bx, by)
                    quadraticTo(bx + wing * 0.4f, by - wing * 0.7f, bx + wing, by)
                }
                drawPath(birdPath, color = Color(0xFF3E2723).copy(alpha = 0.65f), style = Stroke(width = 2f))
            }
        }
    }
}

@Composable
private fun DayNightBackdrop(orbitDeg: Float, flowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0D1B2A), Color(0xFF1B4965), Color(0xFFFFB74D))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f

            // Night stars left side
            listOf(0.06f to 0.18f, 0.15f to 0.34f, 0.24f to 0.12f, 0.10f to 0.72f).forEachIndexed { idx, (sx, sy) ->
                val a = 0.4f + 0.6f * ((sin(flowPhase * 2f * PI + idx).toFloat() + 1f) * 0.5f)
                drawCircle(Color.White.copy(alpha = a), 1.6f * u, Offset(w * sx, h * sy))
            }
            // Sun glow right side
            drawCircle(Color(0xFFFFEE58).copy(alpha = 0.35f), 28f * u, Offset(w * 0.90f, h * 0.24f))
            drawCircle(Color(0xFFFFD54F).copy(alpha = 0.75f), 14f * u, Offset(w * 0.90f, h * 0.24f))

            // Subtle rotating arc
            val angle = orbitDeg * PI / 180.0
            val px = w * 0.5f + (cos(angle) * w * 0.15f).toFloat()
            val py = h * 0.5f + (sin(angle) * h * 0.10f).toFloat()
            drawCircle(Color.White.copy(alpha = 0.12f), 8f * u, Offset(px, py))
        }
    }
}

@Composable
private fun MathBoardBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF144533), Color(0xFF1F634B), Color(0xFF0E3326))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val u = size.minDimension * 0.01f
            // Subtle floating chalk grid & geometric shapes
            val gridStep = w / 8f
            for (i in 1..7) {
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(i * gridStep, 0f),
                    end = Offset(i * gridStep, h),
                    strokeWidth = 1f
                )
            }
            val drift = (slowPhase - 0.5f) * 10f * u
            drawCircle(Color(0xFFFFE082).copy(alpha = 0.18f), 12f * u, Offset(w * 0.14f, h * 0.22f + drift), style = Stroke(2f))
            drawCircle(Color(0xFF80CBC4).copy(alpha = 0.18f), 9f * u, Offset(w * 0.88f, h * 0.72f - drift), style = Stroke(2f))
            val tri = Path().apply {
                val tx = w * 0.52f
                val ty = h * 0.16f + sin(flowPhase * 2f * PI).toFloat() * 3f * u
                moveTo(tx, ty - 7f * u)
                lineTo(tx - 8f * u, ty + 7f * u)
                lineTo(tx + 8f * u, ty + 7f * u)
                close()
            }
            drawPath(tri, color = Color.White.copy(alpha = 0.12f), style = Stroke(2f))
        }
    }
}

@Composable
private fun PlayfulFlashcardBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF3E0), Color(0xFFE0F7FA), Color(0xFFFFF8E1))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            val dots = listOf(
                Triple(0.12f, 0.22f, Color(0xFFFFB74D)),
                Triple(0.84f, 0.18f, Color(0xFF4DD0E1)),
                Triple(0.26f, 0.80f, Color(0xFFAED581)),
                Triple(0.76f, 0.76f, Color(0xFFF48FB1))
            )
            dots.forEachIndexed { idx, (fx, fy, c) ->
                val yShift = sin(flowPhase * 2f * PI + idx * 1.5).toFloat() * 4f * u
                drawCircle(
                    color = c.copy(alpha = 0.28f + slowPhase * 0.10f),
                    radius = (11f + idx * 2f) * u,
                    center = Offset(size.width * fx, size.height * fy + yShift)
                )
            }
        }
    }
}

@Composable
private fun StoryTwilightBackdrop(flowPhase: Float, slowPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF4527A0), Color(0xFF7E57C2), Color(0xFFFFCC80))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            listOf(0.10f to 0.18f, 0.34f to 0.12f, 0.72f to 0.20f, 0.88f to 0.30f).forEachIndexed { i, (sx, sy) ->
                val glow = 0.35f + 0.65f * ((sin(flowPhase * 2f * PI + i).toFloat() + 1f) * 0.5f)
                drawCircle(Color(0xFFFFF59D).copy(alpha = glow), (1.8f + slowPhase) * u, Offset(size.width * sx, size.height * sy))
            }
        }
    }
}
