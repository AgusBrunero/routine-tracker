package com.agusbrunero.routinetracker.features.agenda

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import java.time.temporal.ChronoUnit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.agusbrunero.routinetracker.core.ui.iconCatalog
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.components.ActionIconButton
import com.agusbrunero.routinetracker.core.model.*
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun AgendaScreen(viewModel: AgendaViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var numericItem by remember { mutableStateOf<AgendaItem?>(null) }
    var completedExpanded by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(state.date) { numericItem = null }
    AgendaContent(state, viewModel::selectDate, { showDatePicker = true },
        viewModel::setChecked, { numericItem = it }, viewModel::setRating, viewModel::clear,
        viewModel::retry, viewModel::dismissError, completedExpanded = completedExpanded,
        onToggleCompleted = { completedExpanded = !completedExpanded })
    if (showDatePicker) {
        AgendaDateDialog(state.date, { showDatePicker = false }) {
            viewModel.selectDate(it)
            showDatePicker = false
        }
    }
    numericItem?.let { item ->
        NumericEntryDialog(item, { numericItem = null }) { value ->
            viewModel.setNumeric(item, value)
            numericItem = null
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaContent(
    state: AgendaUiState,
    onDateSelected: (LocalDate) -> Unit,
    onPickDate: () -> Unit,
    onChecked: (AgendaItem, Boolean) -> Unit,
    onNumeric: (AgendaItem) -> Unit,
    onRating: (AgendaItem, RatingLevel) -> Unit,
    onClear: (AgendaItem) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    completedExpanded: Boolean = true,
    onToggleCompleted: () -> Unit = {}
) {
    val today = LocalDate.now()
    val pager = rememberPagerState(initialPage = agendaPage(state.date), pageCount = { AgendaPageCount })
    val latestDate by rememberUpdatedState(state.date)
    val latestSelection by rememberUpdatedState(onDateSelected)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { page ->
            val date = AgendaFirstDate.plusDays(page.toLong())
            if (date != latestDate) latestSelection(date)
        }
    }
    LaunchedEffect(state.date) {
        val page = agendaPage(state.date)
        if (page != pager.settledPage) {
            if (kotlin.math.abs(page - pager.currentPage) <= 1) pager.animateScrollToPage(page)
            else pager.scrollToPage(page)
        }
    }
    Scaffold(modifier = modifier, topBar = {
        TopAppBar(title = { Text(stringResource(R.string.agenda_title)) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.background))
    }, floatingActionButtonPosition = FabPosition.Start, floatingActionButton = {
        if (state.date != today) {
            OutlinedButton(
                onClick = { onDateSelected(today) },
                shape = MaterialTheme.shapes.extraLarge,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = BorderStroke(Dimensions.thinBorder, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(horizontal = Dimensions.medium, vertical = Dimensions.small)
            ) {
                Icon(
                    painterResource(if (state.date.isBefore(today)) R.drawable.ic_turn_right else R.drawable.ic_turn_left),
                    contentDescription = null,
                    modifier = Modifier.size(Dimensions.compactIcon)
                )
                Spacer(Modifier.width(Dimensions.small))
                Text(stringResource(R.string.agenda_today), style = MaterialTheme.typography.labelLarge)
            }
        }
    }) { padding ->
        HorizontalPager(state = pager, beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize().padding(padding).testTag("agenda_content"),
            key = { it }) { page ->
            val pageDate = AgendaFirstDate.plusDays(page.toLong())
            Box(if (page == pager.currentPage) Modifier else Modifier.clearAndSetSemantics {}) {
                AgendaDayContent(state.forDate(pageDate), onDateSelected, onPickDate,
                    onChecked, onNumeric, onRating, onClear, onRetry, onDismissError,
                    completedExpanded, onToggleCompleted,
                    controlsEnabled = !pager.isScrollInProgress && pageDate == state.date)
            }
        }
    }
}

private val AgendaFirstDate = LocalDate.of(1, 1, 1)
private val AgendaPageCount = ChronoUnit.DAYS.between(AgendaFirstDate, LocalDate.of(9999, 12, 31)).toInt() + 1
private fun agendaPage(date: LocalDate): Int = ChronoUnit.DAYS.between(AgendaFirstDate, date).toInt().coerceIn(0, AgendaPageCount - 1)

@Composable
private fun AgendaDayContent(
    state: AgendaUiState,
    onDateSelected: (LocalDate) -> Unit,
    onPickDate: () -> Unit,
    onChecked: (AgendaItem, Boolean) -> Unit,
    onNumeric: (AgendaItem) -> Unit,
    onRating: (AgendaItem, RatingLevel) -> Unit,
    onClear: (AgendaItem) -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    completedExpanded: Boolean,
    onToggleCompleted: () -> Unit,
    controlsEnabled: Boolean
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val (completed, pending) = remember(state.items) { state.items.partition { it.isCompleted } }
    Column(Modifier.fillMaxSize().padding(horizontal = Dimensions.medium)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            ActionIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.agenda_previous_day)) {
                onDateSelected(state.date.minusDays(1))
            }
            TextButton(onClick = onPickDate) { Text(state.date.format(formatter)) }
            ActionIconButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.agenda_next_day)) {
                onDateSelected(state.date.plusDays(1))
            }
        }

        if (state.saveFailed) {
            Text(stringResource(R.string.agenda_save_error), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onDismissError) { Text(stringResource(R.string.action_close)) }
        }
        when {
            state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.loadFailed -> {
                Text(stringResource(R.string.agenda_load_error))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.agenda_retry)) }
            }
            state.items.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.agenda_empty), style = MaterialTheme.typography.bodyLarge)
            }
            else -> {
                Text(stringResource(R.string.agenda_progress, state.completedCount, state.items.size),
                    style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(progress = { state.progress },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().padding(vertical = Dimensions.small))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(Dimensions.small),
                    contentPadding = PaddingValues(bottom = Dimensions.fabClearance)) {
                    items(pending, key = { "${it.routine.id}:${it.originalDate ?: it.targetDate}" }) { item ->
                        AgendaItemCard(item, controlsEnabled && !state.isSaving, onChecked, onNumeric, onRating, onClear)
                    }
                    if (completed.isNotEmpty()) {
                        item(key = "completed_header") {
                            Row(Modifier.fillMaxWidth().heightIn(min = Dimensions.minimumTouchTarget)
                                .clickable(role = Role.Button, onClick = onToggleCompleted),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(stringResource(R.string.agenda_completed), modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(Modifier.size(Dimensions.minimumTouchTarget), contentAlignment = Alignment.Center) {
                                    Icon(if (completedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        stringResource(if (completedExpanded) R.string.hide_completed else R.string.show_completed))
                                }
                            }
                        }
                        if (completedExpanded) {
                            items(completed, key = { "${it.routine.id}:${it.originalDate ?: it.targetDate}" }) { item ->
                                AgendaItemCard(item, controlsEnabled && !state.isSaving, onChecked, onNumeric, onRating, onClear)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgendaItemCard(item: AgendaItem, enabled: Boolean,
    onChecked: (AgendaItem, Boolean) -> Unit, onNumeric: (AgendaItem) -> Unit,
    onRating: (AgendaItem, RatingLevel) -> Unit, onClear: (AgendaItem) -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val foreground = if (item.isCompleted) muted else MaterialTheme.colorScheme.onSurface
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = if (item.isCompleted) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = foreground)) {
        Column(Modifier.padding(Dimensions.medium), verticalArrangement = Arrangement.spacedBy(Dimensions.small)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                if (item.routine.valueType == ValueType.CHECKBOX) {
                    Checkbox(checked = item.isCompleted, enabled = enabled,
                        onCheckedChange = { onChecked(item, it) },
                        colors = CheckboxDefaults.colors(checkedColor = muted),
                        modifier = Modifier.semantics { contentDescription = item.routine.title })
                }
                item.routine.icon?.let { icon ->
                    Icon(
                        painter = painterResource(iconCatalog.getValue(icon).drawable),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(item.routine.title, style = MaterialTheme.typography.titleMedium)
                    item.routine.description?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = muted)
                    }
                }
                if (item.routine.valueType == ValueType.NUMERIC) {
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                        Text(item.completion?.numericValue?.let {
                            stringResource(R.string.agenda_numeric_value, it, item.routine.unit.orEmpty())
                        } ?: stringResource(R.string.agenda_not_logged))
                        item.routine.targetValue?.let {
                            Text(stringResource(R.string.agenda_target, it, item.routine.unit.orEmpty()),
                                style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
            }
            if (item.isCarriedOver) {
                Text(stringResource(R.string.agenda_carried_from, (item.originalDate ?: item.targetDate)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalConfiguration.current.locales[0]))),
                    style = MaterialTheme.typography.bodySmall, color = muted)
            }
            if (item.routine.valueType == ValueType.RATING) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                    RatingLevel.entries.forEach { rating ->
                        FilterChip(selected = item.completion?.ratingValue == rating,
                            onClick = { onRating(item, rating) }, enabled = enabled,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (item.isCompleted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = if (item.isCompleted) muted else MaterialTheme.colorScheme.onSecondaryContainer),
                            label = { Text(stringResource(rating.labelResource)) })
                    }
                }
            }
            if (item.routine.valueType != ValueType.CHECKBOX) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (item.completion != null) {
                        TextButton(onClick = { onClear(item) }, enabled = enabled,
                            colors = ButtonDefaults.textButtonColors(contentColor = if (item.isCompleted) muted else MaterialTheme.colorScheme.primary)) {
                            Text(stringResource(R.string.agenda_clear))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (item.routine.valueType == ValueType.NUMERIC) {
                        TextButton(onClick = { onNumeric(item) }, enabled = enabled,
                            colors = ButtonDefaults.textButtonColors(contentColor = if (item.isCompleted) muted else MaterialTheme.colorScheme.primary)) {
                            Text(stringResource(R.string.agenda_log_value))
                        }
                    }
                }
            }
        }
    }
}
private val RatingLevel.labelResource: Int get() = when (this) {
    RatingLevel.GREAT -> R.string.rating_great
    RatingLevel.GOOD -> R.string.rating_good
    RatingLevel.AVERAGE -> R.string.rating_average
    RatingLevel.BAD -> R.string.rating_bad
    RatingLevel.AWFUL -> R.string.rating_awful
}

@Composable
private fun NumericEntryDialog(item: AgendaItem, onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    val dialogContext = LocalContext.current
    var input by rememberSaveable(item.routine.id, item.originalDate.toString()) {
        mutableStateOf(item.completion?.numericValue?.toString().orEmpty())
    }
    val parsed = input.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() && it >= 0f }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(item.routine.title) }, text = {
        OutlinedTextField(value = input, onValueChange = { input = it }, singleLine = true,
            label = { Text(dialogContext.getString(R.string.agenda_value)) },
            supportingText = { Text(dialogContext.getString(R.string.agenda_numeric_hint)) },
            isError = input.isNotEmpty() && parsed == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }, confirmButton = {
        TextButton(onClick = { parsed?.let(onSave) }, enabled = parsed != null) { Text(dialogContext.getString(R.string.action_save)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(dialogContext.getString(R.string.action_cancel)) } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgendaDateDialog(date: LocalDate, onDismiss: () -> Unit, onSelect: (LocalDate) -> Unit) {
    val dialogContext = LocalContext.current
    val configuration = LocalConfiguration.current
    val picker = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(onDismissRequest = onDismiss, confirmButton = {
        TextButton(enabled = picker.selectedDateMillis != null, onClick = {
            picker.selectedDateMillis?.let { onSelect(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
        }) { Text(dialogContext.getString(R.string.action_save)) }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text(dialogContext.getString(R.string.action_cancel)) } }) {
        CompositionLocalProvider(LocalContext provides dialogContext, LocalConfiguration provides configuration) {
            DatePicker(state = picker)
        }
    }
}

private fun previewItem(type: ValueType = ValueType.CHECKBOX) = AgendaItem(
    Routine(id = type.ordinal.toLong(), title = "Morning routine", valueType = type,
        recurrenceType = RecurrenceType.DAYS_OF_WEEK, targetValue = if (type == ValueType.NUMERIC) 10f else null),
    null, LocalDate.of(2026, 9, 10))

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AgendaPreview() { RoutineTrackerTheme {
    AgendaContent(AgendaUiState(items = ValueType.entries.map { previewItem(it) }, isLoading = false),
        {}, {}, { _, _ -> }, {}, { _, _ -> }, {}, {}, {})
} }

@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AgendaCardPreview() { RoutineTrackerTheme {
    AgendaItemCard(previewItem(), true, { _, _ -> }, {}, { _, _ -> }, {})
} }

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NumericDialogPreview() { RoutineTrackerTheme { NumericEntryDialog(previewItem(ValueType.NUMERIC), {}, {}) } }

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DateDialogPreview() { RoutineTrackerTheme { AgendaDateDialog(LocalDate.of(2026, 9, 10), {}, {}) } }
@Preview(showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AgendaDayPreview() { RoutineTrackerTheme {
    AgendaDayContent(AgendaUiState(items = listOf(previewItem()), isLoading = false),
        {}, {}, { _, _ -> }, {}, { _, _ -> }, {}, {}, {}, true, {}, true)
} }
