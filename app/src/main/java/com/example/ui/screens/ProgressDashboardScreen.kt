package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ProgressPeriod
import com.example.data.TestAttemptEntity
import com.example.ui.GuruTaiViewModel
import com.example.ui.theme.PeacockTeal
import com.example.ui.theme.PraiseGreen
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.TurmericGold
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProgressDashboardScreen(
    viewModel: GuruTaiViewModel,
    onOpenDailyTest: () -> Unit,
    contentPadding: PaddingValues = PaddingValues()
) {
    val profiles by viewModel.studentProfiles.collectAsStateWithLifecycle()
    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allTestAttempts.collectAsStateWithLifecycle()
    val allLessons by viewModel.allLessons.collectAsStateWithLifecycle()

    var selectedPeriod by remember { mutableStateOf(ProgressPeriod.MONTHLY) }
    var focusStudentId by remember(selectedProfile.id) { mutableStateOf(selectedProfile.id) }

    val cutoffMs = System.currentTimeMillis() - (selectedPeriod.daysWindow.toLong() * 24L * 60L * 60L * 1000L)

    val studentAttempts = allAttempts
        .filter { (profiles.isEmpty() || it.studentId == focusStudentId) && it.takenAt >= cutoffMs }
        .sortedBy { it.takenAt }

    val avgScore = if (studentAttempts.isEmpty()) 0 else studentAttempts.map { it.percentage }.average().toInt()
    val streakDays = remember(allAttempts, allLessons, focusStudentId) {
        val dateKeys = mutableSetOf<String>()
        allAttempts.filter { it.studentId == focusStudentId }.forEach { dateKeys.add(it.dateKey) }
        allLessons.filter { it.studentId == focusStudentId }.forEach { dateKeys.add(it.dateKey) }
        computeStudyStreak(dateKeys)
    }

    val subjectMastery = remember(studentAttempts) {
        studentAttempts
            .groupBy { it.subject.ifBlank { "इतर" } }
            .mapValues { (_, list) -> list.map { it.percentage }.average().toInt() }
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }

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
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = PeacockTeal.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShowChart,
                        contentDescription = "Progress Dashboard",
                        tint = PeacockTeal,
                        modifier = Modifier.padding(8.dp).size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "प्रगती डॅशबोर्ड",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "चाचणी गुण, विषयवार प्राविण्य आणि अभ्यास सातत्य",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Dynamic student selector chips
        if (profiles.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    profiles.forEach { st ->
                        FilterChip(
                            selected = focusStudentId == st.id,
                            onClick = { focusStudentId = st.id },
                            label = { Text("${st.avatarEmoji} ${st.displayNameMr}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PeacockTeal,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("progress_student_${st.id}")
                        )
                    }
                }
            }
        }

        // Period Filter: Monthly / Quarterly / Yearly
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.labelMr, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SaffronPrimary,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("progress_period_${period.name.lowercase()}")
                    )
                }
            }
        }

        // KPI Row: Average %, Tests Taken, Study Streak
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    title = "सरासरी गुण",
                    value = "$avgScore%",
                    icon = Icons.Rounded.Star,
                    accent = TurmericGold,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "चाचण्या",
                    value = "${studentAttempts.size}",
                    icon = Icons.Rounded.Quiz,
                    accent = PeacockTeal,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    title = "सातत्य (Streak)",
                    value = "$streakDays दि.",
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = SaffronPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (studentAttempts.isEmpty()) {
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
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${selectedPeriod.labelMr} कालावधीत अजून चाचणी नोंद नाही.",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "दैनिक चाचणी घेतल्यावर येथे गुणांचा आलेख आणि विषयवार कामगिरी आपोआप दिसेल.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenDailyTest,
                            colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("progress_take_test_cta")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("पहिली दैनिक चाचणी घ्या")
                        }
                    }
                }
            }
        } else {
            // Line Chart Card — Test score trend over time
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
                            text = "गुणांचा आलेख (${selectedPeriod.labelMr})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PeacockTeal
                        )
                        ScoreTrendLineChart(
                            attempts = studentAttempts.takeLast(12),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .testTag("score_trend_line_chart")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = studentAttempts.first().dateKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = studentAttempts.last().dateKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bar Chart Card — Subject-wise mastery %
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "विषयवार प्राविण्य (%)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = PeacockTeal
                        )
                        subjectMastery.forEach { (subject, pct) ->
                            val barColor = when {
                                pct >= 75 -> PraiseGreen
                                pct >= 50 -> TurmericGold
                                else -> SaffronPrimary
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = subject,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = barColor
                                    )
                                }
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                ) {
                                    drawRoundRect(
                                        color = barColor.copy(alpha = 0.16f),
                                        size = size,
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                    val w = (size.width * (pct / 100f)).coerceIn(8f, size.width)
                                    drawRoundRect(
                                        color = barColor,
                                        size = Size(w, size.height),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScoreTrendLineChart(
    attempts: List<TestAttemptEntity>,
    modifier: Modifier = Modifier
) {
    val lineColor = PeacockTeal
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val dotColor = SaffronPrimary

    Canvas(modifier = modifier) {
        val padLeft = 18.dp.toPx()
        val padRight = 18.dp.toPx()
        val padTop = 16.dp.toPx()
        val padBottom = 16.dp.toPx()
        val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

        // Horizontal percentage grid lines (0, 25, 50, 75, 100)
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
            val y = padTop + chartH * (1f - frac)
            drawLine(
                color = gridColor,
                start = Offset(padLeft, y),
                end = Offset(padLeft + chartW, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val points = attempts.mapIndexed { idx, att ->
            val x = if (attempts.size == 1) padLeft + chartW / 2f
            else padLeft + (chartW * idx.toFloat() / (attempts.size - 1).toFloat())
            val y = padTop + chartH * (1f - (att.percentage.coerceIn(0, 100) / 100f))
            Offset(x, y)
        }

        if (points.size >= 2) {
            val fillPath = Path().apply {
                moveTo(points.first().x, padTop + chartH)
                points.forEach { lineTo(it.x, it.y) }
                lineTo(points.last().x, padTop + chartH)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.3f), Color.Transparent),
                    startY = padTop,
                    endY = padTop + chartH
                )
            )
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        points.forEach { pt ->
            drawCircle(color = Color.White, radius = 7.dp.toPx(), center = pt)
            drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = pt)
        }
    }
}

private fun computeStudyStreak(dateKeys: Set<String>): Int {
    if (dateKeys.isEmpty()) return 0
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    val cal = Calendar.getInstance()
    var streak = 0
    // If today has no activity yet, allow streak starting from yesterday
    val todayKey = fmt.format(cal.time)
    if (todayKey !in dateKeys) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    while (fmt.format(cal.time) in dateKeys) {
        streak++
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return streak
}
