package com.sixeven.liftlog.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.svg.SvgDecoder
import com.sixeven.liftlog.ui.onboarding.OnboardingScreen
import com.sixeven.liftlog.ui.history.PastWorkoutScreen
import com.sixeven.liftlog.ui.history.WorkoutHistoryScreen
import com.sixeven.liftlog.ui.history.WorkoutSummaryScreen
import com.sixeven.liftlog.ui.profile.CreditsScreen
import com.sixeven.liftlog.ui.profile.ProfileScreen
import com.sixeven.liftlog.ui.progress.ProgressScreen
import com.sixeven.liftlog.ui.progress.RankUpScreen
import com.sixeven.liftlog.ui.workout.ExerciseDetailScreen
import com.sixeven.liftlog.ui.workout.ExerciseLibraryScreen
import com.sixeven.liftlog.ui.workout.ActiveWorkoutScreen
import com.sixeven.liftlog.ui.workout.RoutineEditorScreen
import com.sixeven.liftlog.ui.workout.WorkoutHomeScreen

private data class AppTab(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val tabs = listOf(
    AppTab("workout", "Workout", Icons.Filled.FitnessCenter),
    AppTab("history", "History", Icons.AutoMirrored.Filled.List),
    AppTab("progress", "Progress", Icons.AutoMirrored.Filled.ShowChart),
    AppTab("profile", "Profile", Icons.Filled.AccountCircle)
)

@Composable
fun LiftLogApp(modifier: Modifier = Modifier) {
    val rootViewModel: RootViewModel = hiltViewModel()
    val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val context = LocalContext.current
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(rootState.isLoading) {
        if (!rootState.isLoading && startDestination == null) {
            startDestination =
                if (rootState.onboardingComplete) tabs.first().route else "onboarding"
        }
    }

    val imageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
                add(KtorNetworkFetcherFactory())
            }
            .build()
    }

    if (rootState.isLoading || startDestination == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { contentPadding ->
        NavHost(
            navController = navController,
            startDestination = requireNotNull(startDestination),
            modifier = Modifier.padding(contentPadding)
        ) {
            composable("onboarding") {
                OnboardingScreen(
                    imageLoader = imageLoader,
                    onComplete = {
                        navController.navigate(tabs.first().route) {
                            popUpTo("onboarding") { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("workout") {
                WorkoutHomeScreen(
                    imageLoader = imageLoader,
                    onOpenWorkout = { navController.navigate("active/$it") },
                    onEditRoutine = { navController.navigate("routineEditor/$it") },
                    onCreateRoutine = { navController.navigate("routineEditor/new") },
                    onBrowseExercises = { navController.navigate("library") }
                )
            }
            composable("history") {
                WorkoutHistoryScreen(onOpenWorkout = {
                    navController.navigate("pastWorkout/$it")
                })
            }
            composable("progress") { ProgressScreen() }
            composable("routineEditor/{routineId}") {
                RoutineEditorScreen(
                    navController = navController,
                    onDone = { navController.popBackStack() }
                )
            }
            composable("active/{workoutId}") {
                ActiveWorkoutScreen(
                    navController = navController,
                    onFinish = { workoutId, rankName ->
                        if (rankName == null) {
                            navController.navigate("summary/$workoutId")
                        } else {
                            navController.navigate("rankUp/$workoutId/${Uri.encode(rankName)}")
                        }
                    },
                    onDiscard = { navController.popBackStack() }
                )
            }
            composable("rankUp/{workoutId}/{rankName}") { entry ->
                val workoutId = requireNotNull(entry.arguments?.getString("workoutId"))
                val rankName = requireNotNull(entry.arguments?.getString("rankName"))
                RankUpScreen(rankName = rankName) {
                    navController.navigate("summary/$workoutId") {
                        popUpTo("active/$workoutId") { inclusive = true }
                    }
                }
            }
            composable("summary/{workoutId}") {
                WorkoutSummaryScreen(onDone = {
                    navController.navigate("workout") {
                        popUpTo("workout") { inclusive = false }
                        launchSingleTop = true
                    }
                })
            }
            composable("pastWorkout/{workoutId}") {
                PastWorkoutScreen(onBack = { navController.popBackStack() })
            }
            composable("library") {
                ExerciseLibraryScreen(
                    onExerciseSelected = { slug ->
                        navController.navigate("exercise/$slug")
                    }
                )
            }
            composable("exercisePicker/{target}") {
                ExerciseLibraryScreen(
                    selectionMode = true,
                    onExerciseSelected = { slug ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("selectedExerciseSlug", slug)
                        navController.popBackStack()
                    }
                )
            }
            composable("exercise/{slug}") {
                ExerciseDetailScreen(
                    imageLoader = imageLoader,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("profile") {
                ProfileScreen(
                    imageLoader = imageLoader,
                    onCredits = { navController.navigate("credits") },
                    onResetComplete = {
                        navController.navigate("onboarding") {
                            popUpTo(tabs.first().route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable("credits") {
                CreditsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
        }
    }
}
