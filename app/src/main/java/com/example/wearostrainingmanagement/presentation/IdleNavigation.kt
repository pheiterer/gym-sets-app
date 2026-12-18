package com.example.wearostrainingmanagement.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.example.wearostrainingmanagement.data.muscles.BodyRegion
import com.example.wearostrainingmanagement.data.muscles.MuscleGroup
import com.example.wearostrainingmanagement.data.muscles.MuscleTargets

/** Routes of the setup flow shown before a block starts. */
private object IdleRoutes {
    const val HOME = "home"
    const val DAILY_PLAN = "plan"
    const val TARGET_MAIN = "target"
    const val TARGET_SECONDARY = "target/secondary"
    const val MUSCLE_REGIONS = "muscles"
    const val MUSCLE_GROUPS = "muscles/{region}"
    const val MUSCLE_DETAIL = "muscle/{group}"
    fun muscleGroups(region: BodyRegion) = "muscles/${region.name}"
    fun muscleDetail(group: MuscleGroup) = "muscle/${group.name}"
}

/**
 * Setup flow: the daily plan, the Muscles | Setup pager, choosing the block's
 * muscles, and the muscle history screens. Uses Wear's SwipeDismissableNavHost so swiping right
 * goes back a level.
 */
@Composable
fun IdleNavigation(
    muscleViewModel: MuscleViewModel,
    onTimerStart: (sets: Int, restTimeSeconds: Int, targets: MuscleTargets) -> Unit,
) {
    val navController = rememberSwipeDismissableNavController()
    // Hoisted above the NavHost so picks survive a trip to other screens.
    val setupState = rememberWorkoutSetupState()
    val muscleState by muscleViewModel.state.collectAsStateWithLifecycle()

    // First open of the day (or back to the app on a new day): ask what to train.
    LifecycleResumeEffect(Unit) {
        muscleViewModel.refreshToday()
        val onPlan = navController.currentDestination?.route == IdleRoutes.DAILY_PLAN
        if (muscleViewModel.state.value.needsDailyPlan && !onPlan) {
            navController.navigate(IdleRoutes.DAILY_PLAN) { launchSingleTop = true }
        }
        onPauseOrDispose { }
    }

    SwipeDismissableNavHost(navController = navController, startDestination = IdleRoutes.HOME) {
        composable(IdleRoutes.HOME) {
            SetupPager(
                setupState = setupState,
                onTimerStart = onTimerStart,
                onChooseTargets = {
                    muscleViewModel.refreshToday()
                    navController.navigate(IdleRoutes.TARGET_MAIN)
                },
                musclesPage = {
                    MusclesPage(
                        state = muscleState,
                        onOpen = {
                            muscleViewModel.refreshToday()
                            navController.navigate(IdleRoutes.MUSCLE_REGIONS)
                        }
                    )
                }
            )
        }
        composable(IdleRoutes.DAILY_PLAN) {
            DailyPlanScreen(
                state = muscleState,
                onDone = { muscles ->
                    muscleViewModel.planToday(muscles)
                    navController.popBackStack(IdleRoutes.HOME, inclusive = false)
                }
            )
        }
        composable(IdleRoutes.TARGET_MAIN) {
            MainMuscleScreen(
                state = muscleState,
                selected = setupState.primary,
                onSelect = { group ->
                    setupState.choosePrimary(group)
                    navController.navigate(IdleRoutes.TARGET_SECONDARY)
                }
            )
        }
        composable(IdleRoutes.TARGET_SECONDARY) {
            val primary = setupState.primary ?: return@composable
            SecondaryMusclesScreen(
                state = muscleState,
                primary = primary,
                selected = setupState.secondary,
                onToggle = setupState::toggleSecondary,
                onDone = {
                    val startNow = setupState.startWhenTargetsChosen
                    setupState.startWhenTargetsChosen = false
                    navController.popBackStack(IdleRoutes.HOME, inclusive = false)
                    val targets = setupState.targets
                    if (startNow && targets != null) {
                        onTimerStart(setupState.sets, setupState.restSeconds, targets)
                    }
                }
            )
        }
        composable(IdleRoutes.MUSCLE_REGIONS) {
            MuscleRegionsScreen(
                state = muscleState,
                onRegionClick = { navController.navigate(IdleRoutes.muscleGroups(it)) }
            )
        }
        composable(IdleRoutes.MUSCLE_GROUPS) { entry ->
            val region = entry.arguments?.getString("region")
                ?.let { name -> BodyRegion.entries.firstOrNull { it.name == name } }
                ?: BodyRegion.UPPER
            MuscleGroupsScreen(
                region = region,
                state = muscleState,
                onOpen = { navController.navigate(IdleRoutes.muscleDetail(it)) }
            )
        }
        composable(IdleRoutes.MUSCLE_DETAIL) { entry ->
            val group = entry.arguments?.getString("group")
                ?.let { name -> MuscleGroup.entries.firstOrNull { it.name == name } }
                ?: return@composable
            MuscleDetailScreen(
                group = group,
                state = muscleState,
                onToggle = { muscleViewModel.toggle(group) }
            )
        }
    }
}
