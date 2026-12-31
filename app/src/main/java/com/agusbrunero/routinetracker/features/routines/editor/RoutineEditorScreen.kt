package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.core.ui.Dimensions
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.model.RecurrenceType
import com.agusbrunero.routinetracker.core.model.ValueType
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.core.ui.components.ReminderStatus
import com.agusbrunero.routinetracker.core.ui.components.WheelPicker
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
fun RoutineEditorScreen(
    onBackClick: () -> Unit,
    reminderAccess: ReminderAccess,
    onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutineEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onBackClick()
        }
    }

    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(uri)
            picker = null
        }
    }

    uiState.draft?.let { draft ->
        BackHandler { viewModel.cancelCrop() }
        BannerCropScreen(
            draft = draft,
            applying = uiState.importingPhoto,
            onCancel = viewModel::cancelCrop,
            onApply = viewModel::applyCrop,
            modifier = modifier
        )
        return
    }

    picker?.let { page ->
        BackHandler { picker = null }
        AppearancePicker(
            picker = page,
            banner = uiState.banner,
            icon = uiState.icon,
            photo = uiState.photo?.preview,
            onBack = { picker = null },
            onBanner = {
                viewModel.onBannerChanged(it)
                picker = null
            },
            onIcon = {
                viewModel.onIconChanged(it)
                picker = null
            },
            onPickPhoto = { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            modifier = modifier
        )
        return
    }

    RoutineEditorContent(
        uiState = uiState,
        onBannerClick = { picker = Picker.BANNER },
        onIconClick = { picker = Picker.ICON },
        onBackClick = onBackClick,
        onTitleChanged = viewModel::onTitleChanged,
        onDescriptionChanged = viewModel::onDescriptionChanged,
        onValueTypeChanged = viewModel::onValueTypeChanged,
        onTargetValueChanged = viewModel::onTargetValueChanged,
        onUnitChanged = viewModel::onUnitChanged,
        onRecurrenceTypeChanged = viewModel::onRecurrenceTypeChanged,
        onDayOfWeekToggled = viewModel::onDayOfWeekToggled,
        onRecurrenceIntervalChanged = viewModel::onRecurrenceIntervalChanged,
        onDayOfMonthChanged = viewModel::onDayOfMonthChanged,
        onYearMonthChanged = viewModel::onYearMonthChanged,
        onYearDayChanged = viewModel::onYearDayChanged,
        onStartDateChanged = viewModel::onStartDateChanged,
        onCarryOverToggled = viewModel::onCarryOverToggled,
        onReminderTimeChanged = viewModel::onReminderTimeChanged,
        onSaveClick = viewModel::saveRoutine,
        reminderAccess = reminderAccess,
        onRequestAccess = onRequestAccess,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorContent(
    uiState: RoutineEditorUiState,
    onBannerClick: () -> Unit,
    onIconClick: () -> Unit,
    onBackClick: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onValueTypeChanged: (ValueType) -> Unit,
    onTargetValueChanged: (String) -> Unit,
    onUnitChanged: (String) -> Unit,
    onRecurrenceTypeChanged: (RecurrenceType) -> Unit,
    onDayOfWeekToggled: (Int) -> Unit,
    onRecurrenceIntervalChanged: (Int) -> Unit,
    onDayOfMonthChanged: (Int) -> Unit,
    onYearMonthChanged: (Int) -> Unit,
    onYearDayChanged: (Int) -> Unit,
    onStartDateChanged: (LocalDate) -> Unit,
    onCarryOverToggled: (Boolean) -> Unit,
    onReminderTimeChanged: (LocalTime?) -> Unit,
    onSaveClick: () -> Unit,
    reminderAccess: ReminderAccess,
    onRequestAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTimePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    // Dialogs and popups have their own window, whose default locale can differ from the app's.
    val dialogContext = LocalContext.current
    val configuration = LocalConfiguration.current
    if (showTimePicker) {
        val initialHour = uiState.reminderTime?.hour ?: 8
        val initialMinute = uiState.reminderTime?.minute ?: 0
        val timePickerState = rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true
        )

        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReminderTimeChanged(LocalTime.of(timePickerState.hour, timePickerState.minute))
                        showTimePicker = false
                    }
                ) {
                    Text(dialogContext.getString(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(dialogContext.getString(R.string.action_cancel))
                }
            },
            text = {
                CompositionLocalProvider(LocalContext provides dialogContext, LocalConfiguration provides configuration) {
                    TimePicker(state = timePickerState)
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = uiState.startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selectedLocalDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            onStartDateChanged(selectedLocalDate)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(dialogContext.getString(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(dialogContext.getString(R.string.action_cancel))
                }
            }
        ) {
            CompositionLocalProvider(LocalContext provides dialogContext, LocalConfiguration provides configuration) {
                DatePicker(state = datePickerState)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (uiState.isEditing) stringResource(R.string.editor_title_edit)
                        else stringResource(R.string.editor_title_new)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_cancel)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onSaveClick,
                        enabled = !uiState.isSaving && !uiState.isLoading && !uiState.importingPhoto
                    ) {
                        if (uiState.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.padding(Dimensions.small))
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = stringResource(R.string.action_save)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(Dimensions.medium),
                verticalArrangement = Arrangement.spacedBy(Dimensions.medium)
            ) {
                RoutineHeader(
                    banner = uiState.banner,
                    photo = uiState.photo?.preview,
                    icon = uiState.icon,
                    onBannerClick = { if (!uiState.importingPhoto) onBannerClick() },
                    onIconClick = onIconClick
                )
                if (uiState.importingPhoto) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                if (uiState.photoError) {
                    Text(stringResource(R.string.appearance_photo_error), color = MaterialTheme.colorScheme.error)
                }

                // Title
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChanged,
                    label = { Text(stringResource(R.string.label_title)) },
                    isError = uiState.titleError,
                    supportingText = if (uiState.titleError) {
                        { Text(stringResource(R.string.error_title_empty)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Description
                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = onDescriptionChanged,
                    label = { Text(stringResource(R.string.label_description)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Value Type Selection
                Text(
                    text = stringResource(R.string.label_value_type),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.small)
                ) {
                    FilterChip(
                        selected = uiState.valueType == ValueType.CHECKBOX,
                        onClick = { onValueTypeChanged(ValueType.CHECKBOX) },
                        label = { Text(stringResource(R.string.value_type_checkbox)) }
                    )
                    FilterChip(
                        selected = uiState.valueType == ValueType.NUMERIC,
                        onClick = { onValueTypeChanged(ValueType.NUMERIC) },
                        label = { Text(stringResource(R.string.value_type_numeric)) }
                    )
                    FilterChip(
                        selected = uiState.valueType == ValueType.RATING,
                        onClick = { onValueTypeChanged(ValueType.RATING) },
                        label = { Text(stringResource(R.string.value_type_rating)) }
                    )
                }

                // If Numeric, Target Value and Unit
                if (uiState.valueType == ValueType.NUMERIC) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimensions.compact)
                    ) {
                        OutlinedTextField(
                            value = uiState.targetValue,
                            onValueChange = onTargetValueChanged,
                            label = { Text(stringResource(R.string.label_target_value)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = uiState.targetError,
                            supportingText = if (uiState.targetError) {
                                { Text(stringResource(R.string.error_target_invalid)) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = uiState.unit,
                            onValueChange = onUnitChanged,
                            label = { Text(stringResource(R.string.label_unit)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Recurrence Selector Header
                Text(
                    text = stringResource(R.string.label_recurrence_type),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Dropdown for Recurrence Type
                var recurrenceDropdownExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = recurrenceDropdownExpanded,
                    onExpandedChange = { recurrenceDropdownExpanded = !recurrenceDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val labelRes = when (uiState.recurrenceType) {
                        RecurrenceType.DAYS_OF_WEEK -> R.string.recurrence_days_of_week
                        RecurrenceType.MONTHLY -> R.string.recurrence_monthly
                        RecurrenceType.YEARLY -> R.string.recurrence_yearly
                        RecurrenceType.ONE_TIME -> R.string.recurrence_one_time
                        RecurrenceType.EVERY_N_DAYS -> R.string.recurrence_every_n_days
                    }
                    OutlinedTextField(
                        value = stringResource(labelRes),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = recurrenceDropdownExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = recurrenceDropdownExpanded,
                        onDismissRequest = { recurrenceDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(dialogContext.getString(R.string.recurrence_days_of_week)) },
                            onClick = {
                                onRecurrenceTypeChanged(RecurrenceType.DAYS_OF_WEEK)
                                recurrenceDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(dialogContext.getString(R.string.recurrence_monthly)) },
                            onClick = {
                                onRecurrenceTypeChanged(RecurrenceType.MONTHLY)
                                recurrenceDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(dialogContext.getString(R.string.recurrence_yearly)) },
                            onClick = {
                                onRecurrenceTypeChanged(RecurrenceType.YEARLY)
                                recurrenceDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(dialogContext.getString(R.string.recurrence_one_time)) },
                            onClick = {
                                onRecurrenceTypeChanged(RecurrenceType.ONE_TIME)
                                recurrenceDropdownExpanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(dialogContext.getString(R.string.recurrence_every_n_days)) },
                            onClick = {
                                onRecurrenceTypeChanged(RecurrenceType.EVERY_N_DAYS)
                                recurrenceDropdownExpanded = false
                            }
                        )
                    }
                }

                // 1) DAYS_OF_WEEK UI
                if (uiState.recurrenceType == RecurrenceType.DAYS_OF_WEEK) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                        Text(
                            text = stringResource(R.string.label_days_of_week),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Dimensions.extraSmall),
                            verticalArrangement = Arrangement.spacedBy(Dimensions.extraSmall)
                        ) {
                            val dayList = listOf(
                                1 to R.string.day_mon,
                                2 to R.string.day_tue,
                                4 to R.string.day_wed,
                                8 to R.string.day_thu,
                                16 to R.string.day_fri,
                                32 to R.string.day_sat,
                                64 to R.string.day_sun
                            )
                            dayList.forEach { (bit, nameRes) ->
                                val isSelected = (uiState.daysOfWeekBitmask and bit) != 0
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onDayOfWeekToggled(bit) },
                                    label = { Text(stringResource(nameRes)) }
                                )
                            }
                        }
                        if (uiState.daysOfWeekError) {
                            Text(
                                text = stringResource(R.string.error_days_of_week_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // 2) MONTHLY UI
                if (uiState.recurrenceType == RecurrenceType.MONTHLY) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                        Text(
                            text = stringResource(R.string.label_day_of_month),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        WheelPicker(
                            items = (1..31).toList(),
                            selectedItem = uiState.dayOfMonth,
                            onItemSelected = onDayOfMonthChanged,
                            labelProvider = { it.toString() }
                        )
                    }
                }

                // 3) YEARLY UI
                if (uiState.recurrenceType == RecurrenceType.YEARLY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimensions.medium)
                    ) {
                        val monthNames = remember {
                            mapOf<Int, Int>(
                                1 to R.string.month_1, 2 to R.string.month_2, 3 to R.string.month_3,
                                4 to R.string.month_4, 5 to R.string.month_5, 6 to R.string.month_6,
                                7 to R.string.month_7, 8 to R.string.month_8, 9 to R.string.month_9,
                                10 to R.string.month_10, 11 to R.string.month_11, 12 to R.string.month_12
                            )
                        }
                        val resolvedMonthNames: Map<Int, String> = monthNames.mapValues { (_, resId) ->
                            stringResource(resId)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                            Text(
                                text = stringResource(R.string.label_day_of_year_month),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WheelPicker(
                                items = (1..12).toList(),
                                selectedItem = uiState.yearMonth,
                                onItemSelected = onYearMonthChanged,
                                labelProvider = { mVal -> resolvedMonthNames[mVal] ?: "" }
                            )
                        }

                        val maxDays = uiState.maxYearDay
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                            Text(
                                text = stringResource(R.string.label_day_of_year_day),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            WheelPicker(
                                items = (1..maxDays).toList(),
                                selectedItem = uiState.yearDay.coerceAtMost(maxDays),
                                onItemSelected = onYearDayChanged,
                                labelProvider = { it.toString() }
                            )
                        }
                    }
                }

                // 4) ONE_TIME UI
                if (uiState.recurrenceType == RecurrenceType.ONE_TIME) {
                    val formattedDate = uiState.startDate.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(configuration.locales[0]))
                    OutlinedTextField(
                        value = formattedDate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_start_date)) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = stringResource(R.string.label_start_date),
                                modifier = Modifier.clickable { showDatePicker = true }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showDatePicker = true }
                    )
                }

                // 5) EVERY_N_DAYS UI
                if (uiState.recurrenceType == RecurrenceType.EVERY_N_DAYS) {
                    OutlinedTextField(
                        value = uiState.recurrenceInterval.toString(),
                        onValueChange = { input ->
                            input.toIntOrNull()?.let { onRecurrenceIntervalChanged(it) }
                        },
                        label = { Text(stringResource(R.string.label_every_n_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = uiState.recurrenceIntervalError,
                        supportingText = if (uiState.recurrenceIntervalError) {
                            { Text(stringResource(R.string.error_every_n_days_invalid)) }
                        } else null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(Dimensions.small))

                // Carry Over Switch
                if (uiState.recurrenceType == RecurrenceType.ONE_TIME) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_carry_over),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.label_carry_over_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimensions.medium))
                        Switch(
                            checked = uiState.carryOverEnabled,
                            onCheckedChange = onCarryOverToggled
                        )
                    }

                    Spacer(modifier = Modifier.height(Dimensions.small))

                }

                if (uiState.reminderTime != null) {
                    ReminderStatus(reminderAccess, onRequestAccess)
                }
                // Reminder Time Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_reminder_time),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = uiState.reminderTime?.format(DateTimeFormatter.ofPattern("HH:mm"))
                                ?: stringResource(R.string.label_no_reminder),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.extraSmall)) {
                        if (uiState.reminderTime != null) {
                            IconButton(onClick = { onReminderTimeChanged(null) }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.label_clear_time)
                                )
                            }
                        }
                        IconButton(onClick = { showTimePicker = true }) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = stringResource(R.string.label_select_time)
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
private fun RoutineEditorContentPreview() {
    RoutineTrackerTheme {
        RoutineEditorContent(
            uiState = RoutineEditorUiState(
                title = "Read 30 mins",
                description = "Daily evening reading habit",
                valueType = ValueType.NUMERIC,
                targetValue = "30",
                unit = "mins",
                carryOverEnabled = true,
                reminderTime = LocalTime.of(21, 0)
            ),
            onBannerClick = {},
            onIconClick = {},
            onBackClick = {},
            onTitleChanged = {},
            onDescriptionChanged = {},
            onValueTypeChanged = {},
            onTargetValueChanged = {},
            onUnitChanged = {},
            onRecurrenceTypeChanged = {},
            onDayOfWeekToggled = {},
            onRecurrenceIntervalChanged = {},
            onDayOfMonthChanged = {},
            onYearMonthChanged = {},
            onYearDayChanged = {},
            onStartDateChanged = {},
            onCarryOverToggled = {},
            onReminderTimeChanged = {},
            onSaveClick = {},
            reminderAccess = ReminderAccess.NOTIFICATIONS,
            onRequestAccess = {}
        )
    }
}
