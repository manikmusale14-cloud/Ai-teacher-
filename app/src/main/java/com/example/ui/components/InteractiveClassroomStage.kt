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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SmartTvMedia
import com.example.data.SmartTvVisualType
import com.example.data.TeacherGesture
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold
import com.example.voice.MouthViseme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val SCENE_ASPECT = 1264f / 848f

// Exact normalized coordinates of the blank off-white screen inside img_scene_base.jpg (1264x848)
private const val BOARD_LEFT = 0.3457f
private const val BOARD_RIGHT = 0.9589f
private const val BOARD_TOP_LEFT = 0.1498f
private const val BOARD_TOP_RIGHT = 0.0932f
private const val BOARD_BOT_RIGHT = 0.7972f
private const val BOARD_BOT_LEFT = 0.7488f

/**
 * Full-width classroom stage replicating the sunlit Indian classroom & interactive Smartboard
 * scene with AI Teacher standing on the left pointing a stylus in front of the live animated board,
 * complete with real-time lip-sync mouth frames and natural periodic eye blinking.
 */
@Composable
fun InteractiveClassroomStage(
    media: SmartTvMedia,
    gesture: TeacherGesture,
    isSpeaking: Boolean,
    isListening: Boolean,
    isLoadingLesson: Boolean,
    mouthViseme: MouthViseme,
    modifier: Modifier = Modifier
) {
    // Natural periodic blinking loop (every 3.0 - 4.5s for ~135ms)
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3000L, 4501L))
            isBlinking = true
            delay(135L)
            isBlinking = false
        }
    }

    val activeSceneRes = when {
        isBlinking -> R.drawable.img_scene_blink
        !isSpeaking -> R.drawable.img_scene_closed
        mouthViseme == MouthViseme.OPEN_WIDE || mouthViseme == MouthViseme.ROUND_O -> R.drawable.img_scene_open
        mouthViseme == MouthViseme.HALF_OPEN -> R.drawable.img_scene_base
        else -> R.drawable.img_scene_closed
    }

    val infinite = rememberInfiniteTransition(label = "stage_board_anim")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing)),
        label = "orbit"
    )
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val flowPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing)),
        label = "flow"
    )

    val statusColor = when {
        isListening -> SaffronPrimary
        gesture == TeacherGesture.PRAISING -> PraiseGreen
        isSpeaking -> PeacockTeal
        gesture == TeacherGesture.THINKING -> TurmericGold
        else -> PeacockTeal
    }
    val statusIcon = when {
        isListening -> Icons.Rounded.Hearing
        gesture == TeacherGesture.PRAISING -> Icons.Rounded.AutoAwesome
        gesture == TeacherGesture.THINKING -> Icons.Rounded.Psychology
        else -> Icons.Rounded.RecordVoiceOver
    }
    val statusText = when {
        isListening -> "ऐकत आहे"
        gesture == TeacherGesture.PRAISING -> "शाब्बास!"
        gesture == TeacherGesture.THINKING -> "विचार..."
        isSpeaking -> "बोलत आहे"
        else -> "AI Teacher"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SCENE_ASPECT)
            .clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .testTag("interactive_classroom_stage")
    ) {
        val fullW = constraints.maxWidth.toFloat()
        val fullH = constraints.maxHeight.toFloat()

        // 1. Base classroom scene with lip-synced & blinking AI Teacher on the left
        Image(
            painter = painterResource(id = activeSceneRes),
            contentDescription = "AI Teacher Classroom Scene",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Live animated Smartboard clipped cleanly to the exact trapezoidal inner bezel
        val boardClipShape = remember {
            GenericShape { size, _ ->
                moveTo(0f, size.height * ((BOARD_TOP_LEFT - BOARD_TOP_RIGHT) / (BOARD_BOT_RIGHT - BOARD_TOP_RIGHT)))
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height * ((BOARD_BOT_LEFT - BOARD_TOP_RIGHT) / (BOARD_BOT_RIGHT - BOARD_TOP_RIGHT)))
                close()
            }
        }
        val bx = (fullW * BOARD_LEFT).roundToInt()
        val by = (fullH * BOARD_TOP_RIGHT).roundToInt()
        val bw = maxWidth * (BOARD_RIGHT - BOARD_LEFT)
        val bh = maxHeight * (BOARD_BOT_RIGHT - BOARD_TOP_RIGHT)

        Box(
            modifier = Modifier
                .offset { IntOffset(bx, by) }
                .width(bw)
                .height(bh)
                .clip(boardClipShape)
                .background(Color(0xFFF6FAFC))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp, bottom = 6.dp, start = 4.dp, end = 4.dp)
            ) {
                // Windowed Smartboard title bar (● ● ●  ...  — ▢ ×) matching reference screenshot
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFFF6B6B)))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFFFC107)))
                        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF4CAF50)))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = media.titleMr.ifBlank { "AI Teacher स्मार्ट बोर्ड" },
                            color = Color(0xFF334155),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Minimize, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(8.dp))
                        Icon(Icons.Rounded.CropSquare, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(7.dp))
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(8.dp))
                    }
                }

                // Live dual-panel Smartboard content area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    when {
                        media.isGeneratingImage -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = PeacockTeal, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(4.dp))
                                Text("AI चित्र तयार होत आहे...", color = Color(0xFF1E293B), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        isLoadingLesson -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = SaffronPrimary, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(4.dp))
                                Text("AI Teacher उत्तर तयार करत आहेत...", color = Color(0xFF1E293B), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        else -> {
                            AnimatedContent(
                                targetState = media,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "smartboard_topic"
                            ) { state ->
                                when (state.visualType) {
                                    SmartTvVisualType.AI_IMAGE,
                                    SmartTvVisualType.UPLOADED_PAGE -> {
                                        if (state.aiBitmap != null) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.White)
                                            ) {
                                                Image(
                                                    bitmap = state.aiBitmap.asImageBitmap(),
                                                    contentDescription = state.titleMr.ifBlank { state.titleEn },
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            DualSolarPlantBoard(state, orbitAngle, bobPhase)
                                        }
                                    }

                                    SmartTvVisualType.DIAGRAM_WATER_CYCLE ->
                                        DualWaterCycleBoard(state, flowPhase, bobPhase, orbitAngle)

                                    SmartTvVisualType.DIAGRAM_PHOTOSYNTHESIS,
                                    SmartTvVisualType.DIAGRAM_PLANT_PARTS ->
                                        DualPlantScienceBoard(state, bobPhase, flowPhase)

                                    SmartTvVisualType.DIAGRAM_DAY_NIGHT ->
                                        DualDayNightBoard(state, orbitAngle)

                                    SmartTvVisualType.HISTORY_SHIVAJI_FORT ->
                                        DualHistoryFortBoard(state, bobPhase, orbitAngle)

                                    SmartTvVisualType.MATH_EQUATION ->
                                        DualMathBoard(state)

                                    SmartTvVisualType.FLASHCARD ->
                                        DualFlashcardBoard(state, bobPhase)

                                    SmartTvVisualType.NOTEBOOK_REVIEW ->
                                        DualInfoSummaryBoard(state, Color(0xFF00695C))

                                    SmartTvVisualType.DIAGRAM_SOLAR_SYSTEM,
                                    SmartTvVisualType.LESSON_SUMMARY ->
                                        DualSolarPlantBoard(state, orbitAngle, bobPhase)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. AI Teacher's pointing forearm, bangle, hand & silver stylus overlaid IN FRONT of the board!
        Image(
            painter = painterResource(id = R.drawable.img_scene_hand_overlay),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 4. Compact status & speaking pill tucked cleanly in bottom-left corner (unobstructive)
        Surface(
            color = statusColor.copy(alpha = 0.92f),
            shape = RoundedCornerShape(50),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 7.dp)
                .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(50))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = statusText,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (isSpeaking) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(5f, 9f, 6f).forEachIndexed { idx, base ->
                            val s = 0.45f + 0.55f * ((sin(flowPhase * 6f * PI + idx * 1.4).toFloat() + 1f) * 0.5f)
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height((base * s).dp)
                                    .clip(CircleShape)
                                    .background(TurmericGold)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Signature dual-panel board matching the user's reference screenshot:
 * Left rounded space scene (Sun, glowing orbits, ringed Saturn, striped Jupiter, Earth)
 * Right clean white plant diagram (Sunbeams, swaying green plant, branching soil roots, callout lines).
 */
@Composable
private fun DualSolarPlantBoard(
    media: SmartTvMedia,
    orbitAngle: Float,
    bobPhase: Float
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Left panel: Solar System space canvas + comet/earth footer
        Column(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.76f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A2A5E), Color(0xFF283F7D), Color(0xFF18224A))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val u = size.minDimension * 0.01f
                    // Sun peeking from left edge (same to same!)
                    val sunC = Offset(-w * 0.06f, h * 0.50f)
                    drawCircle(Color(0xFFFFCA28).copy(alpha = 0.28f), 40f * u, sunC)
                    drawCircle(Color(0xFFFFD54F), 30f * u, sunC)
                    drawCircle(Color(0xFFFFEE58), 22f * u, sunC)

                    // Stars
                    listOf(0.55f to 0.14f, 0.80f to 0.20f, 0.72f to 0.82f, 0.92f to 0.65f, 0.44f to 0.85f).forEachIndexed { idx, (fx, fy) ->
                        val a = 0.45f + 0.55f * ((sin(orbitAngle * PI / 45.0 + idx).toFloat() + 1f) * 0.5f)
                        drawCircle(Color.White.copy(alpha = a), 1.4f * u, Offset(w * fx, h * fy))
                    }

                    // Elliptical glowing orbits
                    val rxList = listOf(0.28f, 0.42f, 0.58f, 0.74f, 0.90f)
                    rxList.forEach { rxF ->
                        val rx = w * rxF
                        val ry = h * (rxF * 0.66f)
                        drawOval(
                            color = Color(0xFFB3E5FC).copy(alpha = 0.30f),
                            topLeft = Offset(sunC.x - rx, sunC.y - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(width = 1.1f)
                        )
                    }

                    // Small inner planets + Jupiter + ringed Saturn + Neptune
                    val pDeg = { idx: Int -> Math.toRadians((orbitAngle * (0.35f - idx * 0.05f) - 18f + idx * 14f).toDouble()) }
                    // Mercury
                    drawCircle(Color(0xFFFFCC80), 4f * u, Offset(w * 0.26f, h * 0.46f + (bobPhase - 0.5f) * 4f * u))
                    // Mars
                    drawCircle(Color(0xFFEF6C00), 4.8f * u, Offset(w * 0.35f, h * 0.43f - (bobPhase - 0.5f) * 3f * u))
                    // Jupiter (striped!)
                    val jPos = Offset(w * 0.51f, h * 0.50f + sin(pDeg(2)).toFloat() * 4f * u)
                    drawCircle(Color(0xFFD99B66), 9.5f * u, jPos)
                    drawLine(Color(0xFFA1633B), Offset(jPos.x - 8f * u, jPos.y - 2f * u), Offset(jPos.x + 8f * u, jPos.y - 2f * u), 2f)
                    drawLine(Color(0xFFECE0D1), Offset(jPos.x - 8f * u, jPos.y + 2f * u), Offset(jPos.x + 8f * u, jPos.y + 2f * u), 1.8f)
                    // Saturn with ring
                    val sPos = Offset(w * 0.65f, h * 0.25f + (bobPhase - 0.5f) * 3f * u)
                    drawOval(
                        color = Color(0xFFFFE082).copy(alpha = 0.78f),
                        topLeft = Offset(sPos.x - 13f * u, sPos.y - 3.6f * u),
                        size = Size(26f * u, 7.2f * u),
                        style = Stroke(width = 2.2f)
                    )
                    drawCircle(Color(0xFFE6C27A), 7f * u, sPos)
                    // Blue Uranus / Earth
                    drawCircle(Color(0xFF4FC3F7), 6.5f * u, Offset(w * 0.85f, h * 0.32f))
                    drawCircle(Color(0xFF29B6F6), 5.8f * u, Offset(w * 0.77f, h * 0.72f))
                }
            }
            // Bottom mini strip: comet → earth visual cue + short Marathi lines
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.24f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.fillMaxWidth(0.9f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFFFFD54F)))
                    Text(
                        text = media.titleMr.ifBlank { "सूर्यमाला व विज्ञान" },
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Canvas(modifier = Modifier.weight(0.45f).fillMaxHeight()) {
                    val u = size.minDimension * 0.01f
                    // Comet
                    drawCircle(Color(0xFFFFB74D), 18f * u, Offset(size.width * 0.25f, size.height * 0.55f))
                    drawLine(Color(0xFF455A64), Offset(size.width * 0.42f, size.height * 0.55f), Offset(size.width * 0.62f, size.height * 0.55f), 1.6f)
                    // Earth
                    val ec = Offset(size.width * 0.78f, size.height * 0.55f)
                    drawCircle(Color(0xFF4FC3F7), 22f * u, ec)
                    drawCircle(Color(0xFF66BB6A), 10f * u, Offset(ec.x - 5f * u, ec.y - 3f * u))
                }
            }
        }

        // Right panel: Clean sunlit plant diagram with soil roots & callout bars
        Box(
            modifier = Modifier
                .weight(0.44f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFFBFEFF))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val u = size.minDimension * 0.01f
                val groundY = h * 0.72f

                // Soil base
                drawRect(color = Color(0xFF8D6E63), topLeft = Offset(0f, groundY), size = Size(w, h - groundY))
                drawRect(color = Color(0xFF6D4C41).copy(alpha = 0.45f), topLeft = Offset(0f, groundY + (h - groundY) * 0.4f), size = Size(w, (h - groundY) * 0.6f))
                // Grass tufts
                for (i in 0..8) {
                    val gx = w * (0.06f + i * 0.11f)
                    drawLine(Color(0xFF558B2F), Offset(gx, groundY), Offset(gx - 2f, groundY - 6f), 1.6f)
                    drawLine(Color(0xFF689F38), Offset(gx, groundY), Offset(gx + 2f, groundY - 5f), 1.6f)
                }

                // Sun in upper-right + gentle animated rays
                val sunC = Offset(w * 0.80f, h * 0.18f)
                drawCircle(Color(0xFFFFEE58).copy(alpha = 0.4f), 16f * u, sunC)
                drawCircle(Color(0xFFFFD54F), 11f * u, sunC)
                for (i in 0..2) {
                    val start = Offset(sunC.x - (6f + i * 4f) * u, sunC.y + (8f + i * 3f) * u)
                    val end = Offset(w * (0.56f - i * 0.05f), h * (0.34f + i * 0.04f))
                    drawLine(
                        color = Color(0xFFFFB300).copy(alpha = 0.55f + bobPhase * 0.35f),
                        start = start,
                        end = end,
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }

                // Roots branching into soil
                val stemX = w * 0.50f
                val sway = (bobPhase - 0.5f) * 2.5f * u
                listOf(-18f to 22f, -10f to 28f, 0f to 30f, 11f to 26f, 20f to 20f).forEach { (dx, dy) ->
                    drawLine(Color(0xFFD7CCC8), Offset(stemX, groundY), Offset(stemX + dx * u, groundY + dy * u), 2.2f, cap = StrokeCap.Round)
                }

                // Stem
                drawLine(Color(0xFF388E3C), Offset(stemX, groundY), Offset(stemX + sway, h * 0.30f), 4f, cap = StrokeCap.Round)
                // Leaves
                drawOval(Color(0xFF66BB6A), Offset(stemX - 24f * u + sway * 0.5f, h * 0.48f), Size(23f * u, 11f * u))
                drawOval(Color(0xFF43A047), Offset(stemX + 1f * u + sway * 0.5f, h * 0.44f), Size(24f * u, 11f * u))
                drawOval(Color(0xFF66BB6A), Offset(stemX - 21f * u + sway * 0.7f, h * 0.33f), Size(20f * u, 10f * u))
                drawOval(Color(0xFF4CAF50), Offset(stemX + 1f * u + sway * 0.7f, h * 0.30f), Size(21f * u, 10f * u))
                // Top sprout leaf
                drawOval(Color(0xFF81C784), Offset(stemX - 6f * u + sway, h * 0.21f), Size(14f * u, 12f * u))

                // Subtle callout label bars (clean like the screenshot)
                val barColor = Color(0xFF90A4AE).copy(alpha = 0.65f)
                drawLine(barColor, Offset(w * 0.08f, h * 0.20f), Offset(w * 0.38f, h * 0.20f), 4f, cap = StrokeCap.Round)
                drawLine(barColor, Offset(w * 0.08f, h * 0.26f), Offset(w * 0.32f, h * 0.26f), 4f, cap = StrokeCap.Round)
                drawLine(barColor, Offset(w * 0.72f, h * 0.50f), Offset(w * 0.94f, h * 0.50f), 4f, cap = StrokeCap.Round)
                drawLine(barColor, Offset(w * 0.72f, h * 0.56f), Offset(w * 0.90f, h * 0.56f), 4f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun DualWaterCycleBoard(
    media: SmartTvMedia,
    flowPhase: Float,
    bobPhase: Float,
    orbitAngle: Float
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0D47A1), Color(0xFF29B6F6), Color(0xFFE0F7FA))))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val u = size.minDimension * 0.01f
                val sunC = Offset(size.width * 0.82f, size.height * 0.22f)
                drawCircle(Color(0xFFFFEE58).copy(alpha = 0.38f), 17f * u, sunC)
                drawCircle(Color(0xFFFFC107), 11f * u, sunC)
                // Ocean wave
                val waterTop = size.height * 0.72f
                val wave = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, waterTop)
                    for (i in 0..8) {
                        val x = size.width * i / 8f
                        val y = waterTop + sin(i * 1.1f + flowPhase * 2f * PI).toFloat() * 3f * u
                        lineTo(x, y)
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(wave, Color(0xFF0277BD))
                // Cloud
                val cx = size.width * 0.24f + (bobPhase - 0.5f) * 6f * u
                val cy = size.height * 0.22f
                drawCircle(Color.White, 12f * u, Offset(cx, cy))
                drawCircle(Color.White, 14f * u, Offset(cx + 12f * u, cy - 4f * u))
                drawCircle(Color.White, 11f * u, Offset(cx + 24f * u, cy))
                // Rain drops
                for (i in 0..4) {
                    val rx = cx - 2f * u + i * 6f * u
                    val ry = cy + 14f * u + ((flowPhase * 42f * u + i * 9f * u) % (42f * u))
                    drawLine(Color(0xFF01579B), Offset(rx, ry), Offset(rx - 1.5f * u, ry + 6f * u), 2f, cap = StrokeCap.Round)
                }
                // Rising wavy vapor arrows
                for (i in 0..2) {
                    val vx = size.width * 0.60f + i * 12f * u
                    val vy = size.height * 0.68f - ((flowPhase * 34f * u + i * 10f * u) % (34f * u))
                    val p = Path().apply {
                        moveTo(vx, vy + 10f * u)
                        quadraticTo(vx - 4f * u, vy + 4f * u, vx, vy - 4f * u)
                    }
                    drawPath(p, Color.White.copy(alpha = 0.9f), style = Stroke(2f, cap = StrokeCap.Round))
                    drawCircle(Color(0xFFFFF59D), 2f * u, Offset(vx, vy - 6f * u))
                }
                // Subtle rotating cycle arc
                drawArc(
                    Color.White.copy(alpha = 0.65f),
                    startAngle = orbitAngle,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.41f, size.height * 0.36f),
                    size = Size(20f * u, 20f * u),
                    style = Stroke(1.8f, cap = StrokeCap.Round)
                )
            }
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "बाष्पीभवन व जलचक्र" },
            subtitle = media.subtitle,
            bullets = media.bulletPoints.ifEmpty { listOf("पाणी तापून वाफ होते", "वाफ वर जाऊन ढग बनतात", "ढगांमधून पाऊस पडतो") },
            accent = Color(0xFF0288D1),
            modifier = Modifier.weight(0.44f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualPlantScienceBoard(media: SmartTvMedia, bobPhase: Float, flowPhase: Float) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFB3E5FC), Color(0xFFE8F5E9), Color(0xFFA5D6A7))))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val u = size.minDimension * 0.01f
                val groundY = size.height * 0.72f
                drawRect(Color(0xFF6D4C41), Offset(0f, groundY), Size(size.width, size.height - groundY))
                val sunC = Offset(size.width * 0.80f, size.height * 0.20f)
                drawCircle(Color(0xFFFFC107), 12f * u, sunC)
                val sx = size.width * 0.48f
                val sway = (bobPhase - 0.5f) * 3f * u
                drawLine(Color(0xFFD7CCC8), Offset(sx, groundY), Offset(sx - 14f * u, groundY + 18f * u), 2f)
                drawLine(Color(0xFFD7CCC8), Offset(sx, groundY), Offset(sx + 14f * u, groundY + 18f * u), 2f)
                drawLine(Color(0xFF2E7D32), Offset(sx, groundY), Offset(sx + sway, size.height * 0.24f), 4f, cap = StrokeCap.Round)
                drawOval(Color(0xFF43A047), Offset(sx - 26f * u + sway * 0.5f, size.height * 0.44f), Size(25f * u, 12f * u))
                drawOval(Color(0xFF388E3C), Offset(sx + 1f * u + sway * 0.5f, size.height * 0.36f), Size(26f * u, 12f * u))
                for (i in 0..3) {
                    val by = size.height * 0.42f - ((flowPhase * 32f * u + i * 8f * u) % (32f * u))
                    drawCircle(Color(0xFF00ACC1), 2.8f * u, Offset(sx - 14f * u + i * 8f * u, by))
                }
            }
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "वनस्पती व प्रकाशसंश्लेषण" },
            subtitle = media.subtitle,
            bullets = media.bulletPoints.ifEmpty { listOf("मूळ पाणी शोषते", "पाने अन्न तयार करतात", "शुद्ध ऑक्सिजन मिळतो") },
            accent = Color(0xFF2E7D32),
            modifier = Modifier.weight(0.46f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualDayNightBoard(media: SmartTvMedia, orbitAngle: Float) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0D1B2A), Color(0xFF0288D1), Color(0xFFFFD54F))))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val u = size.minDimension * 0.01f
                drawCircle(Color(0xFFFFC107), 13f * u, Offset(size.width * 0.84f, size.height * 0.50f))
                val ec = Offset(size.width * 0.46f, size.height * 0.50f)
                val er = 26f * u
                drawArc(Color(0xFF29B6F6), -90f, 180f, true, Offset(ec.x - er, ec.y - er), Size(er * 2f, er * 2f))
                drawArc(Color(0xFF1A237E), 90f, 180f, true, Offset(ec.x - er, ec.y - er), Size(er * 2f, er * 2f))
                val dotX = ec.x + (er * 0.7f * sin(Math.toRadians(orbitAngle.toDouble()))).toFloat()
                drawCircle(if (dotX >= ec.x) Color(0xFFFFEB3B) else Color(0xFF90CAF9), 3.2f * u, Offset(dotX, ec.y))
            }
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "दिवस आणि रात्र" },
            subtitle = media.subtitle,
            bullets = media.bulletPoints.ifEmpty { listOf("पृथ्वी स्वतःभोवती फिरते", "सूर्याकडे दिवस असतो", "विरुद्ध बाजूला रात्र") },
            accent = Color(0xFF1565C0),
            modifier = Modifier.weight(0.46f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualHistoryFortBoard(media: SmartTvMedia, bobPhase: Float, orbitAngle: Float) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .weight(0.54f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFE65100), Color(0xFFFFB74D), Color(0xFFFFE0B2))))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val u = size.minDimension * 0.01f
                drawCircle(Color(0xFFFFF59D), 22f * u, Offset(size.width * 0.50f, size.height * 0.44f))
                val hill = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, size.height * 0.68f)
                    lineTo(size.width * 0.28f, size.height * 0.46f)
                    lineTo(size.width * 0.36f, size.height * 0.38f)
                    lineTo(size.width * 0.64f, size.height * 0.38f)
                    lineTo(size.width * 0.72f, size.height * 0.48f)
                    lineTo(size.width, size.height * 0.66f)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(hill, Color(0xFF4E342E))
                val px = size.width * 0.50f
                val top = size.height * 0.16f
                drawLine(Color(0xFF212121), Offset(px, size.height * 0.38f), Offset(px, top), 2.5f)
                val flutter = (bobPhase - 0.5f) * 3f * u + sin(orbitAngle * PI / 90.0).toFloat() * 1.5f * u
                val flag = Path().apply {
                    moveTo(px, top)
                    lineTo(px + 22f * u, top + 4f * u + flutter)
                    lineTo(px + 12f * u, top + 9f * u)
                    lineTo(px + 20f * u, top + 14f * u - flutter)
                    lineTo(px, top + 12f * u)
                    close()
                }
                drawPath(flag, Color(0xFFE65100))
            }
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "छत्रपती शिवाजी महाराज" },
            subtitle = media.subtitle,
            bullets = media.bulletPoints.ifEmpty { listOf("जन्म: शिवनेरी किल्ला", "राजधानी: रायगड किल्ला", "हिंदवी स्वराज्य") },
            accent = SaffronPrimary,
            modifier = Modifier.weight(0.46f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualMathBoard(media: SmartTvMedia) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1E4D3B))
                .padding(6.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("🧮 गणित फळा", color = Color(0xFFFFE082), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Surface(color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = media.mathExpression.ifBlank { "1/4 + 1/4 = 1/2" },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "सोपे गणित" },
            subtitle = media.subtitle,
            bullets = media.bulletPoints.ifEmpty { listOf("पायरी-पायरीने सोडवा", "सरावाने गणित सोपे होते") },
            accent = Color(0xFF1E4D3B),
            modifier = Modifier.weight(0.44f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualFlashcardBoard(media: SmartTvMedia, bobPhase: Float) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFF3E0), Color(0xFFE0F7FA))))
        ) {
            Text(
                text = media.emojiIcon.ifBlank { "🥭" },
                fontSize = (32 + bobPhase * 4).sp
            )
        }
        BoardBulletsPanel(
            title = media.titleMr.ifBlank { "आंबा" },
            subtitle = media.titleEn.ifBlank { "Mango" },
            bullets = media.bulletPoints.ifEmpty { listOf(media.subtitle.ifBlank { "बोला व लक्षात ठेवा" }) },
            accent = PeacockTeal,
            modifier = Modifier.weight(0.48f).fillMaxHeight()
        )
    }
}

@Composable
private fun DualInfoSummaryBoard(media: SmartTvMedia, accent: Color) {
    BoardBulletsPanel(
        title = media.titleMr.ifBlank { "आजचा पाठ" },
        subtitle = media.subtitle,
        bullets = media.bulletPoints,
        accent = accent,
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun BoardBulletsPanel(
    title: String,
    subtitle: String,
    bullets: List<String>,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            color = accent,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = Color(0xFF475569),
                fontSize = 6.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        bullets.take(3).forEach { point ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = point,
                    color = Color(0xFF1E293B),
                    fontSize = 6.8.sp,
                    lineHeight = 9.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
