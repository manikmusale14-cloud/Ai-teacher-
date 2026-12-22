package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SmartTvMedia
import com.example.data.SmartTvVisualType
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SmartTvFrame
import com.example.ui.theme.SmartTvScreen
import com.example.ui.theme.TurmericGold
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SmartTvBoard(
    media: SmartTvMedia,
    isLoadingLesson: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "tv_anim")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "orbit"
    )
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob"
    )

    // Wall-mounted Smart TV outer bezel
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SmartTvFrame,
        shadowElevation = 10.dp,
        modifier = modifier
            .border(2.dp, Color(0xFF39424D), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            // TV Screen canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(SmartTvScreen)
            ) {
                when {
                    media.isGeneratingImage -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = TurmericGold,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "AI चित्र तयार होत आहे...",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "कृपया ३०-६० सेकंद थांबा",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    media.imageError != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "⚠️ चित्र तयार झाले नाही",
                                color = Color(0xFFFFB4A9),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = media.imageError,
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    isLoadingLesson -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = SaffronPrimary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "MY AI TEACHER स्मार्ट टीव्ही तयार करत आहेत...",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }

                    else -> {
                        AnimatedContent(
                            targetState = media,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tv_content"
                        ) { state ->
                            when (state.visualType) {
                                SmartTvVisualType.AI_IMAGE -> {
                                    if (state.aiBitmap != null) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            Image(
                                                bitmap = state.aiBitmap.asImageBitmap(),
                                                contentDescription = state.titleEn,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            TvBottomCaption(
                                                titleMr = state.titleMr,
                                                titleEn = state.titleEn,
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                            )
                                        }
                                    } else {
                                        LessonSummaryBoard(state)
                                    }
                                }
                                SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM ->
                                    SolarSystemTvContent(state, orbitAngle)
                                SmartTvVisualType.DIAGRAM_WATER_CYCLE ->
                                    WaterCycleTvContent(state, bobPhase, orbitAngle)
                                SmartTvVisualType.DIAGRAM_PLANT_PARTS ->
                                    PlantPartsTvContent(state, bobPhase)
                                SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS ->
                                    PhotosynthesisTvContent(state, bobPhase)
                                SmartTvVisualType.DIAGRAM_DAY_NIGHT ->
                                    DayNightTvContent(state, orbitAngle)
                                SmartTvVisualType.HISTORY_SHIVAJI_FORT ->
                                    ShivajiFortTvContent(state, bobPhase)
                                SmartTvVisualType.FLASHCARD ->
                                    FlashcardTvContent(state, bobPhase)
                                SmartTvVisualType.MATH_EQUATION ->
                                    MathEquationTvContent(state)
                                SmartTvVisualType.UPLOADED_PAGE -> {
                                    if (state.aiBitmap != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.White)
                                        ) {
                                            Image(
                                                bitmap = state.aiBitmap.asImageBitmap(),
                                                contentDescription = state.titleMr.ifBlank { state.titleEn },
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(bottom = 24.dp)
                                            )
                                            TvBottomCaption(
                                                titleMr = state.titleMr.ifBlank { state.titleEn },
                                                titleEn = state.subtitle.ifBlank { "Uploaded Page" },
                                                modifier = Modifier.align(Alignment.BottomCenter)
                                            )
                                        }
                                    } else {
                                        LessonSummaryBoard(state)
                                    }
                                }
                                SmartTvVisualType.NOTEBOOK_REVIEW ->
                                    NotebookReviewTvContent(state)
                                SmartTvVisualType.LESSON_SUMMARY ->
                                    LessonSummaryBoard(state)
                            }
                        }
                    }
                }

                // Live Smart TV badge top-left
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tv,
                            contentDescription = null,
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "LIVE SMART TV",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bottom TV chin with status LED
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 5.dp, start = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MY AI TEACHER SmartBoard",
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 9.sp
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isLoadingLesson || media.isGeneratingImage) TurmericGold else Color(0xFF22C55E))
                )
            }
        }
    }
}

