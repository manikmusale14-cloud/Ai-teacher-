package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SpeakLanguage
import com.example.ui.GuruTaiViewModel
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralBg
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.PraiseGreenBg
import com.example.ui.theme.SaffronPrimary

@Composable
fun WeeklyQuizScreen(
    viewModel: GuruTaiViewModel,
    onBack: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    BackHandler(onBack = onBack)

    val profile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val questions by viewModel.quizQuestions.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingQuiz.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()

    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var weakNote by remember { mutableStateOf("") }

    LaunchedEffect(profile) {
        currentIndex = 0
        selectedOption = null
        score = 0
        finished = false
        weakNote = ""
        if (questions.isEmpty()) {
            viewModel.loadWeeklyQuiz()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
                start = 16.dp,
                end = 16.dp
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to classroom")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "साप्ताहिक मजेशीर चाचणी",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "${profile.displayNameMr} (${profile.gradeMr})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = {
                    currentIndex = 0
                    selectedOption = null
                    score = 0
                    finished = false
                    weakNote = ""
                    viewModel.loadWeeklyQuiz()
                },
                modifier = Modifier.testTag("quiz_reload_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "New quiz")
            }
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = SaffronPrimary)
                        Text("MY AI TEACHER ${profile.displayNameMr} साठी खास प्रश्न तयार करत आहेत...")
                    }
                }
            }

            errorMsg != null -> {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer)
                        Button(onClick = { viewModel.loadWeeklyQuiz() }) {
                            Text("पुन्हा प्रयत्न करा")
                        }
                    }
                }
            }

            finished -> {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(if (score >= 4) "🏆" else "🌟", fontSize = 58.sp)
                        Text(
                            text = "शाब्बास ${profile.displayNameMr}!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PeacockTeal
                        )
                        Text(
                            text = "${questions.size} पैकी $score गुण!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SaffronPrimary
                        )
                        Text(
                            text = "हा निकाल पालकांच्या अहवालात जतन केला आहे आणि तुला बक्षीस तारे मिळाले आहेत!",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("वर्गात परत जा")
                        }
                    }
                }
            }

            questions.isNotEmpty() -> {
                val q = questions[currentIndex.coerceIn(0, questions.lastIndex)]
                LinearProgressIndicator(
                    progress = { (currentIndex + 1f) / questions.size.toFloat() },
                    color = SaffronPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(q.emoji, fontSize = 52.sp)
                        Text(
                            text = "प्रश्न ${currentIndex + 1} / ${questions.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PeacockTeal
                        )
                        Text(
                            text = q.questionMr,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        if (q.questionEn.isNotBlank()) {
                            Text(
                                text = q.questionEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        IconButton(onClick = { viewModel.voiceController.speak(q.questionMr, SpeakLanguage.MARATHI) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Read question aloud", tint = PeacockTeal)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    q.options.forEachIndexed { idx, opt ->
                        val isPicked = selectedOption == idx
                        val isCorrect = idx == q.correctIndex
                        val bg = when {
                            selectedOption == null -> MaterialTheme.colorScheme.surface
                            isCorrect -> PraiseGreenBg
                            isPicked && !isCorrect -> ErrorCoralBg
                            else -> MaterialTheme.colorScheme.surface
                        }
                        val border = when {
                            selectedOption == null -> MaterialTheme.colorScheme.outline
                            isCorrect -> PraiseGreen
                            isPicked && !isCorrect -> ErrorCoral
                            else -> MaterialTheme.colorScheme.outline
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.5.dp, border, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = selectedOption == null) {
                                    selectedOption = idx
                                    if (isCorrect) {
                                        score += 1
                                        viewModel.voiceController.speak(q.encouragementMr, SpeakLanguage.MARATHI)
                                    } else {
                                        weakNote = q.visualKeyword.ifBlank { q.questionEn.take(25) }
                                    }
                                }
                                .testTag("quiz_option_$idx")
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFF1F1F1F),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }

                if (selectedOption != null) {
                    Button(
                        onClick = {
                            if (currentIndex < questions.lastIndex) {
                                currentIndex += 1
                                selectedOption = null
                            } else {
                                finished = true
                                viewModel.submitQuizResult(score, questions.size, weakNote)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quiz_next_button")
                    ) {
                        Text(if (currentIndex < questions.lastIndex) "पुढचा प्रश्न" else "निकाल पहा")
                    }
                }
            }
        }
    }
}
