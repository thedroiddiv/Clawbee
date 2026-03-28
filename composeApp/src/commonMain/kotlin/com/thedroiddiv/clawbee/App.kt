package com.thedroiddiv.clawbee

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.thedroiddiv.clawbee.navigation.AppRoute
import com.thedroiddiv.clawbee.ui.screens.ChatScreen
import com.thedroiddiv.clawbee.ui.screens.FileBrowserScreen
import com.thedroiddiv.clawbee.ui.screens.FileViewerScreen
import com.thedroiddiv.clawbee.ui.screens.OnboardingScreen
import com.thedroiddiv.clawbee.ui.screens.RepoListScreen
import com.thedroiddiv.clawbee.ui.screens.SettingsScreen

@Composable
fun App() {
    MaterialTheme {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = AppRoute.Onboarding
        ) {
            composable<AppRoute.Onboarding> {
                OnboardingScreen(
                    onComplete = {
                        navController.navigate(AppRoute.RepoList) {
                            popUpTo(AppRoute.Onboarding) { inclusive = true }
                        }
                    }
                )
            }
            composable<AppRoute.RepoList> {
                RepoListScreen(
                    onOpenChat = { repoId, branch ->
                        navController.navigate(AppRoute.Chat(repoId, branch))
                    },
                    onOpenSettings = { navController.navigate(AppRoute.Settings) }
                )
            }
            composable<AppRoute.Chat> { backStackEntry ->
                val route = backStackEntry.toRoute<AppRoute.Chat>()
                ChatScreen(
                    repoId = route.repoId,
                    branch = route.branch,
                    onOpenFileBrowser = {
                        navController.navigate(AppRoute.FileBrowser(route.repoId, route.branch))
                    }
                )
            }
            composable<AppRoute.FileBrowser> { backStackEntry ->
                val route = backStackEntry.toRoute<AppRoute.FileBrowser>()
                FileBrowserScreen(
                    repoId = route.repoId,
                    branch = route.branch,
                    onFileSelected = { filePath ->
                        navController.navigate(AppRoute.FileViewer(route.repoId, filePath))
                    }
                )
            }
            composable<AppRoute.FileViewer> { backStackEntry ->
                val route = backStackEntry.toRoute<AppRoute.FileViewer>()
                FileViewerScreen(repoId = route.repoId, filePath = route.filePath)
            }
            composable<AppRoute.Settings> {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
