package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle

private const val COLUMNS = 7

@Composable
internal fun WeekdaySelector(bitmask: Int, showError: Boolean, onToggle: (Int) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val names = remember(locale) { DayOfWeek.entries.map { it.getDisplayName(TextStyle.FULL, locale) } }
    val short = stringArrayResource(R.array.weekday_short)
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    val requiredWidth = remember(locale, measurer, style, density) {
        val pixels = short.maxOf { measurer.measure(it, style, maxLines = 1).size.width }
        with(density) { pixels.toDp() } + Dimensions.compact
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.widthIn(max = Dimensions.calendarMaxWidth).fillMaxWidth()) {
            val diameter = minOf(maxWidth / COLUMNS - Dimensions.extraSmall, Dimensions.weekdayMaxDiameter)
            val labels = if (diameter >= maxOf(Dimensions.calendarDayDiameter, requiredWidth)) {
                short
            } else {
                stringArrayResource(R.array.weekday_initials)
            }
            Row(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    val bit = 1 shl index
                    val selected = bitmask and bit != 0
                    DayCell(
                        label, selected, diameter,
                        Modifier.weight(1f)
                            .semantics { contentDescription = names[index] }
                            .toggleable(selected, role = Role.Checkbox) { onToggle(bit) },
                        weekday = true
                    )
                }
            }
        }
        if (showError) {
            Text(stringResource(R.string.error_days_of_week_empty), Modifier.align(Alignment.Start),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
internal fun RecurringDaySelector(
    selectedDay: Int,
    onDaySelected: (Int) -> Unit,
    month: Int? = null,
    onMonthSelected: (Int) -> Unit = {}
) {
    val dayCount = month?.let { Month.of(it).maxLength() } ?: 31
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = Dimensions.calendarMaxWidth).fillMaxWidth()) {
            if (month != null) MonthMenu(month, onMonthSelected)
            // These are day numbers, independent of any particular year or first weekday.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val diameter = minOf(maxWidth / COLUMNS - Dimensions.extraSmall, Dimensions.calendarDayDiameter)
                Column(Modifier.selectableGroup()) {
                    for (first in 1..dayCount step COLUMNS) {
                        Row(Modifier.fillMaxWidth()) {
                            repeat(COLUMNS) { column ->
                                val day = first + column
                                if (day <= dayCount) {
                                    val selected = day == selectedDay
                                    DayCell(
                                        day.toString(), selected, diameter,
                                        Modifier.weight(1f).selectable(selected, role = Role.RadioButton) {
                                            onDaySelected(day)
                                        }
                                    )
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            val hint = when {
                month == null && selectedDay >= 29 -> R.string.monthly_short_hint
                month == Month.FEBRUARY.value && selectedDay == 29 -> R.string.yearly_february_hint
                else -> null
            }
            if (hint != null) {
                Text(stringResource(hint), Modifier.padding(top = Dimensions.small),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DayCell(
    label: String,
    selected: Boolean,
    diameter: Dp,
    modifier: Modifier,
    weekday: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val style = if (weekday) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge
    // Keep two-digit labels inside the circle even on narrow screens with enlarged fonts.
    val maxFontSize = with(LocalDensity.current) { (diameter * 0.7f).toSp() }
    val fittedStyle = if (style.fontSize > maxFontSize) {
        style.copy(fontSize = maxFontSize, lineHeight = maxFontSize * 1.2f)
    } else style
    Box(modifier.heightIn(min = Dimensions.minimumTouchTarget), contentAlignment = Alignment.Center) {
        val background = when {
            selected -> Modifier.background(colors.primary, CircleShape)
            weekday -> Modifier.background(colors.surfaceContainerHigh, CircleShape)
            else -> Modifier
        }
        Box(Modifier.size(diameter).then(background), contentAlignment = Alignment.Center) {
            Text(label, maxLines = 1, softWrap = false, style = fittedStyle,
                color = if (selected) colors.onPrimary else colors.onSurface)
        }
    }
}

@Composable
private fun MonthMenu(month: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val names = stringArrayResource(R.array.month_names)
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(names[month - 1], style = MaterialTheme.typography.titleSmall)
            Icon(Icons.Default.ArrowDropDown, null, Modifier.rotate(if (expanded) 180f else 0f))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            names.forEachIndexed { index, name ->
                val current = month == index + 1
                DropdownMenuItem(
                    text = { Text(name) },
                    trailingIcon = if (current) { { Icon(Icons.Default.Check, null) } } else null,
                    onClick = {
                        expanded = false
                        onSelect(index + 1)
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, locale = "es", widthDp = 320)
@Preview(showBackground = true, locale = "es", widthDp = 420, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun RecurrenceSelectorsPreview() {
    RoutineTrackerTheme {
        Surface {
            Column(Modifier.padding(Dimensions.medium), verticalArrangement = Arrangement.spacedBy(Dimensions.medium)) {
                WeekdaySelector(31, false) {}
                RecurringDaySelector(31, {})
                RecurringDaySelector(29, {}, Month.FEBRUARY.value)
            }
        }
    }
}
