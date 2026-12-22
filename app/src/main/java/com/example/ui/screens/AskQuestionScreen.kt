package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SpeakLanguage
import com.example.ui.GuruTaiViewModel
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.PraiseGreenBg
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold

@Composable
fun AskQuestionScreen(
    viewModel: GuruTaiViewModel,
    onOpenDailyTest: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val askLanguage by viewModel.askLanguage.collectAsStateWithLifecycle()
    val lessonPlan by viewModel.activeLessonPlan.collectAsStateWithLifecycle()
    val currentPointIndex by viewModel.currentPointIndex.collectAsStateWithLifecycle()
    val isLoadingPlan by viewModel.isLoadingLessonPlan.collectAsStateWithLifecycle()
    val doubtReply by viewModel.doubtReply.collectAsStateWithLifecycle()
    val isResolvingDoubt by viewModel.isResolvingDoubt.collectAsStateWithLifecycle()
    val lessonCompleted by viewModel.lessonCompleted.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.voiceController.isSpeaking.collectAsStateWithLifecycle()

    var topicInput by remember { mutableStateOf("") }
    var doubtInput by remember { mutableStateOf("") }

    val quickTopics = listOf("Tense", "बाष्पीभवन", "प्रकाशसंश्लेषण", "अपूर्णांक")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = PeacockTeal.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Ask a question",
                            tint = PeacockTeal,
                            modifier = Modifier.padding(8.dp).size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "प्रश्न विचारा (Step-by-Step)",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (selectedProfile.isPlaceholder) "एक-एक मुद्दा सोप्या भाषेत शिका"
                            else "${selectedProfile.displayNameMr} (${selectedProfile.gradeMr} • वय ${selectedProfile.age}) • ${selectedProfile.teachingLevel.shortLabelMr}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Language selector + topic input card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "शिक्षणाची भाषा निवडा (Language)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeakLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = askLanguage == lang,
                                onClick = { viewModel.setAskLanguage(lang) },
                                label = { Text(lang.label, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PeacockTeal,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("ask_lang_${lang.code}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = topicInput,
                        onValueChange = { topicInput = it },
                        label = { Text("कोणताही प्रश्न किंवा विषय लिहा (उदा. Tense)") },
                        placeholder = { Text("उदा. Tense, बाष्पीभवन, अपूर्णांक...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PeacockTeal,
                            focusedLabelColor = PeacockTeal
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (topicInput.isNotBlank() && !isLoadingPlan) {
                                    viewModel.startStructuredLesson(topicInput, askLanguage)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ask_topic_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickTopics.forEach { topic ->
                            OutlinedButton(
                                onClick = {
                                    topicInput = topic
                                    viewModel.startStructuredLesson(topic, askLanguage)
                                },
                                enabled = !isLoadingPlan,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("ask_quick_$topic")
                            ) {
                                Text(topic, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    Button(
                        onClick = { viewModel.startStructuredLesson(topicInput.ifBlank { "Tense" }, askLanguage) },
                        enabled = !isLoadingPlan,
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("start_deep_lesson_button")
                    ) {
                        if (isLoadingPlan) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("धडा तयार होत आहे...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("टप्प्याटप्प्याने शिकवा (Start Lesson)")
                        }
                    }
                }
            }
        }

        // Active Step-by-Step Single Point Teaching View
        lessonPlan?.let { plan ->
            if (lessonCompleted) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = PraiseGreenBg),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .border(1.5.dp, PraiseGreen, RoundedCornerShape(24.dp))
                            .testTag("lesson_completed_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Lesson completed",
                                tint = PraiseGreen,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "शाब्बास! '${plan.topicTitle}' पूर्ण झाले!",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = PraiseGreen
                            )
                            Text(
                                text = "सर्व ${plan.points.size} मुद्दे जतन झाले आहेत. तुला +2 बक्षीस तारे मिळाले! आता या विषयावर दैनिक चाचणी दे.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = onOpenDailyTest,
                                colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("ask_open_daily_test_button")
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text("दैनिक चाचणी घ्या (10–20 प्रश्न)")
                            }
                            OutlinedButton(
                                onClick = { viewModel.clearLessonPlan() },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("नवीन विषय शिका")
                            }
                        }
                    }
                }
            } else {
                val point = plan.points.getOrNull(currentPointIndex)
                if (point != null) {
                    item {
                        val progress = ((currentPointIndex + 1).toFloat() / plan.points.size.toFloat()).coerceIn(0f, 1f)
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .border(1.5.dp, PeacockTeal.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                                .testTag("active_lesson_point_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Header: Topic, step progress, audio control
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${plan.topicTitle} • ${plan.subject}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = SaffronPrimary
                                        )
                                        Text(
                                            text = "मुद्दा ${currentPointIndex + 1} / ${plan.points.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PeacockTeal
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (isSpeaking) viewModel.stopSpeaking()
                                            else viewModel.speakCurrentLessonPoint()
                                        },
                                        modifier = Modifier.testTag("ask_speak_point_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isSpeaking) "Stop speaking" else "Listen to this point",
                                            tint = PeacockTeal
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = PeacockTeal,
                                    trackColor = PeacockTeal.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )

                                // Single Point Heading
                                Text(
                                    text = point.heading,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Bullet points for ONLY this step
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    point.bulletPoints.forEach { bullet ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 8.dp)
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(SaffronPrimary)
                                            )
                                            Text(
                                                text = bullet,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Golden Keynote highlight
                                if (point.keynote.isNotBlank()) {
                                    Surface(
                                        color = TurmericContainer,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, TurmericGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lightbulb,
                                                contentDescription = "Keynote",
                                                tint = TurmericGold,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = point.keynote,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }

                                // Notebook writing instruction card
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = "Notebook instruction",
                                            tint = SaffronPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "वहीत लिहा (Notebook Note):",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = SaffronPrimary
                                            )
                                            Text(
                                                text = point.notebookInstruction,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                // Check-for-understanding doubt prompt
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HelpOutline,
                                            contentDescription = "Check for understanding",
                                            tint = PeacockTeal,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = point.doubtPrompt.ifBlank { "तुला हे समजले का? यात काही शंका असेल तर विचार." },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = PeacockTeal
                                        )
                                    }
                                }

                                // Inline Doubt Input
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = doubtInput,
                                        onValueChange = { doubtInput = it },
                                        placeholder = { Text("शंका असेल तर येथे लिहा...") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ask_doubt_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.askPointDoubt(doubtInput)
                                            doubtInput = ""
                                        },
                                        enabled = doubtInput.isNotBlank() && !isResolvingDoubt,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(50.dp)
                                            .testTag("ask_doubt_submit_button")
                                    ) {
                                        if (isResolvingDoubt) {
                                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        } else {
                                            Text("विचारा")
                                        }
                                    }
                                }

                                // Doubt answer surface
                                AnimatedVisibility(visible = !doubtReply.isNullOrBlank()) {
                                    Surface(
                                        color = PraiseGreenBg,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, PraiseGreen.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "AI Teacher चे स्पष्टीकरण:",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = PraiseGreen
                                            )
                                            Text(
                                                text = doubtReply.orEmpty(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                // Primary advancement button: only advances after confirmation
                                Button(
                                    onClick = { viewModel.confirmPointUnderstood() },
                                    colors = ButtonDefaults.buttonColors(containerColor = PraiseGreen),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("confirm_point_understood_button")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = if (currentPointIndex + 1 < plan.points.size)
                                            "लिहून झाले / OK — पुढे चला"
                                        else
                                            "लिहून झाले / OK — धडा पूर्ण करा",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } ?: item {
            if (!isLoadingPlan) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                ) {
                    Text(
                        text = "वर कोणताही विषय निवडा किंवा प्रश्न टाइप करा (उदा. Tense). AI Teacher प्रत्येक मुद्दा एक-एक करून समजावून सांगतील आणि प्रत्येक टप्प्यावर वहीत काय लिहायचे तेही दाखवतील.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }
}
