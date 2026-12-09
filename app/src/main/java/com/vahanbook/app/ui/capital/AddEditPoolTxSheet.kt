package com.vahanbook.app.ui.capital

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PaymentMode
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.ui.components.VahanDatePickerDialog
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters

private data class PartnerOption(
    val uid: String,
    val name: String,
    val subtitle: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditPoolTxSheet(
    existingTx: PoolTransaction?,
    partnerProfiles: List<PartnerProfile>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PoolTransaction) -> Unit,
    onDelete: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEdit = existingTx != null

    var type by remember(existingTx?.id) {
        mutableStateOf(existingTx?.type ?: PoolTxType.CAPITAL_IN)
    }
    var amountInput by remember(existingTx?.id) {
        mutableStateOf(
            existingTx?.amount?.let { amt ->
                if (amt % 1.0 == 0.0) amt.toLong().toString() else amt.toString()
            }.orEmpty()
        )
    }

    val initialPartnerMatch = remember(existingTx?.id, partnerProfiles) {
        if (existingTx == null) {
            null
        } else {
            partnerProfiles.firstOrNull { profile ->
                (existingTx.partnerUid.isNotBlank() && profile.uid == existingTx.partnerUid) ||
                    profile.name.trim().equals(existingTx.partnerName.trim(), ignoreCase = true)
            }
        }
    }

    var partnerUid by remember(existingTx?.id, initialPartnerMatch?.uid) {
        mutableStateOf(initialPartnerMatch?.uid ?: existingTx?.partnerUid.orEmpty())
    }
    var partnerName by remember(existingTx?.id, initialPartnerMatch?.name) {
        mutableStateOf(initialPartnerMatch?.name ?: existingTx?.partnerName.orEmpty())
    }

    var paymentMode by remember(existingTx?.id) {
        mutableStateOf(existingTx?.paymentMode ?: PaymentMode.UPI)
    }
    var dateMillis by remember(existingTx?.id) {
        mutableLongStateOf(
            existingTx?.date?.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }
    var note by remember(existingTx?.id) {
        mutableStateOf(existingTx?.note.orEmpty())
    }

    var typeMenuExpanded by remember { mutableStateOf(false) }
    var partnerMenuExpanded by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var partnerError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val partnerOptions = remember(partnerProfiles, type, existingTx?.id) {
        buildList {
            partnerProfiles.forEach { profile ->
                val displayName = profile.name.trim().ifBlank {
                    profile.email.substringBefore('@').ifBlank { "Partner" }
                }
                add(
                    PartnerOption(
                        uid = profile.uid,
                        name = displayName,
                        subtitle = profile.email.takeIf { it.isNotBlank() }
                    )
                )
            }
            if (type == PoolTxType.MISC_EXPENSE) {
                add(
                    PartnerOption(
                        uid = "",
                        name = CapitalSummary.JOINT_POOL_NAME,
                        subtitle = "Shared business expense"
                    )
                )
            }
            val legacyName = existingTx?.partnerName?.trim().orEmpty()
            val legacyUid = existingTx?.partnerUid.orEmpty()
            val alreadyInList = any { option ->
                (legacyUid.isNotBlank() && option.uid == legacyUid) ||
                    option.name.equals(legacyName, ignoreCase = true)
            }
            if (legacyName.isNotBlank() && !alreadyInList) {
                add(
                    PartnerOption(
                        uid = legacyUid,
                        name = legacyName,
                        subtitle = "Existing entry"
                    )
                )
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isEdit) "Edit Pool Transaction" else "Log Pool Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            ExposedDropdownMenuBox(
                expanded = typeMenuExpanded && !isSaving,
                onExpandedChange = { if (!isSaving) typeMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = type.displayName,
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isSaving,
                    label = { Text("Transaction Type *") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )

                ExposedDropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false }
                ) {
                    val orderedTypes = listOf(
                        PoolTxType.CAPITAL_IN,
                        PoolTxType.CAPITAL_WITHDRAWAL,
                        PoolTxType.PROFIT_PAYOUT,
                        PoolTxType.MISC_EXPENSE
                    )
                    orderedTypes.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.displayName) },
                            onClick = {
                                type = item
                                if (item != PoolTxType.MISC_EXPENSE &&
                                    partnerName.equals(CapitalSummary.JOINT_POOL_NAME, ignoreCase = true)
                                ) {
                                    partnerUid = ""
                                    partnerName = ""
                                }
                                typeMenuExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    val sanitized = raw.filter { it.isDigit() || it == '.' }
                    if (sanitized.count { it == '.' } <= 1) {
                        amountInput = sanitized
                        amountError = null
                    }
                },
                label = { Text("Amount *") },
                prefix = { Text("₹ ") },
                placeholder = { Text("0") },
                singleLine = true,
                enabled = !isSaving,
                isError = amountError != null,
                supportingText = amountError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = partnerMenuExpanded && !isSaving,
                onExpandedChange = { if (!isSaving) partnerMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = partnerName,
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isSaving,
                    label = { Text("Partner *") },
                    placeholder = {
                        Text(
                            if (type == PoolTxType.MISC_EXPENSE) {
                                "Select Partner or Joint Pool"
                            } else {
                                "Select Partner"
                            }
                        )
                    },
                    isError = partnerError != null,
                    supportingText = partnerError?.let { err -> { Text(err) } },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = partnerMenuExpanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )

                ExposedDropdownMenu(
                    expanded = partnerMenuExpanded,
                    onDismissRequest = { partnerMenuExpanded = false }
                ) {
                    if (partnerOptions.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("No partner profiles loaded yet") },
                            enabled = false,
                            onClick = { partnerMenuExpanded = false }
                        )
                    } else {
                        partnerOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = option.name,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (!option.subtitle.isNullOrBlank()) {
                                            Text(
                                                text = option.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    partnerUid = option.uid
                                    partnerName = option.name
                                    partnerError = null
                                    partnerMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Payment Mode",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMode.entries.forEach { mode ->
                    FilterChip(
                        selected = paymentMode == mode,
                        onClick = { paymentMode = mode },
                        label = { Text(mode.displayName) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isSaving) { showDatePicker = true }
            ) {
                OutlinedTextField(
                    value = Formatters.formatDate(dateMillis),
                    onValueChange = {},
                    label = { Text("Date *") },
                    readOnly = true,
                    enabled = false,
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Select date"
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

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (Optional)") },
                placeholder = { Text("e.g., Initial tranche, Oct profit split") },
                minLines = 2,
                maxLines = 3,
                enabled = !isSaving,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val parsedAmount = amountInput.trim().toDoubleOrNull()
                    var valid = true
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        amountError = "Enter an amount > 0"
                        valid = false
                    }
                    if (partnerName.isBlank()) {
                        partnerError = "Select a partner"
                        valid = false
                    }
                    if (valid && parsedAmount != null) {
                        onSave(
                            PoolTransaction(
                                id = existingTx?.id.orEmpty(),
                                type = type,
                                amount = parsedAmount,
                                partnerUid = partnerUid.trim(),
                                partnerName = partnerName.trim(),
                                paymentMode = paymentMode,
                                date = dateMillis,
                                note = note.trim(),
                                createdAt = existingTx?.createdAt ?: 0L,
                                updatedAt = existingTx?.updatedAt ?: 0L,
                                createdBy = existingTx?.createdBy.orEmpty(),
                                updatedBy = existingTx?.updatedBy.orEmpty()
                            )
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text(if (isEdit) "Update Transaction" else "Save Transaction")
                }
            }

            if (isEdit) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, VahanBookColors.LossRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = VahanBookColors.LossRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Transaction")
                }
            }
        }
    }

    if (showDatePicker) {
        VahanDatePickerDialog(
            initialDateMillis = dateMillis,
            onDateSelected = { dateMillis = it },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showDeleteConfirm && existingTx != null) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showDeleteConfirm = false },
            title = { Text("Delete Transaction?") },
            text = {
                Text(
                    "Delete ${existingTx.type.displayName} of ${Formatters.formatInr(existingTx.amount)} (${existingTx.partnerName})?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingTx.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VahanBookColors.LossRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
