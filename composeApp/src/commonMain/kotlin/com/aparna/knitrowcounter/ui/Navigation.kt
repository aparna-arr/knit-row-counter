package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import com.aparna.knitrowcounter.data.CounterRepository

private const val ROUTE_PROJECTS = "projects"
private const val ROUTE_COUNTER = "counter/{projectId}"
private const val ROUTE_SETTINGS = "settings"
private const val ARG_PROJECT_ID = "projectId"

/**
 * Root composable and nav graph. Theming here is bare `MaterialTheme {}` for now — plan Phase B4
 * replaces this with a `KnitTheme {}` wrapper carrying named color schemes + dark-mode handling.
 */
@Composable
fun App(repository: CounterRepository) {
    MaterialTheme {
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
                    val viewModel = viewModel<RowCounterViewModel>(factory = viewModelFactory {
                        initializer { RowCounterViewModel(repository, projectId) }
                    })
                    CounterScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
                }
                composable(ROUTE_SETTINGS) {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
