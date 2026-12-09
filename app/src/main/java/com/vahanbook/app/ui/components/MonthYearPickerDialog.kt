package com.vahanbook.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vahanbook.app.util.Formatters
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val MONTH_ITEMS: List<Pair<Int, String>> = Month.entries.map { month ->
    month.value to month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
}

@Composable
fun MonthYearPickerDialog(
    initialMonthYear: String,
    onMonthYearSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val currentDate = remember { LocalDate.now(Formatters.IST_ZONE) }
    val minYear = 1995
    val maxYear = currentDate.year

    val (initialMonth, initialYear) = remember(initialMonthYear) {
        parseMonthYearOrDefault(
            raw = initialMonthYear,
            defaultMonth = currentDate.monthValue,
            defaultYear = currentDate.year
        )
    }

    var selectedYear by remember(initialYear) {
        mutableIntStateOf(initialYear.coerceIn(minYear, maxYear))
    }
    var selectedMonth by remember(initialMonth) {
        mutableIntStateOf(initialMonth.coerceIn(1, 12))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mfg Month-Year") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (selectedYear > minYear) selectedYear-- },
                        enabled = selectedYear > minYear
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous year"
                        )
                    }

                    Text(
                        text = selectedYear.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = { if (selectedYear < maxYear) selectedYear++ },
                        enabled = selectedYear < maxYear
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next year"
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MONTH_ITEMS.chunked(3).forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowMonths.forEach { (monthNumber, label) ->
                                val isSelected = selectedMonth == monthNumber
                                if (isSelected) {
                                    FilledTonalButton(
                                        onClick = { selectedMonth = monthNumber },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { selectedMonth = monthNumber },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val formatted = String.format(Locale.US, "%02d-%04d", selectedMonth, selectedYear)
                    onMonthYearSelected(formatted)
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
    )
}

internal fun parseMonthYearOrDefault(
    raw: String,
    defaultMonth: Int,
    defaultYear: Int
): Pair<Int, Int> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return defaultMonth to defaultYear

    // Match strict MM-YYYY or M/YYYY
    Regex("^(\\d{1,2})[-/](\\d{4})$").matchEntire(trimmed)?.let { match ->
        val month = match.groupValues[1].toIntOrNull()
        val year = match.groupValues[2].toIntOrNull()
        if (month != null && month in 1..12 && year != null) {
            return month to year
        }
    }

    // Match legacy formats like "Apr 2021" or "April 2021" or "Apr-2021"
    Regex("^([A-Za-z]+)[\\s-]+(\\d{4})$").matchEntire(trimmed)?.let { match ->
        val monthToken = match.groupValues[1].lowercase(Locale.ENGLISH)
        val year = match.groupValues[2].toIntOrNull()
        val month = Month.entries.firstOrNull { m ->
            m.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).equals(monthToken, ignoreCase = true) ||
                m.getDisplayName(TextStyle.FULL, Locale.ENGLISH).equals(monthToken, ignoreCase = true)
        }?.value
        if (month != null && year != null) {
            return month to year
        }
    }

    return defaultMonth to defaultYear
}
