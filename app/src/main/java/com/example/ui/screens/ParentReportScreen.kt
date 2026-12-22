package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DailyTestAnswerRecord
import com.example.data.GuruTaiRepository
import com.example.data.StudentMemoryEntity
import com.example.data.StudentProfile
import com.example.data.TestAttemptEntity
import com.example.data.WeeklyTestEntity
import com.example.ui.GuruTaiViewModel
import com.example.ui.components.StudentProfileDialog
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorCoralBg
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.PraiseGreenBg
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold

@Composable
fun ParentReportScreen(
    viewModel: GuruTaiViewModel,
    contentPadding: PaddingValues = PaddingValues()
) {
    val context = LocalContext.current
    val studentProfiles by viewModel.studentProfiles.collectAsStateWithLifecycle()
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val allMemories by viewModel.allMemories.collectAsStateWithLifecycle()
    val allLessons by viewModel.allLessons.collectAsStateWithLifecycle()
    val allWeeklyTests by viewModel.allWeeklyTests.collectAsStateWithLifecycle()
    val allTestAttempts by viewModel.allTestAttempts.collectAsStateWithLifecycle()
    val allStudiedPoints by viewModel.allStudiedPoints.collectAsStateWithLifecycle()
    val activeTimetable by viewModel.currentTimetable.collectAsStateWithLifecycle()
    val uploadedBooks by viewModel.uploadedBooks.collectAsStateWithLifecycle()

    var isUnlocked by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentProfile?>(null) }
    var historyDateFilter by remember { mutableStateOf("सर्व") }
    var historySubjectFilter by remember { mutableStateOf("सर्व") }
    var expandedAttemptId by remember { mutableStateOf<Long?>(null) }

    val aiConnectionStatusLabel by viewModel.aiConnectionStatusLabel.collectAsStateWithLifecycle()
    val aiTestMessage by viewModel.aiTestMessage.collectAsStateWithLifecycle()
    val isTestingAi by viewModel.isTestingAi.collectAsStateWithLifecycle()

    if (!isUnlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(26.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Parent PIN lock",
                            tint = SaffronPrimary,
                            modifier = Modifier.padding(14.dp).size(32.dp)
                        )
                    }
                    Text(
                        text = "MY AI TEACHER",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = SaffronPrimary
                    )
                    Text("पालक अहवाल (PIN Protected)", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "साप्ताहिक प्रगती आणि वेळापत्रक पाहण्यासाठी ४-अंकी PIN टाका. (सुरुवातीचा PIN: 1234)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("4-Digit Parent PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parent_pin_input")
                    )
                    if (pinError != null) {
                        Text(pinError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            if (pinInput == viewModel.getParentPin()) {
                                isUnlocked = true
                                pinError = null
                            } else {
                                pinError = "चुकीचा PIN! कृपया पुन्हा प्रयत्न करा."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("unlock_parent_report_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("अहवाल उघडा")
                    }
                }
            }
        }
        return
    }

    val shareText = buildString {
        appendLine("📊 MY AI TEACHER — साप्ताहिक पालक अहवाल")
        appendLine("📚 सेव्ह केलेली पुस्तके / PDF: ${uploadedBooks.size}")
        appendLine("👧 एकूण विद्यार्थी: ${studentProfiles.size}")
        studentProfiles.forEach { st ->
            val mem = allMemories.firstOrNull { it.studentId == st.id }
            val lessonsCount = allLessons.count { it.studentId == st.id }
            val latestTest = allWeeklyTests.firstOrNull { it.studentId == st.id }
            appendLine()
            appendLine("${st.avatarEmoji} ${st.displayNameMr} (${st.gradeMr})")
            appendLine("⭐ तारे: ${mem?.totalStars ?: 0} | पूर्ण पाठ: $lessonsCount")
            appendLine("📝 शेवटची चाचणी: ${latestTest?.let { "${it.score}/${it.totalQuestions}" } ?: "बाकी"}")
            val badges = mem?.let { GuruTaiRepository.fromJsonArray(it.badgesJson).joinToString(", ") }.orEmpty()
            if (badges.isNotBlank()) appendLine("🏅 बॅजेस: $badges")
            val strengths = mem?.let { GuruTaiRepository.fromJsonArray(it.strengthsJson).joinToString(", ") }.orEmpty()
            if (strengths.isNotBlank()) appendLine("💪 ताकद: $strengths")
            val completed = mem?.let { GuruTaiRepository.fromJsonArray(it.completedTopicsJson).take(4).joinToString(", ") }.orEmpty()
            if (completed.isNotBlank()) appendLine("✅ पूर्ण विषय: $completed")
            val weak = mem?.let { GuruTaiRepository.fromJsonArray(it.weakAreasJson).joinToString(", ") }.orEmpty()
            if (weak.isNotBlank()) appendLine("🎯 सराव आवश्यक: $weak")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 18.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("साप्ताहिक पालक अहवाल", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = if (studentProfiles.isEmpty()) "अजून विद्यार्थी जोडलेला नाही"
                        else studentProfiles.joinToString(", ") { "${it.displayNameMr} (${it.gradeMr})" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showChangePinDialog = true }) {
                    Text("PIN बदला")
                }
            }
        }

        // Add / Manage Students button
        item {
            Button(
                onClick = { showAddStudentDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("parent_add_student_button")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("+ नवीन विद्यार्थी व वर्ग जोडा")
            }
        }

        // 1-Click WhatsApp Share CTA
        item {
            Button(
                onClick = {
                    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        setPackage("com.whatsapp")
                    }
                    try {
                        context.startActivity(whatsappIntent)
                    } catch (_: Exception) {
                        context.startActivity(Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            },
                            "अहवाल शेअर करा"
                        ))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PraiseGreen),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("whatsapp_share_report_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("1-Click WhatsApp Share")
            }
        }

        if (studentProfiles.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "सध्या कोणताही विद्यार्थी जोडलेला नाही. वरच्या '+ नवीन विद्यार्थी व वर्ग जोडा' बटणावर टॅप करून नाव व वर्ग जोडा.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        }

        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24L * 60L * 60L * 1000L)
        val todayKey = GuruTaiRepository.currentDateKey()
        val availableSubjects = listOf("सर्व") + allTestAttempts.map { it.subject.ifBlank { "इतर" } }.distinct().sorted()
        val filteredAttempts = allTestAttempts.filter { att ->
            val dateOk = when (historyDateFilter) {
                "आज" -> att.dateKey == todayKey
                "या महिन्यात" -> att.takenAt >= thirtyDaysAgo
                else -> true
            }
            val subjectOk = historySubjectFilter == "सर्व" || att.subject.ifBlank { "इतर" } == historySubjectFilter
            dateOk && subjectOk
        }

        items(studentProfiles, key = { it.id }) { st ->
            val mem = allMemories.firstOrNull { it.studentId == st.id }
            val lessonsCount = allLessons.count { it.studentId == st.id }
            val latestTest = allWeeklyTests.firstOrNull { it.studentId == st.id }
            val monthlyAttempts = allTestAttempts.filter { it.studentId == st.id && it.takenAt >= thirtyDaysAgo }
            val monthlyTopics = (
                allStudiedPoints.filter { it.studentId == st.id && it.createdAt >= thirtyDaysAgo }.map { it.topicTitle } +
                    monthlyAttempts.map { it.topic }
                ).filter { it.isNotBlank() }.distinct()
            val monthlyAvg = if (monthlyAttempts.isEmpty()) null else monthlyAttempts.map { it.percentage }.average().toInt()
            val monthlyStrengths = monthlyAttempts
                .groupBy { it.subject.ifBlank { "इतर" } }
                .filter { (_, list) -> list.map { it.percentage }.average() >= 75.0 }
                .keys
                .toList()
            val monthlyNeedsPractice = (
                monthlyAttempts
                    .groupBy { it.subject.ifBlank { "इतर" } }
                    .filter { (_, list) -> list.map { it.percentage }.average() < 60.0 }
                    .keys.toList() +
                    monthlyAttempts.flatMap { GuruTaiRepository.fromJsonArray(it.weakPointsJson) }
                ).distinct().take(4)

            StudentSummaryCard(
                title = "${st.avatarEmoji} ${st.displayNameMr} (${st.gradeMr} • ${st.age} वर्षे)",
                memory = mem,
                lessonsCount = lessonsCount,
                latestTest = latestTest,
                monthlyTestCount = monthlyAttempts.size,
                monthlyAvgPct = monthlyAvg,
                monthlyTopics = monthlyTopics,
                monthlyStrengths = monthlyStrengths,
                monthlyNeedsPractice = monthlyNeedsPractice,
                canDelete = true,
                onEdit = { editingStudent = st },
                onDelete = { viewModel.deleteStudentProfile(st.id) }
            )
        }

        // Permanent Test History Section (Filterable by Date & Subject)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "कायमचा चाचणी इतिहास (${filteredAttempts.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = PeacockTeal
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("सर्व", "आज", "या महिन्यात").forEach { df ->
                        FilterChip(
                            selected = historyDateFilter == df,
                            onClick = { historyDateFilter = df },
                            label = { Text(df) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SaffronPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("history_date_$df")
                        )
                    }
                }
                if (availableSubjects.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSubjects.forEach { sf ->
                            FilterChip(
                                selected = historySubjectFilter == sf,
                                onClick = { historySubjectFilter = sf },
                                label = { Text(sf) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PeacockTeal,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredAttempts.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "या फिल्टरमध्ये अजून कोणतीही चाचणी नोंद नाही. दैनिक चाचणी दिल्यानंतर सर्व निकाल येथे कायमचे दिसतील.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(filteredAttempts, key = { "attempt_${it.id}" }) { attempt ->
                val studentLabel = studentProfiles.firstOrNull { it.id == attempt.studentId }?.displayNameMr ?: "विद्यार्थी"
                TestHistoryCard(
                    attempt = attempt,
                    studentName = studentLabel,
                    expanded = expandedAttemptId == attempt.id,
                    onToggleExpand = {
                        expandedAttemptId = if (expandedAttemptId == attempt.id) null else attempt.id
                    }
                )
            }
        }

        // Active student's structured weekly timetable
        if (!selectedProfile.isPlaceholder && activeTimetable.isNotEmpty()) {
            item {
                Text(
                    text = "साप्ताहिक वेळापत्रक (${selectedProfile.displayNameMr})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            items(activeTimetable, key = { it.id }) { day ->
            Surface(
                color = if (day.isSpecialDay) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PeacockTeal,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(day.dayLabelEn, style = MaterialTheme.typography.labelLarge, color = Color.White)
                            Text(day.dayLabelMr, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${day.slot1Title} (${day.slot1Minutes}m)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text("${day.slot2Title} (${day.slot2Minutes}m)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        }

        // Keyless Firebase AI Logic Connection Status Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = PraiseGreen.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .testTag("parent_ai_status_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = "Firebase AI Logic status",
                            tint = PraiseGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ऑनलाइन AI स्थिती (Firebase AI Logic)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = aiConnectionStatusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = PraiseGreen
                            )
                        }
                    }

                    Text(
                        text = "आता या अ‍ॅपला कोणत्याही API Key ची गरज नाही! तुमचा भाऊ किंवा मित्र APK इन्स्टॉल करून थेट गुरुताई AI वापरू शकतात.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = { viewModel.testAiConnection() },
                        enabled = !isTestingAi,
                        colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_ai_connection_button")
                    ) {
                        if (isTestingAi) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("AI कनेक्शन तपासा", maxLines = 1)
                        }
                    }

                    if (!aiTestMessage.isNullOrBlank()) {
                        val isOk = aiTestMessage!!.contains("यशस्वी")
                        Surface(
                            color = if (isOk) PraiseGreenBg else ErrorCoralBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiTestMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isOk) PraiseGreen else ErrorCoral,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    isUnlocked = false
                    pinInput = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("पालक अहवाल लॉक करा")
            }
        }
    }

    if (showChangePinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = { Text("नवीन ४-अंकी Parent PIN") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New 4-Digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.length == 4,
                    onClick = {
                        viewModel.setParentPin(newPin)
                        showChangePinDialog = false
                    }
                ) { Text("जतन करा") }
            },
            dismissButton = {
                TextButton(onClick = { showChangePinDialog = false }) { Text("रद्द करा") }
            }
        )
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

    editingStudent?.let { target ->
        StudentProfileDialog(
            existingProfile = target,
            onDismiss = { editingStudent = null },
            onSave = { name, grade, age, targetMinutes, emoji, isYoungKid ->
                viewModel.updateStudentProfile(
                    id = target.id,
                    name = name,
                    grade = grade,
                    age = age,
                    dailyTargetMinutes = targetMinutes,
                    avatarEmoji = emoji,
                    isYoungKidMode = isYoungKid
                )
                editingStudent = null
            }
        )
    }
}

