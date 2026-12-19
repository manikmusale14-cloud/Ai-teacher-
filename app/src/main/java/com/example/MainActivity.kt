package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.configureAppCheck
import com.example.ui.GuruTaiViewModel
import com.example.ui.components.EyeCareBreakDialog
import com.example.ui.screens.ClassroomScreen
import com.example.ui.screens.NotebookCheckerScreen
import com.example.ui.screens.ParentReportScreen
import com.example.ui.screens.TextbooksScreen
import com.example.ui.screens.WeeklyQuizScreen
import com.example.ui.theme.GuruTaiTheme

enum class MainDestination(
    val route: String,
    val labelMr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CLASSROOM("classroom", "वर्ग", Icons.Rounded.School, Icons.Outlined.School),
    TEXTBOOKS("textbooks", "पुस्तके", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    NOTEBOOK("notebook", "वही तपासा", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    REPORT("report", "पालक", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Required Firebase App Check initialization with launch intent BEFORE UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Full edge-to-edge display
        enableEdgeToEdge()

        setContent {
            GuruTaiTheme {
                GuruTaiApp()
            }
        }
    }
}

@Composable
private fun GuruTaiApp(
    viewModel: GuruTaiViewModel = viewModel()
) {
    var activeTab by rememberSaveable { mutableStateOf(MainDestination.CLASSROOM) }
    var showingQuiz by rememberSaveable { mutableStateOf(false) }

    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val showBreakDialog by viewModel.showBreakDialog.collectAsStateWithLifecycle()
    val showDailyLimitDialog by viewModel.showDailyLimitDialog.collectAsStateWithLifecycle()

    if (showBreakDialog || showDailyLimitDialog) {
        EyeCareBreakDialog(
            isDailyLimit = showDailyLimitDialog,
            studentNameMr = selectedProfile.displayNameMr,
            onContinue = {
                if (showDailyLimitDialog) viewModel.dismissDailyLimitDialog()
                else viewModel.dismissBreakDialog()
            },
            onResetTimer = { viewModel.resetEyeCareTimer() }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && !showingQuiz) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val isSelected = activeTab == dest
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    showingQuiz = false
                                    activeTab = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelMr
                                    )
                                },
                                label = { Text(dest.labelMr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail && !showingQuiz) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val isSelected = activeTab == dest
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    showingQuiz = false
                                    activeTab = dest
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelMr
                                    )
                                },
                                label = { Text(dest.labelMr, maxLines = 1) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                if (showingQuiz) {
                    WeeklyQuizScreen(
                        viewModel = viewModel,
                        onBack = { showingQuiz = false },
                        contentPadding = innerPadding
                    )
                } else {
                    when (activeTab) {
                        MainDestination.CLASSROOM -> ClassroomScreen(
                            viewModel = viewModel,
                            onOpenQuiz = { showingQuiz = true },
                            onOpenNotebook = { activeTab = MainDestination.NOTEBOOK },
                            contentPadding = innerPadding
                        )
                        MainDestination.TEXTBOOKS -> TextbooksScreen(
                            viewModel = viewModel,
                            onOpenClassroom = { activeTab = MainDestination.CLASSROOM },
                            contentPadding = innerPadding
                        )
                        MainDestination.NOTEBOOK -> NotebookCheckerScreen(
                            viewModel = viewModel,
                            contentPadding = innerPadding
                        )
                        MainDestination.REPORT -> ParentReportScreen(
                            viewModel = viewModel,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }
}
