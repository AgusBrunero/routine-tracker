package com.agusbrunero.routinetracker.navigation

import android.content.res.Configuration
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.features.agenda.AgendaScreen
import com.agusbrunero.routinetracker.features.routines.editor.RoutineEditorScreen
import com.agusbrunero.routinetracker.features.routines.list.RoutineListScreen
import com.agusbrunero.routinetracker.features.settings.SettingsScreen
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

object RoutineDestinations {
    const val AGENDA_ROUTE = "agenda"
    const val ROUTINE_LIST_ROUTE = "routine_list"
    const val ANALYTICS_ROUTE = "analytics"
    const val SETTINGS_ROUTE = "settings"
    const val ROUTINE_EDITOR_ROUTE = "routine_editor?routineId={routineId}"
    fun routineEditorRoute(routineId: Long? = null): String =
        if (routineId != null && routineId > 0) "routine_editor?routineId=$routineId" else "routine_editor"
}

private enum class MainDestination(val route: String, val label: Int, val icon: Int) {
    AGENDA(RoutineDestinations.AGENDA_ROUTE, R.string.agenda_title, R.drawable.ic_list_alt),
    ROUTINES(RoutineDestinations.ROUTINE_LIST_ROUTE, R.string.routine_list_title, R.drawable.ic_edit_calendar),
    ANALYTICS(RoutineDestinations.ANALYTICS_ROUTE, R.string.analytics_title, R.drawable.ic_planner_review),
    SETTINGS(RoutineDestinations.SETTINGS_ROUTE, R.string.settings_title, R.drawable.ic_settings)
}

@Composable
fun RoutineTrackerNavGraph(reminderAccess: ReminderAccess, onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = RoutineDestinations.AGENDA_ROUTE) {
    val onNavigate: (String) -> Unit = { destination ->
        navController.navigate(destination) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    NavHost(navController, startDestination,
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None }, popExitTransition = { ExitTransition.None }) {
        composable(RoutineDestinations.AGENDA_ROUTE) {
            MainDestinationLayout(RoutineDestinations.AGENDA_ROUTE, onNavigate) { AgendaScreen() }
        }
        composable(RoutineDestinations.ROUTINE_LIST_ROUTE) {
            MainDestinationLayout(RoutineDestinations.ROUTINE_LIST_ROUTE, onNavigate) {
                RoutineListScreen(onAddRoutineClick = { navController.navigate(RoutineDestinations.routineEditorRoute()) },
                    onEditRoutineClick = { navController.navigate(RoutineDestinations.routineEditorRoute(it)) })
            }
        }
        composable(RoutineDestinations.ANALYTICS_ROUTE) {
            MainDestinationLayout(RoutineDestinations.ANALYTICS_ROUTE, onNavigate) { AnalyticsPlaceholder() }
        }
        composable(RoutineDestinations.SETTINGS_ROUTE) {
            MainDestinationLayout(RoutineDestinations.SETTINGS_ROUTE, onNavigate) {
                SettingsScreen(reminderAccess, onRequestAccess)
            }
        }
        composable(RoutineDestinations.ROUTINE_EDITOR_ROUTE, arguments = listOf(
            navArgument("routineId") { type = NavType.LongType; defaultValue = 0L }
        )) {
            RoutineEditorScreen(
                onBackClick = { navController.popBackStack() },
                reminderAccess = reminderAccess,
                onRequestAccess = onRequestAccess
            )
        }
    }
}

/** The bar and its insets belong to the destination, so an outgoing screen never resizes. */
@Composable
internal fun MainDestinationLayout(route: String, onNavigate: (String) -> Unit, content: @Composable () -> Unit) {
    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { MainNavigationBar(route, onNavigate) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) { content() }
    }
}
@Composable
private fun MainNavigationBar(route: String, onNavigate: (String) -> Unit) {
    NavigationBar {
        MainDestination.entries.forEach { destination ->
            NavigationBarItem(selected = route == destination.route, onClick = { onNavigate(destination.route) },
                icon = { Icon(painterResource(destination.icon), null) },
                label = { Text(stringResource(destination.label)) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnalyticsPlaceholder() {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.analytics_title)) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background)) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).padding(Dimensions.large), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.analytics_coming_soon), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NavigationPreview() { RoutineTrackerTheme { MainNavigationBar(RoutineDestinations.AGENDA_ROUTE, {}) } }

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AnalyticsPreview() { RoutineTrackerTheme { AnalyticsPlaceholder() } }

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DestinationLayoutPreview() { RoutineTrackerTheme {
    MainDestinationLayout(RoutineDestinations.AGENDA_ROUTE, {}) { Box(Modifier.fillMaxSize()) }
} }
