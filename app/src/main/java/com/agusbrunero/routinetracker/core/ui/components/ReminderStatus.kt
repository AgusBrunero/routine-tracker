package com.agusbrunero.routinetracker.core.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.agusbrunero.routinetracker.R
import com.agusbrunero.routinetracker.core.notifications.ReminderAccess
import com.agusbrunero.routinetracker.core.ui.Dimensions
import com.agusbrunero.routinetracker.ui.theme.RoutineTrackerTheme

@Composable
fun ReminderStatus(access: ReminderAccess, onRequestAccess: () -> Unit) {
    val (message, action) = when (access) {
        ReminderAccess.NOTIFICATIONS -> R.string.reminder_needs_notifications to R.string.reminder_allow_notifications
        ReminderAccess.CHANNEL -> R.string.reminder_needs_channel to R.string.reminder_channel_settings
        ReminderAccess.ALARMS -> R.string.reminder_needs_alarms to R.string.reminder_allow_alarms
        ReminderAccess.READY -> R.string.reminder_ready to null
        ReminderAccess.PAUSED -> R.string.reminder_paused to null
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(Modifier.padding(Dimensions.medium)) {
            Text(stringResource(message), style = MaterialTheme.typography.bodyMedium)
            if (action != null) {
                TextButton(onClick = onRequestAccess) { Text(stringResource(action)) }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ReminderStatusPreview() {
    RoutineTrackerTheme { ReminderStatus(ReminderAccess.ALARMS) {} }
}
