package com.example.wearostrainingmanagement.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.example.wearostrainingmanagement.data.muscles.BodyRegion

/** Routes of the setup flow shown before a workout starts. */
private object IdleRoutes {
    const val HOME = "home"
    const val MUSCLE_REGIONS = "muscles"
    const val MUSCLE_GROUPS = "muscles/{region}"
    fun muscleGroups(region: BodyRegion) = "muscles/${region.name}"
}

/**
 * Setup flow: the Muscles / Sets / Rest pager, plus the muscle picker screens.
 * Uses Wear's SwipeDismissableNavHost so swiping right goes back a level.
 */
@Composable
fun IdleNavigation(
    muscleViewModel: MuscleViewModel,
    onTimerStart: (sets: Int, restTimeSeconds: Int) -> Unit,
) {
    val navController = rememberSwipeDismissableNavController()
    // Hoisted above the NavHost so picks survive a trip to the muscle screens.
    val setupState = rememberWorkoutSetupState()
    val muscleState by muscleViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { muscleViewModel.refreshToday() }

    SwipeDismissableNavHost(navController = navController, startDestination = IdleRoutes.HOME) {
        composable(IdleRoutes.HOME) {
            NumberPickerScreen(
                onTimerStart = onTimerStart,
                setupState = setupState,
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
                onToggle = muscleViewModel::toggle
            )
        }
    }
}
