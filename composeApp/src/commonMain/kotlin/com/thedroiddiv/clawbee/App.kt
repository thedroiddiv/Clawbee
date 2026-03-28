package com.thedroiddiv.clawbee

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.thedroiddiv.clawbee.navigation.AppRoute
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import com.thedroiddiv.clawbee.ui.layout.WIDE_BREAKPOINT_DP
import com.thedroiddiv.clawbee.ui.screens.ChatScreen
import com.thedroiddiv.clawbee.ui.screens.FileBrowserScreen
import com.thedroiddiv.clawbee.ui.screens.FileViewerScreen
import com.thedroiddiv.clawbee.ui.screens.OnboardingScreen
import com.thedroiddiv.clawbee.ui.screens.RepoListScreen
import com.thedroiddiv.clawbee.ui.screens.SettingsScreen
import org.koin.compose.koinInject

@Composable
fun App() {
    MaterialTheme {
        val authRepository: AuthRepository = koinInject()
        val startDestination = remember {
            if (authRepository.isClaudeAuthenticated()) AppRoute.RepoList
            else AppRoute.Onboarding
        }
        val navController = rememberNavController()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= WIDE_BREAKPOINT_DP.dp

            NavHost(
                navController = navController,
                startDestination = startDestination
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
                        isWide = isWide,
                        onOpenFileBrowser = {
                            if (!isWide) {
                                navController.navigate(AppRoute.FileBrowser(route.repoId, route.branch))
                            }
                        },
                        onOpenFile = { filePath ->
                            navController.navigate(AppRoute.FileViewer(route.repoId, route.branch, filePath))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<AppRoute.FileBrowser> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.FileBrowser>()
                    FileBrowserScreen(
                        repoId = route.repoId,
                        branch = route.branch,
                        onFileSelected = { filePath ->
                            navController.navigate(AppRoute.FileViewer(route.repoId, route.branch, filePath))
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<AppRoute.FileViewer> { backStackEntry ->
                    val route = backStackEntry.toRoute<AppRoute.FileViewer>()
                    FileViewerScreen(
                        repoId = route.repoId,
                        filePath = route.filePath,
                        branchName = route.branch,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable<AppRoute.Settings> {
                    SettingsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
