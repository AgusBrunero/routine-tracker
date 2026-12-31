package com.agusbrunero.routinetracker.features.routines.editor

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class RecurrenceSelectorsTest {
    @get:Rule val ui = createComposeRule()

    @Test fun compactSpanishWeekUsesDistinctInitials() =
        verifyWeek(288, 1f, listOf("L", "M", "X", "J", "V", "S", "D"))

    @Test fun wideSpanishWeekUsesThreeLetters() =
        verifyWeek(380, 1f, listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"))

    @Test fun enlargedTextStillKeepsOneRow() =
        verifyWeek(380, 1.8f, listOf("L", "M", "X", "J", "V", "S", "D"))

    private fun verifyWeek(width: Int, fontScale: Float, labels: List<String>) {
        val mask = mutableIntStateOf(127)
        ui.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("es")) }
            val context = LocalContext.current.createConfigurationContext(config)
            CompositionLocalProvider(
                LocalConfiguration provides config,
                LocalContext provides context,
                LocalDensity provides Density(LocalDensity.current.density, fontScale)
            ) {
                RoutineTrackerTheme {
                    Box(Modifier.width(width.dp)) {
                        WeekdaySelector(mask.intValue, false) { mask.intValue = mask.intValue xor it }
                    }
                }
            }
        }
        val bounds = labels.map {
            ui.onNodeWithText(it).assertIsDisplayed().assertIsOn().fetchSemanticsNode().boundsInRoot
        }
        bounds.zipWithNext().forEach { (first, next) ->
            assertEquals(first.center.y, next.center.y, 1f)
            assertTrue(first.right <= next.left)
        }
        ui.onNodeWithText(labels[2]).performClick().assertIsOff()
        ui.runOnIdle { assertEquals(123, mask.intValue) }
    }

    @Test fun monthlyGridStartsAtOneAndAlignsLastRowWithFirst() {
        ui.setContent { RoutineTrackerTheme { RecurringDaySelector(31, {}) } }
        fun bounds(day: Int) = ui.onNodeWithText(day.toString()).fetchSemanticsNode().boundsInRoot
        for (day in 1..31) {
            val column = (day - 1) % 7 + 1
            val first = day - column + 1
            assertEquals(bounds(column).center.x, bounds(day).center.x, 1f)
            assertEquals(bounds(first).center.y, bounds(day).center.y, 1f)
            if (day > 7) assertTrue(bounds(day).top >= bounds(day - 7).bottom)
        }
        ui.onNodeWithText("31").assertIsSelected()
    }
}
