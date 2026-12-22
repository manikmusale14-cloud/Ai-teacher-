package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShowChart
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
import com.example.ui.GuruTaiViewModel
import com.example.ui.components.EyeCareBreakDialog
import com.example.ui.screens.AskQuestionScreen
import com.example.ui.screens.ClassroomScreen
import com.example.ui.screens.DailyTestScreen
import com.example.ui.screens.NotebookCheckerScreen
import com.example.ui.screens.ParentReportScreen
import com.example.ui.screens.ProgressDashboardScreen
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
    ASK("ask", "प्रश्न", Icons.Rounded.HelpOutline, Icons.Outlined.HelpOutline),
    TEST("test", "चाचणी", Icons.Rounded.Quiz, Icons.Outlined.Quiz),
    PROGRESS("progress", "प्रगती", Icons.Rounded.ShowChart, Icons.Outlined.ShowChart),
    REPORT("report", "पालक", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
}

enum class OverlayScreen {
    NONE, QUIZ, TEXTBOOKS, NOTEBOOK
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase calls
        configureAppCheck(this, intent)

        // Full edge-to-edge display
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
    var overlayScreen by rememberSaveable { mutableStateOf(OverlayScreen.NONE) }

    val selectedProfile by viewModel.selectedProfile.collectAsStateWithLifecycle()
    val showBreakDialog by viewModel.showBreakDialog.collectAsStateWithLifecycle()
    val showDailyLimitDialog by viewModel.showDailyLimitDialog.collectAsStateWithLifecycle()

    if (overlayScreen != OverlayScreen.NONE) {
        BackHandler {
            overlayScreen = OverlayScreen.NONE
        }
    }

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
        val showNav = overlayScreen == OverlayScreen.NONE

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail && showNav) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val isSelected = activeTab == dest
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    overlayScreen = OverlayScreen.NONE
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
                if (useRail && showNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val isSelected = activeTab == dest
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = {
                                    overlayScreen = OverlayScreen.NONE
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

                when (overlayScreen) {
                    OverlayScreen.QUIZ -> WeeklyQuizScreen(
                        viewModel = viewModel,
                        onBack = { overlayScreen = OverlayScreen.NONE },
                        contentPadding = innerPadding
                    )
                    OverlayScreen.TEXTBOOKS -> TextbooksScreen(
                        viewModel = viewModel,
                        onOpenClassroom = {
                            overlayScreen = OverlayScreen.NONE
                            activeTab = MainDestination.CLASSROOM
                        },
                        contentPadding = innerPadding
                    )
                    OverlayScreen.NOTEBOOK -> NotebookCheckerScreen(
                        viewModel = viewModel,
                        contentPadding = innerPadding
                    )
                    OverlayScreen.NONE -> when (activeTab) {
                        MainDestination.CLASSROOM -> ClassroomScreen(
                            viewModel = viewModel,
                            onOpenQuiz = { overlayScreen = OverlayScreen.QUIZ },
                            onOpenNotebook = { overlayScreen = OverlayScreen.NOTEBOOK },
                            onOpenTextbooks = { overlayScreen = OverlayScreen.TEXTBOOKS },
                            onOpenAsk = { activeTab = MainDestination.ASK },
                            onOpenDailyTest = { activeTab = MainDestination.TEST },
                            contentPadding = innerPadding
                        )
                        MainDestination.ASK -> AskQuestionScreen(
                            viewModel = viewModel,
                            onOpenDailyTest = { activeTab = MainDestination.TEST },
                            contentPadding = innerPadding
                        )
                        MainDestination.TEST -> DailyTestScreen(
                            viewModel = viewModel,
                            contentPadding = innerPadding
                        )
                        MainDestination.PROGRESS -> ProgressDashboardScreen(
                            viewModel = viewModel,
                            onOpenDailyTest = { activeTab = MainDestination.TEST },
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
