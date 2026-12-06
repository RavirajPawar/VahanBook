package com.vahanbook.app.ui.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import com.vahanbook.app.util.Formatters
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VahanDatePickerDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    // Material 3 DatePicker interprets selectedDateMillis in UTC midnight; convert IST date cleanly.
    val initialUtcMillis = rememberUtcMidnightMillis(initialDateMillis)
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedUtc = datePickerState.selectedDateMillis ?: initialUtcMillis
                    val localDate = Instant.ofEpochMilli(selectedUtc)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                    val istStartOfDay = localDate
                        .atStartOfDay(Formatters.IST_ZONE)
                        .toInstant()
                        .toEpochMilli()
                    onDateSelected(istStartOfDay)
                    onDismiss()
                }
            ) {
                Text("Select")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

private fun rememberUtcMidnightMillis(epochMillis: Long): Long {
    val safeMillis = if (epochMillis > 0L) epochMillis else System.currentTimeMillis()
    val localDate = Instant.ofEpochMilli(safeMillis)
        .atZone(Formatters.IST_ZONE)
        .toLocalDate()
    return localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}
