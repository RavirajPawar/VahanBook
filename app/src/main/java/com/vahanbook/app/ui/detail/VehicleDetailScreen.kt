package com.vahanbook.app.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vahanbook.app.data.model.AgingTier
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.model.resolvePartnerDisplayName
import com.vahanbook.app.ui.inventory.InventoryViewModel
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleDetailScreen(
    vehicleId: String,
    inventoryViewModel: InventoryViewModel,
    onNavigateBack: () -> Unit,
    onEditClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by inventoryViewModel.uiState.collectAsState()
    val vehicle = remember(vehicleId, uiState.allVehicles) {
        uiState.allVehicles.find { it.id == vehicleId }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var showMarkAsSoldDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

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
                    Text(
                        text = if (vehicle != null) {
                            "${vehicle.brand} ${vehicle.model}".trim()
                        } else {
                            "Vehicle Detail"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (vehicle != null) {
                        IconButton(onClick = { onEditClick(vehicle.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit vehicle"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            vehicle == null && uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            vehicle == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Vehicle not found",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onNavigateBack) {
                        Text("Go Back")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    VehicleHeroCard(vehicle = vehicle)

                    if (vehicle.status != VehicleStatus.SOLD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showMarkAsSoldDialog = true },
                                enabled = !uiState.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark as Sold", maxLines = 1)
                            }

                            val toggleLabel = if (vehicle.status == VehicleStatus.IN_REPAIR) {
                                "Move to In Stock"
                            } else {
                                "Move to In Repair"
                            }
                            FilledTonalButton(
                                onClick = { inventoryViewModel.toggleRepairStockStatus(vehicle) },
                                enabled = !uiState.isSaving,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapHoriz,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(toggleLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    UnitEconomicsCard(
                        vehicle = vehicle,
                        partnerCount = uiState.partnerProfiles.size.coerceAtLeast(1)
                    )

                    if (vehicle.remarks.isNotBlank()) {
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "REMARKS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = vehicle.remarks,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    val addedByName = resolvePartnerDisplayName(
                        emailOrName = vehicle.createdBy,
                        profiles = uiState.partnerProfiles
                    )
                    val updatedByName = resolvePartnerDisplayName(
                        emailOrName = vehicle.updatedBy,
                        profiles = uiState.partnerProfiles
                    )
                    Text(
                        text = buildString {
                            append("Added by $addedByName")
                            append(" • Updated by $updatedByName")
                            if (vehicle.updatedAt > 0L) {
                                append(" on ${Formatters.formatDateTime(vehicle.updatedAt)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        enabled = !uiState.isSaving,
                        border = BorderStroke(1.dp, VahanBookColors.LossRed),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = VahanBookColors.LossRed
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Vehicle")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showMarkAsSoldDialog && vehicle != null) {
        MarkAsSoldDialog(
            vehicle = vehicle,
            partnerCount = uiState.partnerProfiles.size.coerceAtLeast(1),
            isSaving = uiState.isSaving,
            onDismiss = { showMarkAsSoldDialog = false },
            onConfirm = { soldDate, soldPrice ->
                inventoryViewModel.markAsSold(vehicle, soldDate, soldPrice) {
                    showMarkAsSoldDialog = false
                }
            }
        )
    }

    if (showDeleteDialog && vehicle != null) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isSaving) showDeleteDialog = false },
            title = { Text("Delete Vehicle?") },
            text = {
                val formattedReg = Formatters.sanitizeVehicleNumber(vehicle.vehicleNumber)
                    .ifBlank { "NO REG" }
                Text(
                    "Remove ${vehicle.brand} ${vehicle.model} ($formattedReg) permanently from the shared ledger?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        inventoryViewModel.deleteVehicle(vehicle.id) {
                            showDeleteDialog = false
                            onNavigateBack()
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
                    onClick = { showDeleteDialog = false },
                    enabled = !uiState.isSaving
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VehicleHeroCard(vehicle: Vehicle) {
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (vehicle.monthYear.isNotBlank()) {
                    Text(
                        text = " • ${vehicle.monthYear}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusColor = when (vehicle.status) {
                    VehicleStatus.IN_REPAIR -> VahanBookColors.StatusRepairBlue
                    VehicleStatus.IN_STOCK -> VahanBookColors.StatusStockTeal
                    VehicleStatus.SOLD -> VahanBookColors.StatusSoldGreen
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = VahanBookColors.badgeBackground(statusColor)
                ) {
                    Text(
                        text = vehicle.status.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                DetailDaysHeldPill(vehicle = vehicle)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bought From",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = vehicle.boughtFrom.ifBlank { "—" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Buy Date",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatDate(vehicle.buyDate),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailDaysHeldPill(vehicle: Vehicle) {
    val days = vehicle.daysHeld()
    val tier = vehicle.agingTier()
    val (bgColor, textColor, label) = when {
        vehicle.status == VehicleStatus.SOLD -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Sold in ${Formatters.formatDaysHeld(days)}"
        )
        tier == AgingTier.CRITICAL -> Triple(
            VahanBookColors.badgeBackground(VahanBookColors.LossRed),
            VahanBookColors.LossRed,
            "${Formatters.formatDaysHeld(days)} Stuck"
        )
        tier == AgingTier.WARNING -> Triple(
            VahanBookColors.badgeBackground(VahanBookColors.WarningAmber),
            VahanBookColors.WarningAmber,
            "${Formatters.formatDaysHeld(days)} Held"
        )
        else -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            "${Formatters.formatDaysHeld(days)} Held"
        )
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bgColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (tier == AgingTier.CRITICAL && vehicle.status != VehicleStatus.SOLD) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = textColor
            )
        }
    }
}

@Composable
private fun UnitEconomicsCard(
    vehicle: Vehicle,
    partnerCount: Int
) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "UNIT ECONOMICS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(2.dp))

            EconomicsRow("Buy Price", Formatters.formatInr(vehicle.buyPrice))
            EconomicsRow("Repair Cost", Formatters.formatInr(vehicle.repairCost))
            EconomicsRow("RTO & Paper Cost", Formatters.formatInr(vehicle.rtoPaperCost))
            EconomicsRow("Transfer Cost", Formatters.formatInr(vehicle.transferCost))
            EconomicsRow("Rent Cost", Formatters.formatInr(vehicle.rentCost))
            EconomicsRow("Other Cost", Formatters.formatInr(vehicle.otherCost))

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            EconomicsRow(
                label = "Total Landed Cost",
                value = Formatters.formatInr(vehicle.totalCost),
                isBold = true
            )

            if (vehicle.status == VehicleStatus.SOLD) {
                vehicle.soldPrice?.let { soldPrice ->
                    EconomicsRow(
                        label = "Sold Price",
                        value = Formatters.formatInr(soldPrice),
                        isBold = true
                    )
                }
                vehicle.soldDate?.let { soldDate ->
                    EconomicsRow(
                        label = "Sold Date",
                        value = Formatters.formatDate(soldDate)
                    )
                }

                val profit = vehicle.netProfit
                val share = vehicle.equalPartnerShare(partnerCount)
                if (profit != null && share != null) {
                    val profitColor = if (profit >= 0.0) {
                        VahanBookColors.ProfitGreen
                    } else {
                        VahanBookColors.LossRed
                    }
                    val roiPercent = if (vehicle.totalCost > 0.0) {
                        (profit / vehicle.totalCost) * 100.0
                    } else {
                        null
                    }
                    val safeCount = partnerCount.coerceAtLeast(1)

                    Spacer(modifier = Modifier.height(6.dp))

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VahanBookColors.badgeBackground(profitColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Net Profit",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = profitColor
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = Formatters.formatSignedInr(profit),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = profitColor
                                    )
                                    if (roiPercent != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "(%+.1f%%)",
                                                roiPercent
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = profitColor
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = profitColor.copy(alpha = 0.25f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Equal Share (÷ $safeCount ${if (safeCount == 1) "partner" else "partners"})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = profitColor
                                )
                                Text(
                                    text = "${Formatters.formatSignedInr(share)} each",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = profitColor
                                )
                            }
                        }
                    }
                }
            } else {
                EconomicsRow(
                    label = "Target Price",
                    value = if (vehicle.targetPrice > 0.0) {
                        Formatters.formatInr(vehicle.targetPrice)
                    } else {
                        "Not set"
                    }
                )

                vehicle.expectedProfit?.let { estProfit ->
                    val estColor = if (estProfit >= 0.0) {
                        VahanBookColors.ProfitGreen
                    } else {
                        VahanBookColors.LossRed
                    }
                    val safeCount = partnerCount.coerceAtLeast(1)
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = VahanBookColors.badgeBackground(estColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Est. Profit",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = estColor
                                )
                                Text(
                                    text = Formatters.formatSignedInr(estProfit),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = estColor
                                )
                            }
                            Text(
                                text = "Est. Equal Share (÷ $safeCount ${if (safeCount == 1) "partner" else "partners"}): ${Formatters.formatSignedInr(estProfit / safeCount)} each",
                                style = MaterialTheme.typography.bodySmall,
                                color = estColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EconomicsRow(
    label: String,
    value: String,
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
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