@Composable
private fun StudentSummaryCard(
    title: String,
    memory: StudentMemoryEntity?,
    lessonsCount: Int,
    latestTest: WeeklyTestEntity?,
    monthlyTestCount: Int,
    monthlyAvgPct: Int?,
    monthlyTopics: List<String>,
    monthlyStrengths: List<String>,
    monthlyNeedsPractice: List<String>,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val badges = memory?.let { GuruTaiRepository.fromJsonArray(it.badgesJson) }.orEmpty()
    val completed = memory?.let { GuruTaiRepository.fromJsonArray(it.completedTopicsJson) }.orEmpty()
    val weak = memory?.let { GuruTaiRepository.fromJsonArray(it.weakAreasJson) }.orEmpty()

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = PeacockTeal, modifier = Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = TurmericGold, modifier = Modifier.size(14.dp))
                            Text("${memory?.totalStars ?: 0}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit student", tint = PeacockTeal)
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete student", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            Text("आजचा अभ्यास वेळ: ${memory?.todayMinutesStudied ?: 0} मि. • एकूण पाठ: $lessonsCount", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "शेवटची साप्ताहिक चाचणी: ${latestTest?.let { "${it.score}/${it.totalQuestions} (${it.weekLabel})" } ?: "अजून घेतली नाही"}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
            )
            // Monthly Summary Block
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "मासिक सारांश (मागील ३० दिवस)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = PeacockTeal
                    )
                    Text(
                        text = "चाचण्या: $monthlyTestCount • सरासरी गुण: ${monthlyAvgPct?.let { "$it%" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (monthlyTopics.isNotEmpty()) {
                        Text(
                            text = "शिकलेले विषय: ${monthlyTopics.take(4).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (monthlyStrengths.isNotEmpty()) {
                        Text(
                            text = "ताकद (≥७५%): ${monthlyStrengths.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PraiseGreen
                        )
                    }
                    if (monthlyNeedsPractice.isNotEmpty()) {
                        Text(
                            text = "सराव आवश्यक: ${monthlyNeedsPractice.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SaffronPrimary
                        )
                    }
                }
            }
            if (badges.isNotEmpty()) {
                Text("बॅजेस: ${badges.joinToString(" • ")}", style = MaterialTheme.typography.bodySmall, color = SaffronPrimary)
            }
            if (completed.isNotEmpty()) {
                Text("पूर्ण विषय: ${completed.take(3).joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = PraiseGreen)
            }
            if (weak.isNotEmpty()) {
                Text("लक्ष द्यायचे मुद्दे: ${weak.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TestHistoryCard(
    attempt: TestAttemptEntity,
    studentName: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit
) {
    val pctColor = when {
        attempt.percentage >= 75 -> PraiseGreen
        attempt.percentage >= 50 -> TurmericGold
        else -> ErrorCoral
    }
    val breakdown = remember(attempt.breakdownJson) {
        DailyTestAnswerRecord.fromJson(attempt.breakdownJson)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable { onToggleExpand() }
            .testTag("history_attempt_${attempt.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${attempt.topic} • ${attempt.subject}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "$studentName • ${attempt.dateKey} (${attempt.timeLabel}) • ${attempt.languageCode.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = pctColor.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                        Text(
                            text = "${attempt.score}/${attempt.totalQuestions} (${attempt.percentage}%)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = pctColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (expanded && breakdown.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    breakdown.forEachIndexed { idx, rec ->
                        Surface(
                            color = if (rec.isCorrect) PraiseGreenBg else ErrorCoralBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${idx + 1}. ${rec.question}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "निवड: ${rec.selectedOption} | योग्य: ${rec.correctOption}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rec.isCorrect) PraiseGreen else ErrorCoral
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