@Composable
private fun SolarSystemTvContent(media: SmartTvMedia, orbitAngle: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A237E), Color(0xFF0A0E21))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.44f)
            val maxR = size.minDimension * 0.42f
            val radii = listOf(maxR * 0.28f, maxR * 0.50f, maxR * 0.74f, maxR)
            radii.forEach { r ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = r,
                    center = center,
                    style = Stroke(width = (size.minDimension * 0.008f).coerceAtLeast(1.2f))
                )
            }
            // Sun
            val sunR = maxR * 0.17f
            drawCircle(color = Color(0xFFFFB300), radius = sunR, center = center)
            drawCircle(color = Color(0xFFFFEE58).copy(alpha = 0.4f), radius = sunR * 1.4f, center = center)

            val planetSpecs = listOf(
                Triple(radii[0], maxR * 0.055f, Color(0xFFBCAAA4)),
                Triple(radii[1], maxR * 0.075f, Color(0xFFFFCC80)),
                Triple(radii[2], maxR * 0.095f, Color(0xFF29B6F6)),
                Triple(radii[3], maxR * 0.07f, Color(0xFFEF5350))
            )
            planetSpecs.forEachIndexed { idx, (r, pSize, pColor) ->
                val deg = Math.toRadians((orbitAngle * (1.8f - idx * 0.35f) + idx * 75f).toDouble())
                val pos = Offset(
                    x = center.x + (r * cos(deg)).toFloat(),
                    y = center.y + (r * sin(deg)).toFloat()
                )
                drawCircle(color = pColor, radius = pSize, center = pos)
            }
        }
        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun WaterCycleTvContent(media: SmartTvMedia, bobPhase: Float, orbitAngle: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF29B6F6), Color(0xFFE0F7FA))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            // Rotating sun rays + glowing sun
            val sunCenter = Offset(size.width * 0.80f, size.height * 0.25f)
            val sunR = 11f * u
            for (i in 0 until 8) {
                val deg = Math.toRadians((orbitAngle * 0.6f + i * 45f).toDouble())
                drawLine(
                    color = Color(0xFFFFF59D).copy(alpha = 0.72f),
                    start = Offset(
                        sunCenter.x + (sunR * 1.25f * cos(deg)).toFloat(),
                        sunCenter.y + (sunR * 1.25f * sin(deg)).toFloat()
                    ),
                    end = Offset(
                        sunCenter.x + (sunR * 1.85f * cos(deg)).toFloat(),
                        sunCenter.y + (sunR * 1.85f * sin(deg)).toFloat()
                    ),
                    strokeWidth = (1.6f * u).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = Color(0xFFFFEE58).copy(alpha = 0.35f), radius = sunR * 1.4f, center = sunCenter)
            drawCircle(color = Color(0xFFFFD600), radius = sunR, center = sunCenter)

            // Sea / river with gentle wave crest
            val waterTop = size.height * 0.68f
            val wavePath = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, waterTop)
                val step = size.width / 8f
                for (i in 0..8) {
                    val x = i * step
                    val y = waterTop + sin(i * 1.1f + bobPhase * Math.PI * 2.0).toFloat() * (2.5f * u)
                    lineTo(x, y)
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(wavePath, color = Color(0xFF0277BD))

            // Cloud
            val cloudY = size.height * 0.24f + bobPhase * 3.5f * u
            val cx = size.width * 0.24f
            drawCircle(Color(0xFFCFD8DC), 11f * u, Offset(cx + 12f * u, cloudY + 2f * u))
            drawCircle(Color.White, 12f * u, Offset(cx, cloudY))
            drawCircle(Color.White, 14f * u, Offset(cx + 12f * u, cloudY - 4f * u))
            drawCircle(Color.White, 11f * u, Offset(cx + 25f * u, cloudY))

            // Rain drops
            for (i in 0..5) {
                val dropX = cx - 2f * u + i * 5.8f * u
                val dropY = cloudY + 13f * u + ((bobPhase * 22f * u + i * 5.5f * u) % (26f * u))
                drawLine(
                    color = Color(0xFF01579B),
                    start = Offset(dropX, dropY),
                    end = Offset(dropX - 1.5f * u, dropY + 5.5f * u),
                    strokeWidth = (1.6f * u).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }

            // Smooth rising wavy evaporation curves
            for (i in 0..2) {
                val baseX = size.width * 0.60f + i * 13f * u
                val shift = bobPhase * 10f * u
                val vaporPath = Path().apply {
                    val startY = size.height * 0.65f - shift * 0.35f
                    moveTo(baseX, startY)
                    quadraticTo(baseX - 4f * u, startY - 9f * u, baseX, startY - 18f * u)
                    quadraticTo(baseX + 4f * u, startY - 27f * u, baseX - 2f * u, startY - 35f * u)
                }
                drawPath(
                    path = vaporPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = (1.8f * u).coerceAtLeast(2f), cap = StrokeCap.Round)
                )
            }

            // Subtle rotating cycle arc indicator in center
            val arcCenter = Offset(size.width * 0.50f, size.height * 0.44f)
            val arcRadius = 11f * u
            drawArc(
                color = Color.White.copy(alpha = 0.72f),
                startAngle = orbitAngle,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(arcCenter.x - arcRadius, arcCenter.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = (1.8f * u).coerceAtLeast(2f), cap = StrokeCap.Round)
            )
            val tipRad = Math.toRadians((orbitAngle + 220f).toDouble())
            val tip = Offset(
                arcCenter.x + (arcRadius * cos(tipRad)).toFloat(),
                arcCenter.y + (arcRadius * sin(tipRad)).toFloat()
            )
            drawCircle(color = TurmericGold, radius = 2.6f * u, center = tip)
        }

        // Crisp Marathi cycle labels
        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 28.dp)
        ) {
            Text(
                text = "२. ढग • ३. पाऊस",
                color = Color(0xFF01579B),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 8.dp, top = 16.dp)
        ) {
            Text(
                text = "१. बाष्पीभवन ↑",
                color = Color(0xFF006064),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun PhotosynthesisTvContent(media: SmartTvMedia, bobPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFB3E5FC), Color(0xFFE8F5E9), Color(0xFFC8E6C9))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            val groundY = size.height * 0.68f
            // Soil strip
            drawRect(
                color = Color(0xFF6D4C41),
                topLeft = Offset(0f, groundY),
                size = Size(size.width, size.height - groundY)
            )
            // Sun + animated rays toward leaves
            val sunCenter = Offset(size.width * 0.82f, size.height * 0.22f)
            drawCircle(color = Color(0xFFFFEE58).copy(alpha = 0.45f), radius = 15f * u, center = sunCenter)
            drawCircle(color = Color(0xFFFFC107), radius = 10f * u, center = sunCenter)
            for (i in 0..2) {
                val endX = size.width * (0.48f + i * 0.06f)
                val endY = size.height * (0.36f + i * 0.04f)
                drawLine(
                    color = Color(0xFFFFD54F).copy(alpha = 0.5f + bobPhase * 0.35f),
                    start = Offset(sunCenter.x - 6f * u, sunCenter.y + 6f * u),
                    end = Offset(endX, endY),
                    strokeWidth = (1.6f * u).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }

            // Plant roots, stem, leaves
            val stemX = size.width * 0.50f
            val sway = (bobPhase - 0.5f) * 2.5f * u
            drawLine(Color(0xFFD7CCC8), Offset(stemX, groundY), Offset(stemX - 11f * u, groundY + 15f * u), (2f * u).coerceAtLeast(2f))
            drawLine(Color(0xFFD7CCC8), Offset(stemX, groundY), Offset(stemX + 11f * u, groundY + 16f * u), (2f * u).coerceAtLeast(2f))
            drawLine(
                color = Color(0xFF2E7D32),
                start = Offset(stemX, groundY),
                end = Offset(stemX + sway, size.height * 0.28f),
                strokeWidth = (3.8f * u).coerceAtLeast(4f),
                cap = StrokeCap.Round
            )
            drawOval(Color(0xFF43A047), Offset(stemX - 24f * u + sway * 0.5f, size.height * 0.42f), Size(24f * u, 11f * u))
            drawOval(Color(0xFF388E3C), Offset(stemX + 1f * u + sway * 0.5f, size.height * 0.36f), Size(25f * u, 12f * u))

            // Rising Oxygen bubbles from left leaf
            for (i in 0..3) {
                val bx = stemX - 16f * u + (i % 2) * 7f * u
                val by = size.height * 0.42f - ((bobPhase * 22f * u + i * 7f * u) % (22f * u))
                drawCircle(color = Color(0xFF00ACC1).copy(alpha = 0.85f), radius = 2.8f * u, center = Offset(bx, by))
            }
            // Rising blue water droplets from roots
            for (i in 0..1) {
                val wx = stemX + (if (i == 0) -3f * u else 3f * u)
                val wy = groundY + 6f * u - ((bobPhase * 18f * u + i * 8f * u) % (18f * u))
                drawCircle(color = Color(0xFF1E88E5), radius = 2.4f * u, center = Offset(wx, wy))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 8.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("☀️ सूर्यप्रकाश", "💧 पाणी + CO₂", "🌬️ ऑक्सिजन (O₂)").forEach { label ->
                Surface(color = Color.White.copy(alpha = 0.88f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = label,
                        color = Color(0xFF1B5E20),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun DayNightTvContent(media: SmartTvMedia, orbitAngle: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF0D1B2A), Color(0xFF1B263B), Color(0xFF0288D1), Color(0xFFFFD54F))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            // Stars on night side
            val stars = listOf(
                Offset(0.10f, 0.28f), Offset(0.22f, 0.18f), Offset(0.15f, 0.56f),
                Offset(0.28f, 0.44f), Offset(0.08f, 0.72f), Offset(0.32f, 0.70f)
            )
            stars.forEachIndexed { idx, p ->
                val pulse = 0.55f + 0.45f * sin(Math.toRadians((orbitAngle * 2f + idx * 55f).toDouble())).toFloat()
                drawCircle(
                    color = Color.White.copy(alpha = pulse),
                    radius = (1.6f * u).coerceAtLeast(1.8f),
                    center = Offset(size.width * p.x, size.height * p.y)
                )
            }
            // Crescent moon on left
            val moonC = Offset(size.width * 0.16f, size.height * 0.34f)
            drawCircle(color = Color(0xFFFFF8E1), radius = 8f * u, center = moonC)
            drawCircle(color = Color(0xFF122031), radius = 7f * u, center = Offset(moonC.x + 3.2f * u, moonC.y - 1.5f * u))

            // Sun on right
            val sunC = Offset(size.width * 0.85f, size.height * 0.44f)
            drawCircle(color = Color(0xFFFFF59D).copy(alpha = 0.4f), radius = 18f * u, center = sunC)
            drawCircle(color = Color(0xFFFFC107), radius = 12f * u, center = sunC)

            // Half-lit Earth rotating in the center
            val earthC = Offset(size.width * 0.50f, size.height * 0.46f)
            val earthR = 23f * u
            // Day hemisphere (right)
            drawArc(
                color = Color(0xFF29B6F6),
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(earthC.x - earthR, earthC.y - earthR),
                size = Size(earthR * 2f, earthR * 2f)
            )
            // Night hemisphere (left)
            drawArc(
                color = Color(0xFF1A237E),
                startAngle = 90f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(earthC.x - earthR, earthC.y - earthR),
                size = Size(earthR * 2f, earthR * 2f)
            )
            // Axis line
            drawLine(
                color = Color.White.copy(alpha = 0.7f),
                start = Offset(earthC.x - 4f * u, earthC.y - earthR - 6f * u),
                end = Offset(earthC.x + 4f * u, earthC.y + earthR + 6f * u),
                strokeWidth = (1.4f * u).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            // Rotating equator marker
            val eqDeg = Math.toRadians(orbitAngle.toDouble())
            val dotX = earthC.x + (earthR * 0.75f * sin(eqDeg)).toFloat()
            val dotColor = if (dotX >= earthC.x) Color(0xFFFFEB3B) else Color(0xFF90CAF9)
            drawCircle(color = dotColor, radius = 3.2f * u, center = Offset(dotX, earthC.y))
        }

        Surface(
            color = Color.Black.copy(alpha = 0.48f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 30.dp)
        ) {
            Text("🌙 रात्र (Night)", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }
        Surface(
            color = Color.White.copy(alpha = 0.88f),
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 30.dp)
        ) {
            Text("☀️ दिवस (Day)", color = Color(0xFFE65100), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
        }

        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun PlantPartsTvContent(media: SmartTvMedia, bobPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            val groundY = size.height * 0.66f
            // Soil
            drawRect(
                color = Color(0xFF6D4C41),
                topLeft = Offset(0f, groundY),
                size = Size(size.width, size.height - groundY)
            )
            // Roots
            val rootX = size.width * 0.64f
            drawLine(Color(0xFFD7CCC8), Offset(rootX, groundY), Offset(rootX - 12f * u, groundY + 18f * u), (2f * u).coerceAtLeast(2.5f))
            drawLine(Color(0xFFD7CCC8), Offset(rootX, groundY), Offset(rootX + 12f * u, groundY + 20f * u), (2f * u).coerceAtLeast(2.5f))
            drawLine(Color(0xFFD7CCC8), Offset(rootX, groundY), Offset(rootX, groundY + 22f * u), (2f * u).coerceAtLeast(2.5f))
            // Stem
            val sway = (bobPhase - 0.5f) * 3f * u
            drawLine(
                color = Color(0xFF2E7D32),
                start = Offset(rootX, groundY),
                end = Offset(rootX + sway, size.height * 0.24f),
                strokeWidth = (3.8f * u).coerceAtLeast(4f)
            )
            // Leaves
            drawOval(Color(0xFF43A047), Offset(rootX - 24f * u + sway * 0.5f, size.height * 0.42f), Size(24f * u, 11f * u))
            drawOval(Color(0xFF43A047), Offset(rootX + 1f * u + sway * 0.5f, size.height * 0.36f), Size(25f * u, 12f * u))
            // Flower
            val fx = rootX + sway
            val fy = size.height * 0.22f
            for (angle in 0 until 360 step 60) {
                val rad = Math.toRadians(angle.toDouble())
                drawCircle(
                    color = Color(0xFFFF7043),
                    radius = 6.5f * u,
                    center = Offset(fx + (8.5f * u * cos(rad)).toFloat(), fy + (8.5f * u * sin(rad)).toFloat())
                )
            }
            drawCircle(color = Color(0xFFFFD54F), radius = 5.5f * u, center = Offset(fx, fy))
        }
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("फूल • Flower", "पान • Leaf", "खोड • Stem", "मूळ • Root").forEach {
                Surface(color = Color.White.copy(alpha = 0.86f), shape = RoundedCornerShape(6.dp)) {
                    Text(it, color = Color(0xFF1B5E20), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
        }
        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun ShivajiFortTvContent(media: SmartTvMedia, bobPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFF6F00), Color(0xFFFFB74D), Color(0xFFFFE0B2))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            // Rising golden sun
            drawCircle(
                color = Color(0xFFFFF59D).copy(alpha = 0.9f),
                radius = 22f * u,
                center = Offset(size.width * 0.5f, size.height * 0.44f)
            )
            // Sahyadri hills & Raigad fort silhouette
            val hillPath = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.62f)
                lineTo(size.width * 0.18f, size.height * 0.48f)
                lineTo(size.width * 0.28f, size.height * 0.48f)
                lineTo(size.width * 0.28f, size.height * 0.40f)
                lineTo(size.width * 0.38f, size.height * 0.40f)
                lineTo(size.width * 0.38f, size.height * 0.46f)
                lineTo(size.width * 0.62f, size.height * 0.46f)
                lineTo(size.width * 0.62f, size.height * 0.39f)
                lineTo(size.width * 0.72f, size.height * 0.39f)
                lineTo(size.width * 0.76f, size.height * 0.52f)
                lineTo(size.width, size.height * 0.60f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(hillPath, color = Color(0xFF4E342E))

            // Flagpole & fluttering Bhagwa flag
            val poleX = size.width * 0.67f
            val poleTopY = size.height * 0.20f
            drawLine(Color(0xFF212121), Offset(poleX, size.height * 0.39f), Offset(poleX, poleTopY), (2f * u).coerceAtLeast(2.5f))
            val flutter = bobPhase * 4f * u
            val flagPath = Path().apply {
                moveTo(poleX, poleTopY)
                lineTo(poleX + 18f * u, poleTopY + 3f * u + flutter * 0.3f)
                lineTo(poleX + 10f * u, poleTopY + 6.5f * u)
                lineTo(poleX + 17f * u, poleTopY + 11f * u - flutter * 0.3f)
                lineTo(poleX, poleTopY + 10f * u)
                close()
            }
            drawPath(flagPath, color = Color(0xFFE65100))
        }
        TvBottomCaption(
            titleMr = media.titleMr,
            titleEn = media.titleEn,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun FlashcardTvContent(media: SmartTvMedia, bobPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF3E0), Color(0xFFE0F7FA))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = media.emojiIcon.ifBlank { "✨" },
                fontSize = (54 + (bobPhase * 5)).sp
            )
            Text(
                text = media.titleEn,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = PeacockTeal,
                maxLines = 1
            )
            Text(
                text = media.titleMr,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = SaffronPrimary,
                maxLines = 1
            )
            if (media.subtitle.isNotBlank()) {
                Text(
                    text = media.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF455A64),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MathEquationTvContent(media: SmartTvMedia) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E4D3B))
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = media.titleMr,
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFFFE082),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (media.mathExpression.isNotBlank()) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = media.mathExpression,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            media.bulletPoints.take(2).forEach { line ->
                Text(
                    text = "• $line",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun NotebookReviewTvContent(media: SmartTvMedia) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(colors = listOf(Color(0xFF004D40), Color(0xFF00695C)))
            )
            .padding(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TurmericGold, modifier = Modifier.size(18.dp))
                Text(media.titleMr, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            }
            Text(
                media.titleEn,
                color = TurmericGold,
                style = MaterialTheme.typography.labelLarge
            )
            media.bulletPoints.take(3).forEach { tip ->
                Text(
                    text = "✓ $tip",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LessonSummaryBoard(media: SmartTvMedia) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(colors = listOf(Color(0xFF102A43), Color(0xFF006D77)))
            )
            .padding(top = 24.dp, start = 12.dp, end = 12.dp, bottom = 10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${media.emojiIcon} ${media.titleMr}",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = media.titleEn,
                color = Color(0xFFFFD166),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            media.bulletPoints.take(3).forEach { point ->
                Text(
                    text = "• $point",
                    color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvBottomCaption(
    titleMr: String,
    titleEn: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Black.copy(alpha = 0.62f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titleMr,
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = titleEn,
                color = TurmericGold,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
