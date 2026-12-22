package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudentProfile
import com.example.data.TeachingLevel
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.SaffronPrimary

@Composable
fun StudentProfileDialog(
    existingProfile: StudentProfile? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        grade: String,
        age: Int,
        dailyTargetMinutes: Int,
        avatarEmoji: String,
        isYoungKidMode: Boolean
    ) -> Unit
) {
    val isEdit = existingProfile != null
    var name by remember(existingProfile) { mutableStateOf(existingProfile?.displayNameMr.orEmpty()) }
    var grade by remember(existingProfile) { mutableStateOf(existingProfile?.gradeMr ?: "इयत्ता ४ थी") }
    var ageText by remember(existingProfile) { mutableStateOf((existingProfile?.age ?: 8).toString()) }
    var targetMinutes by remember(existingProfile) { mutableIntStateOf(existingProfile?.dailyTargetMinutes ?: 40) }
    var selectedEmoji by remember(existingProfile) { mutableStateOf(existingProfile?.avatarEmoji ?: "👧") }
    var isYoungKidMode by remember(existingProfile) { mutableStateOf(existingProfile?.isYoungKidMode ?: false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isEdit) "विद्यार्थ्याची माहिती बदला" else "नवीन विद्यार्थी व वर्ग जोडा",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("मुलाचे / मुलीचे नाव") },
                    placeholder = { Text("उदा. आरव, सिया, अन्वी...") },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_name_input")
                )

                Text(
                    text = "वर्ग / इयत्ता निवडा किंवा खाली टाईप करा:",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudentProfile.GRADE_PRESETS.forEach { (presetGrade, youngMode) ->
                        FilterChip(
                            selected = grade == presetGrade,
                            onClick = {
                                grade = presetGrade
                                isYoungKidMode = youngMode
                                targetMinutes = if (youngMode) 25 else 45
                            },
                            label = { Text(presetGrade, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it },
                    label = { Text("वर्ग / इयत्ता (Class / Standard)") },
                    placeholder = { Text("उदा. UKG, इयत्ता ५ वी, Class 7...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_grade_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = {
                            if (it.length <= 2 && it.all(Char::isDigit)) {
                                ageText = it
                                val parsedAge = it.toIntOrNull()
                                if (parsedAge != null && parsedAge in 3..18) {
                                    val lvl = TeachingLevel.forAge(parsedAge)
                                    isYoungKidMode = lvl.isPlayMode
                                    targetMinutes = lvl.recommendedMinutes
                                }
                            }
                        },
                        label = { Text("वय (Age)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("student_age_input")
                    )
                    OutlinedTextField(
                        value = targetMinutes.toString(),
                        onValueChange = { txt ->
                            if (txt.length <= 3 && txt.all(Char::isDigit)) {
                                targetMinutes = txt.toIntOrNull() ?: 30
                            }
                        },
                        label = { Text("वेळ (मिनिटे)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live Age-Adaptive Teaching Level Preview
                val previewAge = (ageText.toIntOrNull() ?: 8).coerceIn(3, 18)
                val previewLevel = TeachingLevel.forAge(previewAge)
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, PeacockTeal.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .testTag("student_teaching_level_preview")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "शिक्षण पातळी (वयानुसार): ${previewLevel.labelMr}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = PeacockTeal
                        )
                        Text(
                            text = "${previewLevel.descriptionMr} • रोजचे ${previewLevel.defaultLessonPoints} मुद्दे",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Text("अवतार निवडा:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudentProfile.AVATAR_EMOJIS.forEach { emoji ->
                        val isSelected = selectedEmoji == emoji
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .border(
                                    width = if (isSelected) 2.dp else 0.dp,
                                    color = if (isSelected) SaffronPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable { selectedEmoji = emoji }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "लहान मुलांचा मोड (फ्लॅशकार्ड + उजळणी)",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Nursery/LKG/UKG/1st साठी चालू ठेवा",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isYoungKidMode,
                            onCheckedChange = { isYoungKidMode = it }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        nameError = "नाव टाकणे आवश्यक आहे"
                        return@Button
                    }
                    onSave(
                        trimmedName,
                        grade.trim().ifBlank { if (isYoungKidMode) "UKG (बालवर्ग)" else "इयत्ता ४ थी" },
                        (ageText.toIntOrNull() ?: 8).coerceIn(3, 18),
                        targetMinutes.coerceIn(10, 120),
                        selectedEmoji,
                        isYoungKidMode
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PeacockTeal),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_student_profile_button")
            ) {
                Text(if (isEdit) "बदल जतन करा" else "विद्यार्थी जोडा")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("रद्द करा")
            }
        }
    )
}
