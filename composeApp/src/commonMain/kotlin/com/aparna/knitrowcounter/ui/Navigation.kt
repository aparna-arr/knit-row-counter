package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.savedstate.read
import com.aparna.knitrowcounter.data.ActiveProjectStore
import com.aparna.knitrowcounter.data.CounterRepository
import com.aparna.knitrowcounter.data.NotificationPreferenceStore
import com.aparna.knitrowcounter.data.PatternAssetKind
import com.aparna.knitrowcounter.data.PatternFileStore
import com.aparna.knitrowcounter.data.RavelrySettingsStore
import com.aparna.knitrowcounter.data.ThemeSettings
import com.aparna.knitrowcounter.data.ThemeStore
import com.aparna.knitrowcounter.ui.theme.KnitColorTheme
import com.aparna.knitrowcounter.ui.theme.KnitTheme

private const val ROUTE_PROJECTS = "projects"
private const val ROUTE_COUNTER = "counter/{projectId}"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_RAVELRY_LINK = "ravelry-link/{projectId}"
private const val ROUTE_PATTERN_VIEWER = "pattern-viewer/{projectId}/{assetId}"
private const val ROUTE_CHART_CALIBRATION = "chart-calibration/{projectId}/{assetId}"
private const val ARG_PROJECT_ID = "projectId"
private const val ARG_ASSET_ID = "assetId"

@Composable
fun App(
    repository: CounterRepository,
    themeStore: ThemeStore,
    activeProjectStore: ActiveProjectStore? = null,
    notificationPreferenceStore: NotificationPreferenceStore? = null,
    onRequestNotificationPermission: () -> Unit = {},
    ravelrySettingsStore: RavelrySettingsStore? = null,
    patternFileStore: PatternFileStore? = null,
    onPickChartImage: ((projectId: Long, onAdded: (assetId: Long) -> Unit) -> Unit)? = null,
    onPickPatternPdf: ((projectId: Long, onAdded: (assetId: Long) -> Unit) -> Unit)? = null,
) {
    val settings by themeStore.observeSettings().collectAsState(initial = ThemeSettings())
    val colorTheme = runCatching { KnitColorTheme.valueOf(settings.colorThemeId) }
        .getOrDefault(KnitColorTheme.YARN)

    KnitTheme(colorTheme = colorTheme, darkModePreference = settings.darkMode) {
        Surface(modifier = Modifier.fillMaxSize()) {
            val navController = rememberNavController()
            NavHost(navController = navController, startDestination = ROUTE_PROJECTS) {
                composable(ROUTE_PROJECTS) {
                    val viewModel = viewModel<ProjectListViewModel>(factory = viewModelFactory {
                        initializer { ProjectListViewModel(repository) }
                    })
                    ProjectListScreen(
                        viewModel = viewModel,
                        onOpenProject = { projectId -> navController.navigate("counter/$projectId") },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                    )
                }
                composable(
                    route = ROUTE_COUNTER,
                    arguments = listOf(navArgument(ARG_PROJECT_ID) { type = NavType.LongType }),
                ) { backStackEntry ->
                    val projectId = backStackEntry.arguments?.read { getLong(ARG_PROJECT_ID) } ?: return@composable
                    // Lock-screen notification (Phase C, Android only) tracks whichever project
                    // was last opened - activeProjectStore is null on iOS, where there's no
                    // notification to keep in sync.
                    LaunchedEffect(projectId) { activeProjectStore?.setActiveProjectId(projectId) }
                    val viewModel = viewModel<RowCounterViewModel>(factory = viewModelFactory {
                        initializer { RowCounterViewModel(repository, projectId) }
                    })
                    CounterScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onLinkRavelry = if (ravelrySettingsStore != null && patternFileStore != null) {
                            { navController.navigate("ravelry-link/$projectId") }
                        } else {
                            null
                        },
                        onAddChartImage = onPickChartImage?.let { pick ->
                            {
                                pick(projectId) { assetId ->
                                    navController.navigate("chart-calibration/$projectId/$assetId")
                                }
                            }
                        },
                        onAddPatternPdf = onPickPatternPdf?.let { pick ->
                            {
                                pick(projectId) { assetId ->
                                    navController.navigate("pattern-viewer/$projectId/$assetId")
                                }
                            }
                        },
                    )
                }
                composable(ROUTE_SETTINGS) {
                    val viewModel = viewModel<SettingsViewModel>(factory = viewModelFactory {
                        initializer {
                            SettingsViewModel(
                                themeStore,
                                notificationPreferenceStore,
                                onRequestNotificationPermission,
                                ravelrySettingsStore,
                            )
                        }
                    })
                    SettingsScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(
                    route = ROUTE_RAVELRY_LINK,
                    arguments = listOf(navArgument(ARG_PROJECT_ID) { type = NavType.LongType }),
                ) { backStackEntry ->
                    val projectId = backStackEntry.arguments?.read { getLong(ARG_PROJECT_ID) } ?: return@composable
                    if (ravelrySettingsStore == null || patternFileStore == null) return@composable
                    val viewModel = viewModel<RavelryLinkViewModel>(factory = viewModelFactory {
                        initializer {
                            RavelryLinkViewModel(repository, ravelrySettingsStore, patternFileStore, projectId)
                        }
                    })
                    RavelryLinkScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onViewPattern = { assetId, kind ->
                            val route = when (kind) {
                                PatternAssetKind.PDF -> "pattern-viewer/$projectId/$assetId"
                                PatternAssetKind.IMAGE -> "chart-calibration/$projectId/$assetId"
                            }
                            navController.navigate(route)
                        },
                    )
                }
                composable(
                    route = ROUTE_PATTERN_VIEWER,
                    arguments = listOf(
                        navArgument(ARG_PROJECT_ID) { type = NavType.LongType },
                        navArgument(ARG_ASSET_ID) { type = NavType.LongType },
                    ),
                ) { backStackEntry ->
                    val projectId = backStackEntry.arguments?.read { getLong(ARG_PROJECT_ID) } ?: return@composable
                    val assetId = backStackEntry.arguments?.read { getLong(ARG_ASSET_ID) } ?: return@composable
                    if (patternFileStore == null) return@composable
                    val viewModel = viewModel<PatternViewerViewModel>(factory = viewModelFactory {
                        initializer { PatternViewerViewModel(repository, projectId, assetId) }
                    })
                    PatternViewerScreen(
                        viewModel = viewModel,
                        patternFileStore = patternFileStore,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = ROUTE_CHART_CALIBRATION,
                    arguments = listOf(
                        navArgument(ARG_PROJECT_ID) { type = NavType.LongType },
                        navArgument(ARG_ASSET_ID) { type = NavType.LongType },
                    ),
                ) { backStackEntry ->
                    val projectId = backStackEntry.arguments?.read { getLong(ARG_PROJECT_ID) } ?: return@composable
                    val assetId = backStackEntry.arguments?.read { getLong(ARG_ASSET_ID) } ?: return@composable
                    if (patternFileStore == null) return@composable
                    val viewModel = viewModel<ChartCalibrationViewModel>(factory = viewModelFactory {
                        initializer { ChartCalibrationViewModel(repository, projectId, assetId, page = 0) }
                    })
                    ChartCalibrationScreen(
                        viewModel = viewModel,
                        patternFileStore = patternFileStore,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
