package com.sixeven.liftlog.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import com.sixeven.liftlog.ui.splash.AppIntro
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil3.ImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.svg.SvgDecoder
import com.sixeven.liftlog.ui.bodypart.BodyPartScreen
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.LocalImageLoader
import com.sixeven.liftlog.ui.history.PastWorkoutScreen
import com.sixeven.liftlog.ui.history.WorkoutSummaryScreen
import com.sixeven.liftlog.ui.onboarding.OnboardingScreen
import com.sixeven.liftlog.ui.profile.CreditsScreen
import com.sixeven.liftlog.ui.profile.ProfileScreen
import com.sixeven.liftlog.ui.progress.ProgressScreen
import com.sixeven.liftlog.ui.progress.RankUpScreen
import com.sixeven.liftlog.ui.components.CoachMarkOverlay
import com.sixeven.liftlog.ui.components.CoachMarkState
import com.sixeven.liftlog.ui.components.LocalCoachMarks
import com.sixeven.liftlog.ui.components.coachTarget
import com.sixeven.liftlog.ui.workout.ActiveWorkoutScreen
import com.sixeven.liftlog.ui.workout.ExerciseDetailScreen
import com.sixeven.liftlog.ui.workout.ExerciseLibraryScreen
import com.sixeven.liftlog.ui.workout.RoutineEditorScreen
import com.sixeven.liftlog.ui.workout.WorkoutHomeScreen
import com.sixeven.liftlog.ui.food.AddFoodScreen
import com.sixeven.liftlog.ui.food.FoodScreen
import androidx.compose.material.icons.filled.Restaurant

private data class AppTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    AppTab("workout", "Train", Icons.Filled.FitnessCenter),
    AppTab("food", "Food", Icons.Filled.Restaurant),
    AppTab("progress", "Progress", Icons.AutoMirrored.Filled.ShowChart),
    AppTab("profile", "Profile", Icons.Filled.Person)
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
            startDestination = if (rootState.onboardingComplete) tabs.first().route else "onboarding"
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

    val tipsViewModel: TipsViewModel = hiltViewModel()
    val coachMarks = remember {
        CoachMarkState(onTourSeen = tipsViewModel::markSeen, onReset = tipsViewModel::resetAll)
    }
    LaunchedEffect(Unit) {
        tipsViewModel.seenTours.collect { stored ->
            // Merge so a tour marked seen in this session is never re-offered by a stale read.
            coachMarks.seen = stored + coachMarks.seen.orEmpty().takeIf { stored.isNotEmpty() }.orEmpty()
        }
    }

    // Opening animation on cold start; it waits for local data, then hands over.
    var introDone by rememberSaveable { mutableStateOf(false) }
    if (!introDone) {
        AppIntro(
            ready = !rootState.isLoading && startDestination != null,
            onFinished = { introDone = true }
        )
        return
    }
    if (rootState.isLoading || startDestination == null) {
        LoadingState(modifier)
        return
    }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterAlpha.animateTo(1f, tween(320)) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == currentRoute }

    fun openWorkout(id: String) {
        navController.navigate("active/$id") { launchSingleTop = true }
    }

    CompositionLocalProvider(LocalImageLoader provides imageLoader, LocalCoachMarks provides coachMarks) {
      Box(Modifier.fillMaxSize().graphicsLayer { alpha = enterAlpha.value }) {
        Scaffold(
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.coachTarget("nav")
                    ) {
                        tabs.forEach { tab ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo("workout") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { contentPadding ->
          Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = requireNotNull(startDestination),
                modifier = Modifier.padding(contentPadding).consumeWindowInsets(contentPadding),
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 } },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { it / 12 } }
            ) {
                composable("onboarding") {
                    OnboardingScreen(onComplete = {
                        navController.navigate(tabs.first().route) {
                            popUpTo("onboarding") { inclusive = true }
                            launchSingleTop = true
                        }
                    })
                }
                composable("workout") {
                    WorkoutHomeScreen(
                        onOpenWorkout = ::openWorkout,
                        onOpenBodyPart = { navController.navigate("bodyPart/${it.id}") },
                        onEditRoutine = { navController.navigate("routineEditor/$it") },
                        onCreateRoutine = { navController.navigate("routineEditor/new") },
                        onBrowseExercises = { navController.navigate("library") },
                        onSetGoal = {
                            navController.navigate("profile") {
                                popUpTo("workout") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenFood = {
                            navController.navigate("food") {
                                popUpTo("workout") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable("bodyPart/{partId}") {
                    BodyPartScreen(
                        onBack = { navController.popBackStack() },
                        onOpenExercise = { navController.navigate("exercise/$it") }
                    )
                }
                composable("food") {
                    FoodScreen(onAddFood = { meal, day -> navController.navigate("food/add/${meal.name}/$day") })
                }
                composable("food/add/{meal}/{day}") {
                    AddFoodScreen(onBack = { navController.popBackStack() })
                }
                composable("progress") {
                    ProgressScreen(onOpenWorkout = { navController.navigate("pastWorkout/$it") })
                }
                composable("routineEditor/{routineId}") {
                    RoutineEditorScreen(
                        navController = navController,
                        onDone = { navController.popBackStack() }
                    )
                }
                composable("active/{workoutId}") {
                    ActiveWorkoutScreen(
                        navController = navController,
                        onBack = {
                            if (!navController.popBackStack("workout", inclusive = false)) {
                                navController.popBackStack()
                            }
                        },
                        onFinish = { workoutId, rankName ->
                            if (rankName == null) {
                                navController.navigate("summary/$workoutId") {
                                    popUpTo("workout") { inclusive = false }
                                }
                            } else {
                                navController.navigate("rankUp/$workoutId/${Uri.encode(rankName)}") {
                                    popUpTo("workout") { inclusive = false }
                                }
                            }
                        },
                        onDiscard = {
                            if (!navController.popBackStack("workout", inclusive = false)) {
                                navController.popBackStack()
                            }
                        }
                    )
                }
                composable("rankUp/{workoutId}/{rankName}") { entry ->
                    val workoutId = requireNotNull(entry.arguments?.getString("workoutId"))
                    val rankName = requireNotNull(entry.arguments?.getString("rankName"))
                    RankUpScreen(rankName = rankName) {
                        navController.navigate("summary/$workoutId") {
                            popUpTo("workout") { inclusive = false }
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
                        onBack = { navController.popBackStack() },
                        onExerciseSelected = { slug -> navController.navigate("exercise/$slug") }
                    )
                }
                composable("exercisePicker/{target}") {
                    ExerciseLibraryScreen(
                        selectionMode = true,
                        onBack = { navController.popBackStack() },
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
                        onBack = { navController.popBackStack() },
                        onOpenWorkout = { id ->
                            // Return to Train underneath, so Back from the workout lands on home.
                            navController.navigate("active/$id") {
                                popUpTo("workout") { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        onCredits = { navController.navigate("credits") },
                        onResetComplete = {
                            navController.navigate("onboarding") {
                                popUpTo(navController.graph.id) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }
                composable("credits") {
                    CreditsScreen(onBack = { navController.popBackStack() })
                }
            }
            // Keeps scrolling content from running under the transparent status bar.
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
            )
          }
        }
        CoachMarkOverlay(coachMarks)
      }
    }
}
