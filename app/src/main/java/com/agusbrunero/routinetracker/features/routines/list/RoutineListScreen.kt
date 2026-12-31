package com.agusbrunero.routinetracker.features.routines.list

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.agusbrunero.routinetracker.core.ui.navigateOnHorizontalSwipe
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.core.ui.Dimensions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.components.ActionTooltip
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.features.routines.list.components.RoutineCard
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

@Composable
fun RoutineListScreen(
    onAddRoutineClick: () -> Unit,
    onEditRoutineClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    RoutineListContent(
        uiState = uiState,
        onTabSelected = viewModel::selectTab,
        onAddRoutineClick = onAddRoutineClick,
        onEditRoutineClick = onEditRoutineClick,
        onArchiveToggleClick = { id ->
            if (uiState.selectedTab == RoutineListTab.ACTIVE) {
                viewModel.archiveRoutine(id)
            } else {
                viewModel.unarchiveRoutine(id)
            }
        },
        onDeleteRoutineClick = viewModel::deleteRoutine,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineListContent(
    uiState: RoutineListUiState,
    onTabSelected: (RoutineListTab) -> Unit,
    onAddRoutineClick: () -> Unit,
    onEditRoutineClick: (Long) -> Unit,
    onArchiveToggleClick: (Long) -> Unit,
    onDeleteRoutineClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var routineToDelete by remember { mutableStateOf<Routine?>(null) }

    val dialogContext = LocalContext.current
    routineToDelete?.let { targetRoutine ->
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text(dialogContext.getString(R.string.delete_routine_dialog_title)) },
            text = { Text(dialogContext.getString(R.string.delete_routine_dialog_message, targetRoutine.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRoutineClick(targetRoutine.id)
                        routineToDelete = null
                    }
                ) {
                    Text(dialogContext.getString(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { routineToDelete = null }) {
                    Text(dialogContext.getString(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.routine_list_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            val label = stringResource(R.string.add_routine_content_description)
            ActionTooltip(label) {
                FloatingActionButton(
                    onClick = onAddRoutineClick,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.Add, contentDescription = label)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("routine_list_content")
                .navigateOnHorizontalSwipe(
                    onNext = { onTabSelected(RoutineListTab.ARCHIVED) },
                    onPrevious = { onTabSelected(RoutineListTab.ACTIVE) }
                )
        ) {
            TabRow(
                selectedTabIndex = uiState.selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = uiState.selectedTab == RoutineListTab.ACTIVE,
                    onClick = { onTabSelected(RoutineListTab.ACTIVE) },
                    text = { Text(stringResource(R.string.tab_active)) }
                )
                Tab(
                    selected = uiState.selectedTab == RoutineListTab.ARCHIVED,
                    onClick = { onTabSelected(RoutineListTab.ARCHIVED) },
                    text = { Text(stringResource(R.string.tab_archived)) }
                )
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val currentList = if (uiState.selectedTab == RoutineListTab.ACTIVE) {
                    uiState.activeRoutines
                } else {
                    uiState.archivedRoutines
                }

                if (currentList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimensions.extraLarge),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.selectedTab == RoutineListTab.ACTIVE) {
                                stringResource(R.string.empty_active_routines)
                            } else {
                                stringResource(R.string.empty_archived_routines)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(Dimensions.medium)
                    ) {
                        items(
                            items = currentList,
                            key = { it.id }
                        ) { routine ->
                            RoutineCard(
                                routine = routine,
                                onEditClick = onEditRoutineClick,
                                onArchiveToggleClick = onArchiveToggleClick,
                                onDeleteClick = { routineToDelete = it },
                                modifier = Modifier.padding(bottom = Dimensions.compact)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun RoutineListContentPreview() {
    RoutineTrackerTheme {
        RoutineListContent(
            uiState = RoutineListUiState(
                activeRoutines = listOf(
                    Routine(
                        id = 1,
                        title = "Morning Workout",
                        description = "30 mins of exercise",
                        valueType = ValueType.CHECKBOX,
                        recurrenceType = RecurrenceType.DAYS_OF_WEEK
                    ),
                    Routine(
                        id = 2,
                        title = "Read Book",
                        description = "20 pages",
                        valueType = ValueType.NUMERIC,
                        targetValue = 20f,
                        unit = "pages",
                        recurrenceType = RecurrenceType.DAYS_OF_WEEK
                    )
                ),
                isLoading = false
            ),
            onTabSelected = {},
            onAddRoutineClick = {},
            onEditRoutineClick = {},
            onArchiveToggleClick = {},
            onDeleteRoutineClick = {}
        )
    }
}
