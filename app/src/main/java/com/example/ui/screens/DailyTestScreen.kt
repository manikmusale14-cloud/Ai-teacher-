package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DailyTestAnswerRecord
import com.example.data.SpeakLanguage
import com.example.ui.GuruTaiViewModel
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralBg
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.PraiseGreenBg
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericContainer
import com.example.ui.theme.TurmericGold

@Composable
fun DailyTestScreen(
    viewModel: GuruTaiViewModel,
    contentPadding: PaddingValues = PaddingValues()
) {
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val questions by viewModel.dailyTestQuestions.collectAsStateWithLifecycle()
    val topicLabel by viewModel.dailyTestTopic.collectAsStateWithLifecycle()
    val testLanguage by viewModel.dailyTestLanguage.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingDailyTest.collectAsStateWithLifecycle()
    val savedAttempt by viewModel.lastSavedAttempt.collectAsStateWithLifecycle()

    var chosenCount by remember { mutableIntStateOf(10) }
    var chosenLang by remember { mutableStateOf(testLanguage) }
    val selectedAnswers = remember(questions) { mutableStateMapOf<Int, Int>() }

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
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = SaffronPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Quiz,
                        contentDescription = "Daily Test",
                        tint = SaffronPrimary,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "दैनिक चाचणी (10–20 MCQ)",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (selectedProfile.isPlaceholder) "आजच्या अभ्यासावर आधारित बहुपर्यायी चाचणी"
                        else "${selectedProfile.displayNameMr} (वय ${selectedProfile.age} • ${selectedProfile.teachingLevel.shortLabelMr}) • $topicLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Pre-test setup card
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
                        text = "प्रश्नांची संख्या निवडा:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 20).forEach { count ->
                            FilterChip(
                                selected = chosenCount == count,
                                onClick = { chosenCount = count },
                                label = { Text("$count प्रश्न", fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("test_count_$count")
                            )
                        }
                    }

                    Text(
                        text = "चाचणीची भाषा:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpeakLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = chosenLang == lang,
                                onClick = { chosenLang = lang },
                                label = { Text(lang.label, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PeacockTeal,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.testTag("test_lang_${lang.code}")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            selectedAnswers.clear()
                            viewModel.generateDailyTest(chosenCount, chosenLang)
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_daily_test_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("चाचणी तयार होत आहे...")
                        } else {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("चाचणी तयार करा ($chosenCount प्रश्न)")
                        }
                    }
                }
            }
        }

        // Result summary after submission
        savedAttempt?.let { attempt ->
            val breakdown = DailyTestAnswerRecord.fromJson(attempt.breakdownJson)
            val correctCount = breakdown.count { it.isCorrect }
            val wrongCount = breakdown.size - correctCount
            val scoreColor = when {
                attempt.percentage >= 75 -> PraiseGreen
                attempt.percentage >= 50 -> TurmericGold
                else -> ErrorCoral
            }

            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .border(2.dp, scoreColor, RoundedCornerShape(24.dp))
                        .testTag("daily_test_result_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "चाचणी निकाल",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = scoreColor
                                )
                                Text(
                                    text = "${attempt.dateKey} • ${attempt.timeLabel} • ${attempt.subject}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = scoreColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "${attempt.percentage}%",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = scoreColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = TurmericContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("${attempt.score}/${attempt.totalQuestions}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("एकूण गुण", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Surface(
                                color = PraiseGreenBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("$correctCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PraiseGreen)
                                    Text("बरोबर", style = MaterialTheme.typography.labelSmall, color = PraiseGreen)
                                }
                            }
                            Surface(
                                color = ErrorCoralBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("$wrongCount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ErrorCoral)
                                    Text("चुकीची", style = MaterialTheme.typography.labelSmall, color = ErrorCoral)
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = PraiseGreen, modifier = Modifier.size(18.dp))
                            Text(
                                text = "हा निकाल पालक रिपोर्ट आणि प्रगती डॅशबोर्डमध्ये कायमचा जतन झाला आहे.",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = PraiseGreen
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                selectedAnswers.clear()
                                viewModel.clearLastTestAttempt()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("पुन्हा सराव करा")
                        }
                    }
                }
            }

            itemsIndexed(breakdown) { idx, rec ->
                Surface(
                    color = if (rec.isCorrect) PraiseGreenBg else ErrorCoralBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .border(
                            1.dp,
                            if (rec.isCorrect) PraiseGreen.copy(alpha = 0.4f) else ErrorCoral.copy(alpha = 0.4f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (rec.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                            contentDescription = if (rec.isCorrect) "Correct" else "Incorrect",
                            tint = if (rec.isCorrect) PraiseGreen else ErrorCoral,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${idx + 1}. ${rec.question}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "तुझे उत्तर: ${rec.selectedOption}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (rec.isCorrect) PraiseGreen else ErrorCoral
                            )
                            if (!rec.isCorrect) {
                                Text(
                                    text = "बरोबर उत्तर: ${rec.correctOption}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = PraiseGreen
                                )
                            }
                        }
                    }
                }
            }
        } ?: if (questions.isNotEmpty()) {
            item {
                val answered = selectedAnswers.size
                val progress = answered.toFloat() / questions.size.toFloat()
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "उत्तरे दिली: $answered / ${questions.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = PeacockTeal
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = SaffronPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = SaffronPrimary,
                        trackColor = SaffronPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                    )
                }
            }

            itemsIndexed(questions) { qIdx, q ->
                val picked = selectedAnswers[qIdx]
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${qIdx + 1}. ${q.questionMr}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.voiceController.speak(q.questionMr, testLanguage) }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Read question aloud",
                                    tint = PeacockTeal
                                )
                            }
                        }

                        q.options.forEachIndexed { oIdx, optionText ->
                            val isSelected = picked == oIdx
                            Surface(
                                color = if (isSelected) PeacockTeal.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) PeacockTeal else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedAnswers[qIdx] = oIdx }
                                    .testTag("daily_q_${qIdx}_opt_$oIdx")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) PeacockTeal else MaterialTheme.colorScheme.surface)
                                            .border(
                                                1.dp,
                                                if (isSelected) PeacockTeal else MaterialTheme.colorScheme.outline,
                                                CircleShape
                                            )
                                    ) {
                                        Text(
                                            text = ('A' + oIdx).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.submitDailyTest(questions, selectedAnswers.toMap(), testLanguage) },
                    enabled = selectedAnswers.size == questions.size,
                    colors = ButtonDefaults.buttonColors(containerColor = PraiseGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .height(54.dp)
                        .testTag("submit_daily_test_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (selectedAnswers.size == questions.size)
                            "चाचणी सबमिट करा (${questions.size} प्रश्न)"
                        else
                            "सर्व प्रश्न निवडा (${selectedAnswers.size}/${questions.size})"
                    )
                }
            }
        } else {
            item {
                if (!isLoading) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                    ) {
                        Text(
                            text = "वर प्रश्नांची संख्या (10, 15 किंवा 20) व भाषा निवडून 'चाचणी तयार करा' दाबा. प्रत्येक चाचणीचा निकाल कायमचा जतन केला जाईल.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}
