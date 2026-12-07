package com.barcelonaspanish.tutor.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.barcelonaspanish.tutor.ui.screens.DailyLessonScreen
import com.barcelonaspanish.tutor.ui.screens.HomeScreen
import com.barcelonaspanish.tutor.ui.screens.ProgressScreen
import com.barcelonaspanish.tutor.ui.screens.ResultsScreen
import com.barcelonaspanish.tutor.ui.screens.SettingsScreen
import com.barcelonaspanish.tutor.ui.theme.AlmondBackground
import com.barcelonaspanish.tutor.ui.theme.PaperWhite
import com.barcelonaspanish.tutor.ui.viewmodel.TutorViewModel

object Routes {
    const val HOME = "home"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val LESSON = "lesson/{dayNumber}"
    const val RESULTS = "results/{dayNumber}"

    fun lesson(dayNumber: Int) = "lesson/$dayNumber"
    fun results(dayNumber: Int) = "results/$dayNumber"
}

@Composable
fun TutorNavGraph(viewModel: TutorViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val homeSummary by viewModel.homeSummary.collectAsStateWithLifecycle()
    val lessonUiState by viewModel.lessonUiState.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionUiState.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.PROGRESS, Routes.SETTINGS)

    Scaffold(
        containerColor = AlmondBackground,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = PaperWhite) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                        label = { Text("Home", style = MaterialTheme.typography.labelMedium) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.PROGRESS,
                        onClick = {
                            navController.navigate(Routes.PROGRESS) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.BarChart, contentDescription = "Progress") },
                        label = { Text("Progress", style = MaterialTheme.typography.labelMedium) }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = {
                            navController.navigate(Routes.SETTINGS) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                        label = { Text("Settings", style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    summary = homeSummary,
                    connectionState = connectionState,
                    onStartLesson = { dayNumber ->
                        navController.navigate(Routes.lesson(dayNumber))
                    },
                    onOpenProgress = {
                        navController.navigate(Routes.PROGRESS) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSettings = {
                        navController.navigate(Routes.SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(
                route = Routes.LESSON,
                arguments = listOf(navArgument("dayNumber") { type = NavType.IntType })
            ) { entry ->
                val dayNumber = entry.arguments?.getInt("dayNumber") ?: 23
                LaunchedEffect(dayNumber) {
                    viewModel.openLesson(dayNumber)
                }
                val day by viewModel.observeDay(dayNumber).collectAsStateWithLifecycle(initialValue = null)
                val attempts by viewModel.observeAttempts(dayNumber).collectAsStateWithLifecycle(initialValue = emptyList())

                DailyLessonScreen(
                    day = day,
                    attempts = attempts,
                    uiState = lessonUiState,
                    onRetryLoad = { viewModel.openLesson(dayNumber) },
                    onAnswerChange = { viewModel.updateAnswerInput(it) },
                    onAppendAccent = { viewModel.appendAccentChar(it) },
                    onSubmitAnswer = { viewModel.submitCurrentAnswer(it) },
                    onNextQuestion = { viewModel.advanceToNextQuestionOrFinish(it) },
                    onPauseAndExit = { advanceNext ->
                        viewModel.pauseLesson(dayNumber, advanceNext)
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    },
                    onLessonCompletedNavigate = { completedDay ->
                        viewModel.clearCompletedNavigationFlag()
                        navController.navigate(Routes.results(completedDay)) {
                            popUpTo(Routes.HOME)
                        }
                    }
                )
            }

            composable(
                route = Routes.RESULTS,
                arguments = listOf(navArgument("dayNumber") { type = NavType.IntType })
            ) { entry ->
                val dayNumber = entry.arguments?.getInt("dayNumber") ?: 23
                val day by viewModel.observeDay(dayNumber).collectAsStateWithLifecycle(initialValue = null)
                val attempts by viewModel.observeAttempts(dayNumber).collectAsStateWithLifecycle(initialValue = emptyList())

                ResultsScreen(
                    day = day,
                    attempts = attempts,
                    onBackHome = {
                        navController.popBackStack(Routes.HOME, inclusive = false)
                    },
                    onOpenProgress = {
                        navController.navigate(Routes.PROGRESS) {
                            popUpTo(Routes.HOME)
                        }
                    }
                )
            }

            composable(Routes.PROGRESS) {
                ProgressScreen(
                    summary = homeSummary,
                    onOpenDayResults = { dayNumber ->
                        navController.navigate(Routes.results(dayNumber))
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferences = homeSummary.preferences,
                    connectionState = connectionState,
                    exportedJson = exportedJson,
                    onSaveBackend = { url, token -> viewModel.saveBackendSettings(url, token) },
                    onTestConnection = { url -> viewModel.checkBackendConnection(url) },
                    onUpdateTextScale = { scale -> viewModel.updateTextScale(scale) },
                    onRequestExportJson = { viewModel.generateExportJson() },
                    onClearExportedJson = { viewModel.clearExportedJson() },
                    onResetProgress = { restoreBaseline -> viewModel.resetProgress(restoreBaseline) }
                )
            }
        }
    }
}
