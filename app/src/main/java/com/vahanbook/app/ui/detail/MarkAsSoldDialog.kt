package com.vahanbook.app.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.ui.components.VahanDatePickerDialog
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters

@Composable
fun MarkAsSoldDialog(
    vehicle: Vehicle,
    partnerCount: Int = 2,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (soldDate: Long, soldPrice: Double) -> Unit
) {
    var soldDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var soldPriceInput by remember { mutableStateOf("") }
    var priceError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedPrice = soldPriceInput.trim().toDoubleOrNull()

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Mark as Sold") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "${vehicle.brand} ${vehicle.model} (${vehicle.vehicleNumber})".trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Landed Cost: ${Formatters.formatInr(vehicle.totalCost)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isSaving) { showDatePicker = true }
                ) {
                    OutlinedTextField(
                        value = Formatters.formatDate(soldDateMillis),
                        onValueChange = {},
                        label = { Text("Sold Date *") },
                        readOnly = true,
                        enabled = false,
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Select sold date"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable(enabled = !isSaving) { showDatePicker = true }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = soldPriceInput,
                    onValueChange = { raw ->
                        val sanitized = raw.filter { it.isDigit() || it == '.' }
                        if (sanitized.count { it == '.' } <= 1) {
                            soldPriceInput = sanitized
                            priceError = null
                        }
                    },
                    label = { Text("Sold Price *") },
                    prefix = { Text("₹ ") },
                    placeholder = {
                        Text(
                            if (vehicle.targetPrice > 0.0) {
                                "Target ${Formatters.formatInr(vehicle.targetPrice)}"
                            } else {
                                "0"
                            }
                        )
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    isError = priceError != null,
                    supportingText = priceError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (parsedPrice != null && parsedPrice > 0.0) {
                    val netProfit = parsedPrice - vehicle.totalCost
                    val safePartnerCount = partnerCount.coerceAtLeast(1)
                    val partnerShare = netProfit / safePartnerCount
                    val profitColor = if (netProfit >= 0.0) {
                        VahanBookColors.ProfitGreen
                    } else {
                        VahanBookColors.LossRed
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VahanBookColors.badgeBackground(profitColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Net Profit",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = profitColor
                                )
                                Text(
                                    text = Formatters.formatSignedInr(netProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = profitColor
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Equal Share (÷ $safePartnerCount ${if (safePartnerCount == 1) "partner" else "partners"}): ${Formatters.formatSignedInr(partnerShare)} each",
                                style = MaterialTheme.typography.bodySmall,
                                color = profitColor
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = soldPriceInput.trim().toDoubleOrNull()
                    if (price == null || price <= 0.0) {
                        priceError = "Enter a valid sold price > 0"
                    } else {
                        onConfirm(soldDateMillis, price)
                    }
                },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text("Confirm Sale")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        VahanDatePickerDialog(
            initialDateMillis = soldDateMillis,
            onDateSelected = { soldDateMillis = it },
            onDismiss = { showDatePicker = false }
        )
    }
}
