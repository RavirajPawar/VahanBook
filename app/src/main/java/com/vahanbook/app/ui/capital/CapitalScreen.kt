package com.vahanbook.app.ui.capital

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.resolvePartnerDisplayName
import com.vahanbook.app.ui.auth.ChangePasswordDialog
import com.vahanbook.app.ui.components.BackupInspectorDialog
import com.vahanbook.app.ui.components.ProfileDialog
import com.vahanbook.app.ui.inventory.InventoryViewModel
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapitalScreen(
    capitalViewModel: CapitalViewModel,
    inventoryViewModel: InventoryViewModel,
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by capitalViewModel.uiState.collectAsState()
    val inventoryState by inventoryViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<PoolTransaction?>(null) }
    var deletingTx by remember { mutableStateOf<PoolTransaction?>(null) }

    val partnerProfiles = if (uiState.partnerProfiles.isNotEmpty()) {
        uiState.partnerProfiles
    } else {
        inventoryState.partnerProfiles
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val message = uiState.errorMessage ?: uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            capitalViewModel.clearMessages()
        }
    }

    LaunchedEffect(inventoryState.statusMessage, inventoryState.errorMessage) {
        val message = inventoryState.errorMessage ?: inventoryState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            inventoryViewModel.clearMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Capital Pool",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Account and backup menu"
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("My Profile") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Person, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showProfileDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Backup & Restore") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Backup, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showBackupDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Change Password") },
                                leadingIcon = {
                                    Icon(Icons.Outlined.LockReset, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    authViewModel.clearMessages()
                                    showChangePasswordDialog = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Sign Out",
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showSignOutDialog = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTx = null
                    showTxSheet = true
                },
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Log Tx") }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "pool_summary") {
                    PoolSummaryCard(summary = uiState.summary)
                }

                item(key = "partner_summary") {
                    PartnerSummaryCard(summary = uiState.summary)
                }

                item(key = "tx_filters") {
                    TxTypeFilterRow(
                        selectedType = uiState.selectedTypeFilter,
                        onSelectType = capitalViewModel::setTypeFilter
                    )
                }

                if (uiState.filteredTransactions.isEmpty()) {
                    item(key = "empty_tx") {
                        CapitalEmptyState(
                            hasAnyTransactions = uiState.transactions.isNotEmpty()
                        )
                    }
                } else {
                    items(
                        items = uiState.filteredTransactions,
                        key = { it.id }
                    ) { tx ->
                        PoolTransactionRowCard(
                            tx = tx,
                            partnerProfiles = partnerProfiles,
                            onEdit = {
                                editingTx = tx
                                showTxSheet = true
                            },
                            onDelete = { deletingTx = tx }
                        )
                    }
                }
            }
        }
    }

    if (showTxSheet) {
        AddEditPoolTxSheet(
            existingTx = editingTx,
            partnerProfiles = partnerProfiles,
            isSaving = uiState.isSaving,
            onDismiss = {
                showTxSheet = false
                editingTx = null
            },
            onSave = { tx ->
                capitalViewModel.saveTransaction(tx) {
                    showTxSheet = false
                    editingTx = null
                }
            },
            onDelete = { txId ->
                capitalViewModel.deleteTransaction(txId) {
                    showTxSheet = false
                    editingTx = null
                }
            }
        )
    }

    if (deletingTx != null) {
        val target = deletingTx!!
        AlertDialog(
            onDismissRequest = { if (!uiState.isSaving) deletingTx = null },
            title = { Text("Delete Transaction?") },
            text = {
                Text(
                    "Remove ${target.type.displayName} of ${Formatters.formatInr(target.amount)} (${target.partnerName})?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        capitalViewModel.deleteTransaction(target.id) {
                            deletingTx = null
                        }
                    },
                    enabled = !uiState.isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VahanBookColors.LossRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingTx = null },
                    enabled = !uiState.isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showProfileDialog) {
        val currentEmail = authState.userEmail.orEmpty()
        val currentProfile = partnerProfiles.firstOrNull {
            it.email.equals(currentEmail, ignoreCase = true)
        }
        ProfileDialog(
            currentEmail = currentEmail,
            currentProfile = currentProfile,
            isSaving = inventoryState.isSavingProfile,
            onSave = { name, phone ->
                inventoryViewModel.savePartnerProfile(name, phone) {
                    showProfileDialog = false
                }
            },
            onDismiss = { showProfileDialog = false }
        )
    }

    if (showBackupDialog) {
        BackupInspectorDialog(
            lastBackupTimestamp = inventoryState.lastBackupTimestamp,
            backupFileSizeBytes = inventoryState.backupFileSizeBytes,
            vehicleCount = inventoryState.allVehicles.size,
            poolTransactionCount = uiState.transactions.size,
            isSaving = inventoryState.isSaving,
            pendingRestoreSnapshot = inventoryState.pendingRestoreSnapshot,
            onTriggerBackup = inventoryViewModel::triggerBackup,
            onGetShareUri = inventoryViewModel::getBackupShareUri,
            onReadBackupUri = inventoryViewModel::readBackupForPreview,
            onConfirmRestore = inventoryViewModel::confirmRestoreBackup,
            onDismissRestorePreview = inventoryViewModel::dismissRestorePreview,
            onNoBackupToShare = {
                scope.launch {
                    snackbarHostState.showSnackbar("No backup file yet. Tap Back Up Now first.")
                }
            },
            onDismiss = { showBackupDialog = false }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            isLoading = authState.isLoading,
            errorMessage = authState.errorMessage,
            statusMessage = authState.statusMessage,
            onDismiss = { showChangePasswordDialog = false },
            onSubmit = authViewModel::changePassword,
            onClearMessages = authViewModel::clearMessages
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign Out") },
            text = {
                Text(
                    "Are you sure you want to sign out of ${authState.userEmail ?: "VahanBook"}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        authViewModel.signOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PoolSummaryCard(summary: CapitalSummary) {
    val cashColor = if (summary.cashInHand >= 0.0) {
        VahanBookColors.ProfitGreen
    } else {
        VahanBookColors.LossRed
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "POOL POSITION",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cash in Hand",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = Formatters.formatInr(summary.cashInHand),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cashColor
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SummaryRow(
                label = "Locked in Stock",
                value = Formatters.formatInr(summary.capitalLockedInVehicles)
            )
            SummaryRow(
                label = "Total Pool Value",
                value = Formatters.formatInr(summary.totalBusinessValue),
                isBold = true
            )
            SummaryRow(
                label = "Net Capital Invested",
                value = Formatters.formatInr(summary.totalCapitalInvested)
            )
        }
    }
}

@Composable
private fun PartnerSummaryCard(summary: CapitalSummary) {
    val contributions = summary.partnerContributions
    val undistributedColor = when {
        summary.undistributedProfit > 0.5 -> VahanBookColors.ProfitGreen
        summary.undistributedProfit < -0.5 -> VahanBookColors.LossRed
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PARTNER SUMMARY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                if (summary.totalMiscExpenses > 0.0) {
                    Text(
                        text = "Misc: ${Formatters.formatInr(summary.totalMiscExpenses)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (contributions.isEmpty()) {
                Text(
                    text = "No partner capital or profit settlements recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                contributions.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    val netColor = if (item.netCapital >= 0.0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        VahanBookColors.LossRed
                    }
                    val pendingColor = when {
                        item.pendingProfit > 0.5 -> VahanBookColors.ProfitGreen
                        item.pendingProfit < -0.5 -> VahanBookColors.LossRed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("Cap In ${Formatters.formatCompactInr(item.capitalIn)}")
                                    if (item.capitalOut > 0.0) {
                                        append(" • Out ${Formatters.formatCompactInr(item.capitalOut)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Share ${Formatters.formatSignedInr(item.profitShareEarned)} • Paid ${Formatters.formatInr(item.profitPaidOut)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = Formatters.formatInr(item.netCapital),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = netColor
                            )
                            Text(
                                text = "Net Capital",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${Formatters.formatSignedInr(item.pendingProfit)} pending",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pendingColor
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SummaryRow(
                label = "Undistributed Profit",
                value = Formatters.formatSignedInr(summary.undistributedProfit),
                valueColor = undistributedColor,
                isBold = true
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isBold) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = if (isBold) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
        Text(
            text = value,
            style = if (isBold) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun TxTypeFilterRow(
    selectedType: PoolTxType?,
    onSelectType: (PoolTxType?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val options: List<Pair<PoolTxType?, String>> = listOf(
            null to "All",
            PoolTxType.CAPITAL_IN to "Capital In",
            PoolTxType.CAPITAL_WITHDRAWAL to "Capital Out",
            PoolTxType.PROFIT_PAYOUT to "Payout",
            PoolTxType.MISC_EXPENSE to "Misc"
        )
        options.forEach { (type, label) ->
            FilterChip(
                selected = selectedType == type,
                onClick = { onSelectType(type) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun PoolTransactionRowCard(
    tx: PoolTransaction,
    partnerProfiles: List<PartnerProfile>,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isCashIn = tx.type == PoolTxType.CAPITAL_IN
    val amountColor = if (isCashIn) VahanBookColors.ProfitGreen else VahanBookColors.LossRed
    val signedAmount = if (isCashIn) {
        "+${Formatters.formatInr(tx.amount)}"
    } else {
        "-${Formatters.formatInr(tx.amount)}"
    }
    val displayPartner = if (tx.partnerUid.isNotBlank()) {
        resolvePartnerDisplayName(tx.partnerUid, partnerProfiles).takeIf { it != tx.partnerUid }
            ?: tx.partnerName
    } else {
        tx.partnerName
    }
    val auditActor = tx.updatedBy.ifBlank { tx.createdBy }
    val auditDisplay = if (auditActor.isNotBlank()) {
        resolvePartnerDisplayName(auditActor, partnerProfiles)
    } else {
        null
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = signedAmount,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = VahanBookColors.badgeBackground(amountColor)
                    ) {
                        Text(
                            text = tx.type.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = amountColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "$displayPartner • ${tx.paymentMode.displayName} • ${Formatters.formatDate(tx.date)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (tx.note.isNotBlank()) {
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (auditDisplay != null) {
                    Text(
                        text = "Logged by $auditDisplay",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CapitalEmptyState(hasAnyTransactions: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(52.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (hasAnyTransactions) {
                "No transactions match this filter."
            } else {
                "No capital entries yet. Tap + Log Tx to record partner capital or payouts."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
