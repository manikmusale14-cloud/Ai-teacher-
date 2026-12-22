package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CuratedMediaPack
import com.example.data.GauriDailyPlan
import com.example.data.SpeakLanguage
import com.example.data.StudentProfile
import com.example.data.TimetableEntity
import com.example.ui.GuruTaiViewModel
import com.example.ui.components.InteractiveClassroomStage
import com.example.ui.components.StudentProfileDialog
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold
import kotlinx.coroutines.delay

@Composable
fun ClassroomScreen(
    viewModel: GuruTaiViewModel,
    onOpenQuiz: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenTextbooks: () -> Unit = {},
    onOpenAsk: () -> Unit = {},
    onOpenDailyTest: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val profiles by viewModel.studentProfiles.collectAsStateWithLifecycle()
    val profile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val memory by viewModel.currentMemory.collectAsStateWithLifecycle()
    val language by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val gesture by viewModel.teacherGesture.collectAsStateWithLifecycle()
    val tvMedia by viewModel.tvMedia.collectAsStateWithLifecycle()
    val subtitle by viewModel.teacherSubtitle.collectAsStateWithLifecycle()
    val followUp by viewModel.followUpQuestion.collectAsStateWithLifecycle()
    val isLoadingAi by viewModel.isLoadingAi.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by viewModel.voiceController.isListening.collectAsStateWithLifecycle()
    val speechRate by viewModel.voiceController.speechRate.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceController.voiceStatusMessage.collectAsStateWithLifecycle()
    val mouthViseme by viewModel.voiceController.mouthViseme.collectAsStateWithLifecycle()
    val spokenCharIndex by viewModel.voiceController.spokenCharIndex.collectAsStateWithLifecycle()
    val activeUtteranceText by viewModel.voiceController.activeUtteranceText.collectAsStateWithLifecycle()
    val activeVoiceName by viewModel.voiceController.activeVoiceName.collectAsStateWithLifecycle()
    val sessionSeconds by viewModel.sessionSeconds.collectAsStateWithLifecycle()
    val gauriPlan by viewModel.gauriDailyPlan.collectAsStateWithLifecycle()
    val isGeneratingPlan by viewModel.isGeneratingGauriPlan.collectAsStateWithLifecycle()
    val gauriRevisionPending by viewModel.gauriRevisionPending.collectAsStateWithLifecycle()
    val todayTimetable by viewModel.todayTimetable.collectAsStateWithLifecycle()
    val currentSources by viewModel.currentSources.collectAsStateWithLifecycle()
    val isDeepReasoned by viewModel.isCurrentDeepReasoned.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var showVoiceControls by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var revealedFullSubtitle by remember(subtitle) { mutableStateOf(false) }
    var typedLength by remember(subtitle) { mutableIntStateOf(if (isSpeaking) 0 else subtitle.length) }
    var showCursor by remember { mutableStateOf(true) }
    var prevSpeaking by remember { mutableStateOf(false) }

    // Reset typewriter cleanly on replay (false -> true at start of speech)
    LaunchedEffect(isSpeaking, spokenCharIndex) {
        if (isSpeaking && !prevSpeaking && spokenCharIndex <= 2) {
            revealedFullSubtitle = false
            typedLength = 0
        }
        prevSpeaking = isSpeaking
    }

    // Sync typewriter length directly to TTS progress when speaking the same text,
    // or pace smoothly by speechRate if a subtitle updates while TTS is silent.
    LaunchedEffect(subtitle, isSpeaking, spokenCharIndex, activeUtteranceText, speechRate) {
        if (revealedFullSubtitle) {
            typedLength = subtitle.length
            return@LaunchedEffect
        }
        if (isSpeaking && activeUtteranceText.isNotEmpty()) {
            val ratio = (spokenCharIndex.toFloat() / activeUtteranceText.length.toFloat()).coerceIn(0f, 1f)
            val targetChars = (subtitle.length * ratio).toInt().coerceIn(0, subtitle.length)
            if (targetChars > typedLength) {
                typedLength = targetChars
            }
        } else if (typedLength < subtitle.length) {
            val msPerChar = (38f / speechRate.coerceIn(0.65f, 1.35f)).toLong().coerceIn(18L, 65L)
            while (typedLength < subtitle.length && !revealedFullSubtitle) {
                typedLength += 1
                delay(msPerChar)
            }
        }
    }

    LaunchedEffect(typedLength < subtitle.length, isSpeaking) {
        if (typedLength < subtitle.length || isSpeaking) {
            while (true) {
                showCursor = !showCursor
                delay(480L)
            }
        } else {
            showCursor = false
        }
    }

    val startVoiceInput = {
        viewModel.onListeningStarted()
        viewModel.voiceController.startListening(
            language = language,
            onResult = { spoken ->
                inputText = ""
                viewModel.askTeacher(spoken, subjectLabel = "Voice Practice")
            },
            onError = { err ->
                viewModel.showError(err)
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceInput()
        } else {
            viewModel.showError("मायक्रोफोन परवानगी नाकारली आहे. तुम्ही खाली टाईप करून बोलू शकता किंवा सेटिंग्जमधून परवानगी द्या.")
        }
    }

    val instantPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addPdfBookFromUri(
                uri = uri,
                title = "",
                subjectTag = "",
                preferredLang = language,
                explainImmediatelyOnClassroom = true
            )
        }
    }

    val instantImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addImageBookFromUri(
                uri = uri,
                title = "",
                subjectTag = "",
                preferredLang = language,
                explainImmediatelyOnClassroom = true
            )
        }
    }

    val minutesElapsed = sessionSeconds / 60
    val secondsMod = sessionSeconds % 60
    val timerText = String.format("%02d:%02d", minutesElapsed, secondsMod)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp,
            start = 14.dp,
            end = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. MY AI TEACHER Header Bar + Stars + Eye-Care Timer (Row 1) & Spacious Profile Switcher (Row 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = SaffronPrimary,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.School,
                                contentDescription = "MY AI TEACHER logo",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Text(
                            text = "MY AI TEACHER",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("classroom_brand_header")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = "Stars",
                                    tint = TurmericGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${memory?.totalStars ?: 0}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Schedule,
                                    contentDescription = "Study Timer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$timerText/${profile.dailyTargetMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (profiles.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = "अजून विद्यार्थी जोडलेला नाही",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        profiles.forEach { itemProfile ->
                            ProfileChip(
                                profile = itemProfile,
                                avatarRes = null,
                                selected = profile.id == itemProfile.id,
                                onClick = { viewModel.selectProfile(itemProfile) }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.5.dp, PeacockTeal.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .clickable { showAddStudentDialog = true }
                            .testTag("add_student_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAdd,
                                contentDescription = "Add new student and class",
                                tint = PeacockTeal,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "+ विद्यार्थी",
                                style = MaterialTheme.typography.labelLarge,
                                color = PeacockTeal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // 2. Reference-Matched Sunlit Indian Classroom Stage (AI Teacher pointing left + Live Dual-Panel Smartboard right)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InteractiveClassroomStage(
                    media = tvMedia,
                    gesture = gesture,
                    isSpeaking = isSpeaking,
                    isListening = isListening,
                    isLoadingLesson = isLoadingAi,
                    mouthViseme = mouthViseme,
                    modifier = Modifier.fillMaxWidth()
                )

                // Topic stage step chips neatly underneath the Smartboard
                if (tvMedia.stageSteps.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tvMedia.stageSteps.forEachIndexed { idx, stepLabel ->
                            Surface(
                                color = PeacockTeal.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.border(
                                    1.dp,
                                    PeacockTeal.copy(alpha = 0.35f),
                                    RoundedCornerShape(50)
                                )
                            ) {
                                Text(
                                    text = "${idx + 1}. $stepLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = PeacockTeal,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Game-Style Synced Dialogue Box (Voice-synced Typewriter + Lip-Sync Status)
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (isSpeaking) 2.dp else 1.2.dp,
                        color = if (isSpeaking) PeacockTeal else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("game_dialogue_box")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (isSpeaking) PeacockTeal else PeacockTeal.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isSpeaking) TurmericGold else PeacockTeal)
                                    )
                                    Text(
                                        text = if (isSpeaking) "AI Teacher बोलत आहेत..." else "AI Teacher म्हणतात",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSpeaking) Color.White else PeacockTeal,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (activeVoiceName.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = activeVoiceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (isListening || voiceStatus != null) {
                                Text(
                                    text = voiceStatus ?: "ऐकत आहे...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (isSpeaking) {
                                        viewModel.stopSpeaking()
                                    } else {
                                        revealedFullSubtitle = false
                                        typedLength = 0
                                        viewModel.replayCurrentSpeech()
                                    }
                                },
                                modifier = Modifier.testTag("tts_replay_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isSpeaking) "Stop speaking" else "Speak lesson aloud",
                                    tint = PeacockTeal
                                )
                            }
                            IconButton(
                                onClick = { showVoiceControls = !showVoiceControls },
                                modifier = Modifier.testTag("voice_settings_toggle")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Language and voice speed",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Smooth voice-synced progress indicator across the dialogue box
                    val speechProgress = if (subtitle.isEmpty()) 0f else {
                        (typedLength.toFloat() / subtitle.length.toFloat()).coerceIn(0f, 1f)
                    }
                    if (isSpeaking || typedLength < subtitle.length) {
                        LinearProgressIndicator(
                            progress = { speechProgress },
                            color = PeacockTeal,
                            trackColor = PeacockTeal.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    val displayedSubtitle = if (revealedFullSubtitle || typedLength >= subtitle.length) {
                        subtitle
                    } else {
                        subtitle.take(typedLength) + if (showCursor) " ▍" else ""
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f))
                            .clickable(enabled = typedLength < subtitle.length) {
                                revealedFullSubtitle = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("teacher_subtitle_text")
                    ) {
                        Text(
                            text = displayedSubtitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (followUp.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "पुढचा प्रश्न: $followUp",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (isDeepReasoned || currentSources.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isDeepReasoned) {
                                Surface(
                                    color = PeacockTeal.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "✨ सखोल AI विचार",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = PeacockTeal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            currentSources.forEach { src ->
                                AssistChip(
                                    onClick = {
                                        try {
                                            context.startActivity(
                                                android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    Uri.parse(src.url)
                                                )
                                            )
                                        } catch (_: Exception) {
                                            viewModel.showError("लिंक उघडता आली नाही.")
                                        }
                                    },
                                    label = { Text(src.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag("grounding_source_chip")
                                )
                            }
                        }
                    }

                    // Conversational follow-up chips (Gemini-style natural turn continuation)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("अजून सोपं सांग", "उदाहरण दे", "का? कारण सांग", "इंग्रजीत अर्थ").forEach { followPrompt ->
                            OutlinedButton(
                                onClick = {
                                    if (!isLoadingAi) {
                                        viewModel.askTeacher(followPrompt, subjectLabel = "Follow-up")
                                    }
                                },
                                enabled = !isLoadingAi,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("followup_chip_${followPrompt.take(5)}")
                            ) {
                                Text(followPrompt, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }

                    // Action pills row: Instant PDF/Image Explain + AI Smart TV Visual + Quiz + Notebook
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { instantPdfLauncher.launch(arrayOf("application/pdf")) },
                            label = { Text("PDF समजावा") },
                            leadingIcon = {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("classroom_upload_pdf_chip")
                        )
                        AssistChip(
                            onClick = {
                                instantImageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            label = { Text("फोटो समजावा") },
                            leadingIcon = {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("classroom_upload_image_chip")
                        )
                        AssistChip(
                            onClick = { viewModel.generateSmartTvAiImage() },
                            enabled = !tvMedia.isGeneratingImage,
                            label = { Text(if (tvMedia.isGeneratingImage) "तयार होत आहे..." else "AI चित्र टीव्हीवर") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("generate_tv_image_chip")
                        )
                        AssistChip(
                            onClick = onOpenAsk,
                            label = { Text("प्रश्न विचारा") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = PeacockTeal.copy(alpha = 0.14f),
                                labelColor = PeacockTeal
                            ),
                            modifier = Modifier.testTag("open_ask_chip")
                        )
                        AssistChip(
                            onClick = onOpenDailyTest,
                            label = { Text("दैनिक चाचणी") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("open_daily_test_chip")
                        )
                        AssistChip(
                            onClick = onOpenTextbooks,
                            label = { Text("पुस्तके") },
                            leadingIcon = {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("open_textbooks_chip")
                        )
                        AssistChip(
                            onClick = onOpenQuiz,
                            label = { Text("साप्ताहिक चाचणी") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("open_quiz_chip")
                        )
                        AssistChip(
                            onClick = onOpenNotebook,
                            label = { Text("वही तपासा") },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("open_notebook_chip")
                        )
                    }

                    AnimatedVisibility(visible = showVoiceControls) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("भाषा निवडा (Voice & AI Language)", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SpeakLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = language == lang,
                                        onClick = { viewModel.selectLanguage(lang) },
                                        label = { Text(lang.label) },
                                        modifier = Modifier.testTag("lang_${lang.code}")
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("आवाजाचा वेग: ${String.format("%.2fx", speechRate)}", style = MaterialTheme.typography.labelMedium)
                            }
                            Slider(
                                value = speechRate,
                                onValueChange = { viewModel.setSpeechRate(it) },
                                valueRange = 0.65f..1.35f
                            )
                        }
                    }
                }
            }
        }

        // 4. Error Banner if AI call fails
        if (errorMsg != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearError() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        // 5. Voice & Text Input Bar ("MY AI TEACHER शी बोला")
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            when {
                                profile.isPlaceholder -> "प्रश्न विचारा किंवा उत्तर लिहा..."
                                !profile.isYoungKidMode -> "${profile.displayNameMr}, प्रश्न विचारा किंवा उत्तर लिहा..."
                                else -> "${profile.displayNameMr}, बोला किंवा प्रश्न लिहा..."
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isLoadingAi) {
                                viewModel.askTeacher(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("classroom_prompt_input")
                )

                // Voice Mic Button
                Surface(
                    shape = CircleShape,
                    color = if (isListening) SaffronPrimary else PeacockTeal,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (isListening) {
                                viewModel.voiceController.stopListening()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    startVoiceInput()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (isListening) "Stop listening" else "Talk to MY AI TEACHER",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Send Button
                val canSend = inputText.isNotBlank() && !isLoadingAi
                Surface(
                    shape = CircleShape,
                    color = if (canSend || isLoadingAi) SaffronPrimary else SaffronPrimary.copy(alpha = 0.4f),
                    shadowElevation = if (canSend) 4.dp else 0.dp,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canSend) {
                            viewModel.askTeacher(inputText)
                            inputText = ""
                        }
                        .testTag("send_prompt_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoadingAi) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Quick Topic Starters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = when {
                        profile.isPlaceholder -> "आजचे स्मार्ट विषय"
                        !profile.isYoungKidMode -> "आजचे स्मार्ट विषय (${profile.displayNameMr} • वय ${profile.age} • ${profile.teachingLevel.shortLabelMr})"
                        else -> "मजेदार फ्लॅशकार्ड्स (${profile.displayNameMr} • वय ${profile.age} • ${profile.teachingLevel.shortLabelMr})"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CuratedMediaPack.quickTopicsFor(profile).forEach { (label, prompt) ->
                        OutlinedButton(
                            onClick = { viewModel.askTeacher(prompt, subjectLabel = label) },
                            enabled = !isLoadingAi,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("quick_topic_${label.take(8)}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 7a. Today's Mon–Sun Timetable Card (for school-grade profiles)
        if (!profile.isPlaceholder && !profile.isYoungKidMode && todayTimetable != null) {
            item {
                AsmitaTodayPlanCard(
                    today = todayTimetable!!,
                    minutesStudiedToday = memory?.todayMinutesStudied ?: 0,
                    onStartSlot = { slotTitle ->
                        viewModel.askTeacher(
                            prompt = "${profile.displayNameMr} (${profile.gradeMr}) साठी आजचा '$slotTitle' या विषयाचा सोपा व रंजक धडा स्मार्ट टीव्हीवर सुरू करा.",
                            subjectLabel = slotTitle
                        )
                    }
                )
            }
        }

        // 7b. 5-min Yesterday's Revision Auto-Trigger + Daily Auto-Engine Card (for young-kid profiles)
        if (!profile.isPlaceholder && profile.isYoungKidMode) {
            if (gauriRevisionPending) {
                item {
                    GauriYesterdayRevisionCard(
                        studentNameMr = profile.displayNameMr,
                        wordEn = memory?.lastLearnedWordEn?.ifBlank { "Mango" } ?: "Mango",
                        wordMr = memory?.lastLearnedWordMr?.ifBlank { "आंबा" } ?: "आंबा",
                        onAnswer = { remembered -> viewModel.completeGauriRevision(remembered) }
                    )
                }
            }
            item {
                GauriDailyEngineCard(
                    studentNameMr = profile.displayNameMr,
                    plan = gauriPlan,
                    isLoading = isGeneratingPlan,
                    onGenerate = { viewModel.generateGauriTodayLesson() },
                    onTeachWord = { word ->
                        viewModel.askTeacher(
                            "${profile.displayNameMr} ला '${word.englishWord}' म्हणजे '${word.marathiMeaning}' (उच्चार: ${word.pronunciationMr}) हा शब्द स्मार्ट टीव्हीवर फ्लॅशकार्ड दाखवून शिकवा."
                        )
                    }
                )
            }
        }

        // 8. Recent Classroom Conversation Bubbles
        if (chatHistory.isNotEmpty()) {
            item {
                Text(
                    text = "आजचा वर्ग संवाद",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(chatHistory.reversed().take(6), key = { it.id }) { bubble ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (bubble.isStudent) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (bubble.isStudent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .border(
                                1.dp,
                                if (bubble.isStudent) Color.Transparent else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(0.dp)
                    ) {
                        Text(
                            text = (if (bubble.isStudent) "तुम्ही: " else "MY AI TEACHER: ") + bubble.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (bubble.isStudent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddStudentDialog) {
        StudentProfileDialog(
            onDismiss = { showAddStudentDialog = false },
            onSave = { name, grade, age, targetMinutes, emoji, isYoungKid ->
                viewModel.addStudentProfile(
                    name = name,
                    grade = grade,
                    age = age,
                    dailyTargetMinutes = targetMinutes,
                    avatarEmoji = emoji,
                    isYoungKidMode = isYoungKid,
                    switchImmediately = true
                )
                showAddStudentDialog = false
            }
        )
    }
}

@Composable
private fun ProfileChip(
    profile: StudentProfile,
    avatarRes: Int?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) SaffronPrimary else MaterialTheme.colorScheme.surface,
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .height(48.dp)
            .border(
                width = 1.5.dp,
                color = if (selected) SaffronPrimary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(50)
            )
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("profile_chip_${profile.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp)
        ) {
            if (avatarRes != null) {
                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = profile.displayNameEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(profile.avatarEmoji, style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = profile.displayNameMr,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = profile.gradeMr,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun GauriDailyEngineCard(
    studentNameMr: String,
    plan: GauriDailyPlan?,
    isLoading: Boolean,
    onGenerate: () -> Unit,
    onTeachWord: (com.example.data.FlashcardWord) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PeacockTeal.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$studentNameMr चा आजचा ऑटो धडा (PDF शिवाय)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                    Text(
                        text = "५ मि. उजळणी + नवीन शब्द + गणित खेळ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onGenerate,
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                    modifier = Modifier.testTag("generate_gauri_daily_plan_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text(if (plan == null) "सुरू करा" else "नवीन धडा")
                    }
                }
            }

            if (plan != null) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔁 आधी कालची उजळणी: ${plan.revisionQuestionMr} (${plan.revisionWordEn} = ${plan.revisionWordMr})",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    plan.todayWords.forEach { word ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                .clickable { onTeachWord(word) }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(word.emoji, style = MaterialTheme.typography.headlineMedium)
                                Text(word.englishWord, style = MaterialTheme.typography.labelLarge, color = PeacockTeal)
                                Text(word.marathiMeaning, style = MaterialTheme.typography.bodySmall, color = SaffronPrimary)
                            }
                        }
                    }
                }
                Text("➕ ${plan.mathActivityTitle}: ${plan.mathProblem} (${plan.mathHintMr})", style = MaterialTheme.typography.bodySmall)
                Text("🌟 चांगली सवय: ${plan.goodHabitMr}", style = MaterialTheme.typography.bodySmall)
                Text("🗣️ English: \"${plan.spokenEnglishLine}\"", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun AsmitaTodayPlanCard(
    today: TimetableEntity,
    minutesStudiedToday: Int,
    onStartSlot: (String) -> Unit
) {
    val totalTarget = today.slot1Minutes + today.slot2Minutes
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, PeacockTeal.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
            .testTag("asmita_today_plan_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Today, contentDescription = null, tint = PeacockTeal, modifier = Modifier.size(20.dp))
                    Text(
                        text = "आजचे वेळापत्रक — ${today.dayLabelMr} (${today.dayLabelEn})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                }
                Text(
                    text = "$minutesStudiedToday / $totalTarget मि.",
                    style = MaterialTheme.typography.labelMedium,
                    color = SaffronPrimary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onStartSlot(today.slot1Title) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("timetable_slot1_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(today.slot1Title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${today.slot1Minutes} मिनिटे • सुरू करा", style = MaterialTheme.typography.labelSmall, color = PeacockTeal)
                    }
                }
                OutlinedButton(
                    onClick = { onStartSlot(today.slot2Title) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("timetable_slot2_button")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(today.slot2Title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${today.slot2Minutes} मिनिटे • सुरू करा", style = MaterialTheme.typography.labelSmall, color = SaffronPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun GauriYesterdayRevisionCard(
    studentNameMr: String,
    wordEn: String,
    wordMr: String,
    onAnswer: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, TurmericGold, RoundedCornerShape(22.dp))
            .testTag("gauri_revision_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "🔁 कालची ५ मिनिटे उजळणी ($studentNameMr)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Text(
                text = "'$wordEn' म्हणजे मराठीत काय? लक्षात आहे का बाळा?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAnswer(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("revision_remembered_button")
                ) {
                    Text("हो! $wordMr (+1⭐)", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onAnswer(false) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("revision_repeat_button")
                ) {
                    Text("पुन्हा सांगा", maxLines = 1)
                }
            }
        }
    }
}

