package com.vahanbook.app.ui.inventory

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.data.model.AgingTier
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.ui.auth.ChangePasswordDialog
import com.vahanbook.app.ui.components.BackupInspectorDialog
import com.vahanbook.app.ui.components.ProfileDialog
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    inventoryViewModel: InventoryViewModel,
    authViewModel: AuthViewModel,
    poolTransactionCount: Int = 0,
    onVehicleClick: (String) -> Unit,
    onAddVehicleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by inventoryViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val message = uiState.errorMessage ?: uiState.statusMessage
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
                    if (isSearchActive) {
                        TextField(
                            value = uiState.searchQuery,
                            onValueChange = inventoryViewModel::setSearchQuery,
                            placeholder = {
                                Text(
                                    text = "Search brand, model, reg no...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "VahanBook",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    if (isSearchActive) {
                        IconButton(
                            onClick = {
                                inventoryViewModel.setSearchQuery("")
                                isSearchActive = false
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close search"
                            )
                        }
                    } else {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search vehicles"
                            )
                        }
                    }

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
                onClick = onAddVehicleClick,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text("Add") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val activeStockCount =
                (uiState.statusCounts[VehicleStatus.IN_REPAIR] ?: 0) +
                    (uiState.statusCounts[VehicleStatus.IN_STOCK] ?: 0)

            PinnedKpiStrip(
                activeStockCount = activeStockCount,
                capitalSummary = uiState.capitalSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            FilterAndSortSection(
                selectedStatus = uiState.selectedStatusFilter,
                statusCounts = uiState.statusCounts,
                sortOption = uiState.sortOption,
                showSortMenu = showSortMenu,
                onSelectStatus = inventoryViewModel::setStatusFilter,
                onToggleSortMenu = { showSortMenu = it },
                onSelectSort = {
                    inventoryViewModel.setSortOption(it)
                    showSortMenu = false
                }
            )

            when {
                uiState.isLoading && uiState.allVehicles.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                uiState.filteredVehicles.isEmpty() -> {
                    InventoryEmptyState(
                        hasAnyVehicles = uiState.allVehicles.isNotEmpty(),
                        onClearFilters = {
                            inventoryViewModel.setStatusFilter(null)
                            inventoryViewModel.setSearchQuery("")
                            isSearchActive = false
                        }
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.filteredVehicles,
                            key = { it.id }
                        ) { vehicle ->
                            VehicleListCard(
                                vehicle = vehicle,
                                onClick = { onVehicleClick(vehicle.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        val currentEmail = authState.userEmail.orEmpty()
        val currentProfile = uiState.partnerProfiles.firstOrNull {
            it.email.equals(currentEmail, ignoreCase = true)
        }
        ProfileDialog(
            currentEmail = currentEmail,
            currentProfile = currentProfile,
            isSaving = uiState.isSavingProfile,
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
            lastBackupTimestamp = uiState.lastBackupTimestamp,
            backupFileSizeBytes = uiState.backupFileSizeBytes,
            vehicleCount = uiState.allVehicles.size,
            poolTransactionCount = poolTransactionCount,
            isSaving = uiState.isSaving,
            pendingRestoreSnapshot = uiState.pendingRestoreSnapshot,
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
private fun PinnedKpiStrip(
    activeStockCount: Int,
    capitalSummary: CapitalSummary,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KpiMetricColumn(
                label = "Active Stock",
                value = activeStockCount.toString(),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(0.9f)
            )
            VerticalDivider(modifier = Modifier.height(32.dp))
            KpiMetricColumn(
                label = "Locked",
                value = Formatters.formatCompactInr(capitalSummary.capitalLockedInVehicles),
                valueColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1.05f)
            )
            VerticalDivider(modifier = Modifier.height(32.dp))
            KpiMetricColumn(
                label = "Cash in Hand",
                value = Formatters.formatCompactInr(capitalSummary.cashInHand),
                valueColor = if (capitalSummary.cashInHand >= 0.0) {
                    VahanBookColors.ProfitGreen
                } else {
                    VahanBookColors.LossRed
                },
                modifier = Modifier.weight(1.05f)
            )
        }
    }
}

@Composable
private fun KpiMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FilterAndSortSection(
    selectedStatus: VehicleStatus?,
    statusCounts: Map<VehicleStatus?, Int>,
    sortOption: InventorySortOption,
    showSortMenu: Boolean,
    onSelectStatus: (VehicleStatus?) -> Unit,
    onToggleSortMenu: (Boolean) -> Unit,
    onSelectSort: (InventorySortOption) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters: List<Pair<VehicleStatus?, String>> = listOf(
                null to "All",
                VehicleStatus.IN_REPAIR to VehicleStatus.IN_REPAIR.displayName,
                VehicleStatus.IN_STOCK to VehicleStatus.IN_STOCK.displayName,
                VehicleStatus.SOLD to VehicleStatus.SOLD.displayName
            )
            filters.forEach { (status, label) ->
                val count = statusCounts[status] ?: 0
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { onSelectStatus(status) },
                    label = { Text("$label $count") }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Box {
                TextButton(
                    onClick = { onToggleSortMenu(true) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Sort: ${sortOption.displayName}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Icon(
                        imageVector = Icons.Outlined.ArrowDropDown,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { onToggleSortMenu(false) }
                ) {
                    InventorySortOption.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.displayName) },
                            trailingIcon = {
                                if (option == sortOption) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null
                                    )
                                }
                            },
                            onClick = { onSelectSort(option) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleListCard(
    vehicle: Vehicle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${vehicle.brand} ${vehicle.model}".trim(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (vehicle.monthYear.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = vehicle.monthYear,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                VehicleStatusBadge(status = vehicle.status)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    val formattedReg = Formatters.sanitizeVehicleNumber(vehicle.vehicleNumber)
                    Text(
                        text = formattedReg.ifBlank { "NO REG" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (vehicle.boughtFrom.isNotBlank()) {
                    Text(
                        text = " • ${vehicle.boughtFrom}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (vehicle.status == VehicleStatus.SOLD) {
                    val soldLabel = vehicle.soldPrice?.let { Formatters.formatCompactInr(it) } ?: "—"
                    Text(
                        text = "Cost: ${Formatters.formatCompactInr(vehicle.totalCost)}  |  Sold: $soldLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val profit = vehicle.netProfit
                    if (profit != null) {
                        val profitColor = if (profit >= 0.0) {
                            VahanBookColors.ProfitGreen
                        } else {
                            VahanBookColors.LossRed
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = VahanBookColors.badgeBackground(profitColor)
                        ) {
                            Text(
                                text = Formatters.formatSignedInr(profit),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = profitColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else {
                    val targetLabel = if (vehicle.targetPrice > 0.0) {
                        Formatters.formatCompactInr(vehicle.targetPrice)
                    } else {
                        "—"
                    }
                    Text(
                        text = "Cost: ${Formatters.formatCompactInr(vehicle.totalCost)}  |  Tgt: $targetLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AgingPill(vehicle = vehicle)
                }
            }
        }
    }
}

@Composable
private fun VehicleStatusBadge(status: VehicleStatus) {
    val badgeColor = when (status) {
        VehicleStatus.IN_REPAIR -> VahanBookColors.StatusRepairBlue
        VehicleStatus.IN_STOCK -> VahanBookColors.StatusStockTeal
        VehicleStatus.SOLD -> VahanBookColors.StatusSoldGreen
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = VahanBookColors.badgeBackground(badgeColor)
    ) {
        Text(
            text = status.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AgingPill(vehicle: Vehicle) {
    val days = vehicle.daysHeld()
    val tier = vehicle.agingTier()
    val (bgColor, textColor, label) = when (tier) {
        AgingTier.NORMAL -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Formatters.formatDaysHeld(days)
        )
        AgingTier.WARNING -> Triple(
            VahanBookColors.badgeBackground(VahanBookColors.WarningAmber),
            VahanBookColors.WarningAmber,
            Formatters.formatDaysHeld(days)
        )
        AgingTier.CRITICAL -> Triple(
            VahanBookColors.badgeBackground(VahanBookColors.LossRed),
            VahanBookColors.LossRed,
            "${Formatters.formatDaysHeld(days)} Stuck"
        )
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            if (tier == AgingTier.CRITICAL) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

@Composable
private fun InventoryEmptyState(
    hasAnyVehicles: Boolean,
    onClearFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.TwoWheeler,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (hasAnyVehicles) {
                "No vehicles match your filter"
            } else {
                "No vehicles yet. Tap + Add to log your first purchase."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (hasAnyVehicles) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(onClick = onClearFilters) {
                Text("Clear Filters")
            }
        }
    }
}
