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
                                    WaterCycleTvContent(state, bobPhase)
                                SmartTvVisualType.DIAGRAM_PLANT_PARTS ->
                                    PlantPartsTvContent(state, bobPhase)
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
private fun WaterCycleTvContent(media: SmartTvMedia, bobPhase: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1565C0), Color(0xFF4FC3F7), Color(0xFFE0F7FA))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = size.minDimension * 0.01f
            // Sun
            drawCircle(
                color = Color(0xFFFFEB3B),
                radius = 12f * u,
                center = Offset(size.width * 0.80f, size.height * 0.24f)
            )
            // Sea / river
            drawRoundRect(
                color = Color(0xFF0277BD),
                topLeft = Offset(0f, size.height * 0.68f),
                size = Size(size.width, size.height * 0.32f),
                cornerRadius = CornerRadius(0f, 0f)
            )
            // Cloud
            val cloudY = size.height * 0.22f + bobPhase * 4f * u
            val cx = size.width * 0.28f
            drawCircle(Color.White, 12f * u, Offset(cx, cloudY))
            drawCircle(Color.White, 14f * u, Offset(cx + 12f * u, cloudY - 4f * u))
            drawCircle(Color.White, 11f * u, Offset(cx + 25f * u, cloudY))

            // Rain drops
            for (i in 0..4) {
                val dropX = cx + i * 6.5f * u
                val dropY = cloudY + 15f * u + ((bobPhase * 18f * u + i * 5f * u) % (26f * u))
                drawLine(
                    color = Color(0xFF01579B),
                    start = Offset(dropX, dropY),
                    end = Offset(dropX - 1.5f * u, dropY + 6f * u),
                    strokeWidth = (1.6f * u).coerceAtLeast(2f)
                )
            }
            // Evaporation arrows
            for (i in 0..2) {
                val ex = size.width * 0.62f + i * 14f * u
                val ey = size.height * 0.62f - bobPhase * 12f * u
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(ex, ey + 10f * u),
                    end = Offset(ex, ey),
                    strokeWidth = (1.8f * u).coerceAtLeast(2f)
                )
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
