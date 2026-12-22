package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.TeacherGesture
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold
import com.example.voice.MouthViseme
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun TeacherAvatar(
    gesture: TeacherGesture,
    isSpeaking: Boolean,
    isListening: Boolean,
    mouthViseme: MouthViseme = MouthViseme.CLOSED,
    modifier: Modifier = Modifier
) {
    // Natural periodic eye blinking loop (every 3.1 - 4.4s for ~135ms)
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(3100L, 4401L))
            isBlinking = true
            delay(135L)
            isBlinking = false
        }
    }

    val infinite = rememberInfiniteTransition(label = "teacher_motion")

    val breathingY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (isSpeaking) -5.5f else -2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 440 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathing"
    )

    val subtleSwayX by infinite.animateFloat(
        initialValue = when {
            gesture == TeacherGesture.POINTING_TV -> -4.5f
            isSpeaking -> -2f
            else -> 0f
        },
        targetValue = when {
            gesture == TeacherGesture.POINTING_TV -> -1f
            isSpeaking -> 2f
            else -> 0f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 900 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )

    val headTilt by infinite.animateFloat(
        initialValue = when {
            isListening -> -3.8f
            gesture == TeacherGesture.POINTING_TV -> -2.6f
            gesture == TeacherGesture.PRAISING -> -3.5f
            isSpeaking -> -1.4f
            else -> -0.7f
        },
        targetValue = when {
            isListening -> 2.8f
            gesture == TeacherGesture.POINTING_TV -> 0.4f
            gesture == TeacherGesture.PRAISING -> 3.5f
            isSpeaking -> 1.6f
            else -> 0.8f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    gesture == TeacherGesture.PRAISING -> 420
                    isSpeaking -> 760
                    else -> 1600
                }
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )

    val glowScale by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isSpeaking || isListening || gesture == TeacherGesture.PRAISING) 1.07f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    // Crisp pixel-aligned drawable swap for responsive lip-sync & blinking
    val activeFrameRes = when {
        isBlinking -> R.drawable.img_gurutai_blink
        !isSpeaking -> R.drawable.img_gurutai_closed
        mouthViseme == MouthViseme.OPEN_WIDE -> R.drawable.img_gurutai_open
        mouthViseme == MouthViseme.ROUND_O -> R.drawable.img_gurutai_round
        mouthViseme == MouthViseme.HALF_OPEN -> R.drawable.img_gurutai_teacher
        else -> R.drawable.img_gurutai_closed
    }

    val ringColor = when {
        isListening -> SaffronPrimary
        gesture == TeacherGesture.PRAISING -> PraiseGreen
        isSpeaking -> PeacockTeal
        gesture == TeacherGesture.THINKING -> TurmericGold
        else -> MaterialTheme.colorScheme.outline
    }

    val badgeIcon = when {
        isListening -> Icons.Rounded.Hearing
        gesture == TeacherGesture.POINTING_TV -> Icons.AutoMirrored.Rounded.ArrowBack
        gesture == TeacherGesture.PRAISING -> Icons.Rounded.AutoAwesome
        gesture == TeacherGesture.THINKING -> Icons.Rounded.Psychology
        else -> Icons.Rounded.RecordVoiceOver
    }

    val badgeText = when {
        isListening -> "ऐकत आहे"
        gesture == TeacherGesture.POINTING_TV -> "टीव्ही पहा"
        gesture == TeacherGesture.PRAISING -> "शाब्बास!"
        gesture == TeacherGesture.THINKING -> "विचार..."
        isSpeaking -> "बोलत आहे"
        else -> "टीचर"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            // Subtle speaking/listening aura behind MY AI TEACHER
            if (isSpeaking || isListening || gesture == TeacherGesture.PRAISING) {
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(ringColor.copy(alpha = 0.28f), Color.Transparent)
                            )
                        )
                )
            }

            // Teacher illustrated portrait card with lively motion
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 6.dp,
                color = Color(0xFFFFF7EC),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
                    .graphicsLayer {
                        translationX = subtleSwayX
                        translationY = breathingY
                        rotationZ = headTilt
                        val breathScale = if (isSpeaking) 1.015f else 1.0f
                        scaleX = breathScale
                        scaleY = breathScale
                    }
                    .border(
                        width = if (isSpeaking || isListening) 2.5.dp else 1.5.dp,
                        color = ringColor,
                        shape = RoundedCornerShape(22.dp)
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = activeFrameRes),
                        contentDescription = "गुरुताई AI Avatar",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle bottom gradient for crisp nameplate contrast
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                                )
                            )
                    )

                    // Speaking voice bars overlay
                    if (isSpeaking) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 8.dp, bottom = 10.dp)
                        ) {
                            listOf(8f, 15f, 11f).forEachIndexed { idx, base ->
                                val barScale by infinite.animateFloat(
                                    initialValue = 0.4f,
                                    targetValue = 1.0f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(durationMillis = 260 + idx * 80),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "bar_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(width = 4.dp, height = (base * barScale).dp)
                                        .clip(CircleShape)
                                        .background(TurmericGold)
                                )
                            }
                        }
                    }

                    Text(
                        text = "गुरुताई AI",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 7.dp)
                    )
                }
            }

            // Subtle pulsing pointer cue toward the Smart TV when pointing
            if (gesture == TeacherGesture.POINTING_TV) {
                Surface(
                    shape = CircleShape,
                    color = PeacockTeal,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-6 + subtleSwayX).dp, y = (-12).dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Look at Smart TV",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(5.dp)
                            .size(16.dp)
                    )
                }
            }

            // Praise sparkle badge
            if (gesture == TeacherGesture.PRAISING) {
                Surface(
                    shape = CircleShape,
                    color = TurmericGold,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-4).dp)
                ) {
                    Text(
                        text = "👏",
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Gesture status pill
        Surface(
            color = ringColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.border(1.dp, ringColor.copy(alpha = 0.35f), RoundedCornerShape(50))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = ringColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = ringColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
