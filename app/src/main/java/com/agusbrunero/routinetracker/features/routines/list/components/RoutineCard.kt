package com.agusbrunero.routinetracker.features.routines.list.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.Routine
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.core.ui.iconCatalog
import com.agusbrunero.routinetracker.core.util.RecurrenceFormatter
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineCard(
    routine: Routine,
    onEditClick: (Long) -> Unit,
    onArchiveToggleClick: (Long) -> Unit,
    onDeleteClick: (Routine) -> Unit,
    modifier: Modifier = Modifier
) {
    val dialogContext = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimensions.cardElevation)
    ) {
        Column(
            modifier = Modifier.padding(Dimensions.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                routine.icon?.let { icon ->
                    Icon(
                        painter = painterResource(iconCatalog.getValue(icon).drawable),
                        contentDescription = null,
                        modifier = Modifier.padding(end = Dimensions.small),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.routine_options, routine.title)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(dialogContext.getString(R.string.action_edit)) },
                        onClick = {
                            menuExpanded = false
                            onEditClick(routine.id)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (routine.isArchived) dialogContext.getString(R.string.action_unarchive)
                                else dialogContext.getString(R.string.action_archive)
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onArchiveToggleClick(routine.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(dialogContext.getString(R.string.action_delete)) },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick(routine)
                        }
                    )
                }
            }

            if (!routine.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(Dimensions.extraSmall))
                Text(
                    text = routine.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(Dimensions.compact))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimensions.small),
                verticalArrangement = Arrangement.spacedBy(Dimensions.extraSmall)
            ) {
                // Value Type Chip
                val valueTypeLabel = when (routine.valueType) {
                    ValueType.CHECKBOX -> stringResource(R.string.value_type_checkbox)
                    ValueType.NUMERIC -> {
                        val targetStr = routine.targetValue?.toString()?.removeSuffix(".0").orEmpty()
                        val unitStr = routine.unit ?: ""
                        "${stringResource(R.string.value_type_numeric)}: $targetStr $unitStr".trim()
                    }
                    ValueType.RATING -> stringResource(R.string.value_type_rating)
                }
                AssistChip(
                    onClick = {},
                    label = { Text(valueTypeLabel, style = MaterialTheme.typography.labelSmall) }
                )

                // Recurrence Chip
                AssistChip(
                    onClick = {},
                    label = { Text(RecurrenceFormatter.formatRecurrence(dialogContext, routine), style = MaterialTheme.typography.labelSmall) }
                )

                // Carry Over Badge
                if (routine.carryOverEnabled) {
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.badge_carry_over), style = MaterialTheme.typography.labelSmall) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                }

                // Reminder Time Badge
                routine.reminderTime?.let { time ->
                    val timeStr = time.format(DateTimeFormatter.ofPattern("HH:mm"))
                    AssistChip(
                        onClick = {},
                        label = { Text(stringResource(R.string.badge_reminder, timeStr), style = MaterialTheme.typography.labelSmall) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            labelColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun RoutineCardPreview() {
    RoutineTrackerTheme {
        RoutineCard(
            routine = Routine(
                id = 1,
                title = "Morning Workout",
                description = "30 minutes of cardio and stretching",
                valueType = ValueType.NUMERIC,
                targetValue = 30f,
                unit = "mins",
                recurrenceType = RecurrenceType.DAYS_OF_WEEK,
                daysOfWeekBitmask = 127,
                carryOverEnabled = true,
                reminderTime = LocalTime.of(7, 30)
            ),
            onEditClick = {},
            onArchiveToggleClick = {},
            onDeleteClick = {},
            modifier = Modifier.padding(Dimensions.medium)
        )
    }
}
