package com.agusbrunero.routinetracker.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agusbrunero.routinetracker.features.routines.editor.RoutineEditorScreen
import com.agusbrunero.routinetracker.features.routines.list.RoutineListScreen

object RoutineDestinations {
    const val ROUTINE_LIST_ROUTE = "routine_list"
    const val ROUTINE_EDITOR_ROUTE = "routine_editor?routineId={routineId}"

    fun routineEditorRoute(routineId: Long? = null): String {
        return if (routineId != null && routineId > 0) {
            "routine_editor?routineId=$routineId"
        } else {
            "routine_editor"
        }
    }
}

@Composable
fun RoutineTrackerNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = RoutineDestinations.ROUTINE_LIST_ROUTE
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(RoutineDestinations.ROUTINE_LIST_ROUTE) {
            RoutineListScreen(
                onAddRoutineClick = {
                    navController.navigate(RoutineDestinations.routineEditorRoute())
                },
                onEditRoutineClick = { routineId ->
                    navController.navigate(RoutineDestinations.routineEditorRoute(routineId))
                }
            )
        }

        composable(
            route = RoutineDestinations.ROUTINE_EDITOR_ROUTE,
            arguments = listOf(
                navArgument("routineId") {
                    type = NavType.LongType
                    defaultValue = 0L
                }
            )
        ) {
            RoutineEditorScreen(
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
