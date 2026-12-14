package com.example.focusflow.ui.navigation

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.focusflow.data.auth.AuthStatus
import com.example.focusflow.focus.FocusScreen
import com.example.focusflow.ui.auth.AuthScreen
import com.example.focusflow.ui.calendar.CalendarScreen
import com.example.focusflow.ui.theme.AuroraGlassRoot
import com.example.focusflow.ui.theme.glass
import com.example.focusflow.ui.onboarding.OnboardingScreen
import com.example.focusflow.ui.profile.ProfileEditScreen
import com.example.focusflow.ui.profile.ProfileScreen
import com.example.focusflow.ui.profile.ProfileViewModel
import com.example.focusflow.ui.stats.StatsScreen
import com.example.focusflow.ui.projects.ProjectDetailScreen
import com.example.focusflow.ui.projects.ProjectsScreen
import com.example.focusflow.ui.subjects.SubjectsScreen
import com.example.focusflow.ui.tasks.TaskDetailScreen
import com.example.focusflow.ui.tasks.TaskFormScreen
import com.example.focusflow.ui.tasks.TaskListScreen

@Composable
fun FocusFlowApp(
    viewModel: MainViewModel = hiltViewModel(),
) {
    val authStatus by viewModel.authStatus.collectAsStateWithLifecycle()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    // A new back stack after each sign-out, so the next account never sees screens of the previous one.
    var signOuts by rememberSaveable { mutableIntStateOf(0) }
    val navController = key(signOuts) { rememberNavController() }
    var wasSignedIn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(authStatus) {
        if (authStatus is AuthStatus.Authenticated) wasSignedIn = true
        if (authStatus == AuthStatus.Unauthenticated && wasSignedIn) {
            wasSignedIn = false
            signOuts++
        }
    }

    when (authStatus) {
        AuthStatus.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }

        AuthStatus.Unauthenticated -> {
            AuroraGlassRoot { AuthScreen() }
        }

        is AuthStatus.Authenticated -> if (!onboardingDone) {
            AuroraGlassRoot { OnboardingScreen(onFinish = viewModel::finishOnboarding) }
        } else {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination

            val isTopLevelDestination = TopLevelDestination.entries.any { destination ->
                currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
            }

            AuroraGlassRoot {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    // Screens with a top app bar add the status bar inset themselves; the two without one do it below.
                    contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    if (isTopLevelDestination) {
                        FocusFlowBottomBar(navController)
                    }
                },
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = TodayRoute,
                    modifier = Modifier.padding(innerPadding),
                ) {
                    composable<TodayRoute> {
                        TaskListScreen(
                            onOpenTask = { navController.navigate(TaskDetailRoute(it)) },
                            onNewTask = { navController.navigate(TaskFormRoute()) },
                            onOpenSubjects = { navController.navigate(SubjectsRoute) },
                            onOpenProjects = { navController.navigate(ProjectsRoute) },
                        )
                    }
                    composable<TaskFormRoute> {
                        TaskFormScreen(onNavigateBack = { navController.popBackStack() })
                    }
                    composable<TaskDetailRoute> {
                        TaskDetailScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(TaskFormRoute(it)) },
                        )
                    }
                    composable<ProjectsRoute> {
                        ProjectsScreen(
                            onNavigateBack = { navController.popBackStack() },
                            onOpenProject = { navController.navigate(ProjectDetailRoute(it)) },
                        )
                    }
                    composable<ProjectDetailRoute> {
                        ProjectDetailScreen(onNavigateBack = { navController.popBackStack() })
                    }
                    composable<SubjectsRoute> {
                        SubjectsScreen(onNavigateBack = { navController.popBackStack() })
                    }
                    composable<CalendarRoute> {
                        CalendarScreen(onOpenTask = { navController.navigate(TaskDetailRoute(it)) })
                    }
                    composable<FocusRoute> { FocusScreen(Modifier.statusBarsPadding()) }
                    composable<StatsRoute> { StatsScreen() }
                    composable<ProfileRoute> { backStackEntryParam ->
                        val profileViewModel: ProfileViewModel = hiltViewModel(backStackEntryParam)
                        ProfileScreen(
                            modifier = Modifier.statusBarsPadding(),
                            viewModel = profileViewModel,
                            onNavigateToEditProfile = { navController.navigate(ProfileEditRoute) },
                        )
                    }
                    composable<ProfileEditRoute> { backStackEntryParam ->
                        val parentEntry = remember(backStackEntryParam) {
                            navController.getBackStackEntry(ProfileRoute)
                        }
                        val profileViewModel: ProfileViewModel = hiltViewModel(parentEntry)
                        ProfileEditScreen(
                            viewModel = profileViewModel,
                            onNavigateBack = { navController.popBackStack() },
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun FocusFlowBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    NavigationBar(
        containerColor = Color.Transparent,
        modifier = Modifier.glass(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
    ) {
        TopLevelDestination.entries.forEach { destination ->
            val selected = currentDestination
                ?.hierarchy
                ?.any { it.hasRoute(destination.route::class) } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(destination.icon, contentDescription = null) },
                label = { Text(stringResource(destination.labelRes), style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}
