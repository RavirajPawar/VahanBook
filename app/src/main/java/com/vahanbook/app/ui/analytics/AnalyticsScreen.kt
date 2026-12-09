package com.vahanbook.app.ui.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vahanbook.app.auth.AuthViewModel
import com.vahanbook.app.data.model.AgingTier
import com.vahanbook.app.data.model.AnalyticsTimeRange
import com.vahanbook.app.data.model.BusinessAnalytics
import com.vahanbook.app.data.model.CostBreakdown
import com.vahanbook.app.data.model.ModelPerformance
import com.vahanbook.app.data.model.MonthlyProfitPoint
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.ui.auth.ChangePasswordDialog
import com.vahanbook.app.ui.components.BackupInspectorDialog
import com.vahanbook.app.ui.components.ProfileDialog
import com.vahanbook.app.ui.inventory.InventoryViewModel
import com.vahanbook.app.ui.theme.VahanBookColors
import com.vahanbook.app.util.Formatters
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    analyticsViewModel: AnalyticsViewModel,
    inventoryViewModel: InventoryViewModel,
    authViewModel: AuthViewModel,
    poolTransactionCount: Int,
    onVehicleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by analyticsViewModel.uiState.collectAsState()
    val inventoryState by inventoryViewModel.uiState.collectAsState()
    val authState by authViewModel.uiState.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showOverflowMenu by remember { mutableStateOf(false) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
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
                        text = "Analytics",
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
        }
    ) { innerPadding ->
        when {
            (uiState.isLoading || inventoryState.isLoading) && inventoryState.allVehicles.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            inventoryState.allVehicles.isEmpty() -> {
                AnalyticsEmptyState(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }

            else -> {
                val analytics = uiState.analytics

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 28.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "time_range_chips") {
                        TimeRangeFilterRow(
                            selectedRange = uiState.selectedRange,
                            onSelectRange = analyticsViewModel::setTimeRange
                        )
                    }

                    item(key = "profit_hero") {
                        ProfitHeroCard(analytics = analytics)
                    }

                    item(key = "kpi_grid") {
                        BusinessHealthKpiGrid(analytics = analytics)
                    }

                    item(key = "cost_structure") {
                        CostStructureCard(
                            timeRange = analytics.timeRange,
                            costBreakdown = analytics.costBreakdown
                        )
                    }

                    item(key = "monthly_profit") {
                        MonthlyProfitBarChartCard(points = analytics.monthlyProfits)
                    }

                    item(key = "model_leaderboard") {
                        ModelPerformanceLeaderboardCard(
                            timeRange = analytics.timeRange,
                            models = analytics.topModels
                        )
                    }

                    item(key = "aging_watchlist") {
                        AgingWatchlistCard(
                            vehicles = analytics.agingWatchlist,
                            onVehicleClick = onVehicleClick
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        val currentEmail = authState.userEmail.orEmpty()
        val currentProfile = inventoryState.partnerProfiles.firstOrNull {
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
            poolTransactionCount = poolTransactionCount,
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
private fun TimeRangeFilterRow(
    selectedRange: AnalyticsTimeRange,
    onSelectRange: (AnalyticsTimeRange) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnalyticsTimeRange.entries.forEach { range ->
            FilterChip(
                selected = selectedRange == range,
                onClick = { onSelectRange(range) },
                label = { Text(range.displayName) }
            )
        }
    }
}

@Composable
private fun ProfitHeroCard(
    analytics: BusinessAnalytics
) {
    val profitColor = if (analytics.netProfit >= 0.0) {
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
                text = "NET PROFIT • ${analytics.timeRange.displayName.uppercase(Locale.ENGLISH)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = Formatters.formatSignedInr(analytics.netProfit),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = profitColor
                )
                if (analytics.miscExpenses > 0.0) {
                    Text(
                        text = "Vehicle Profit ${Formatters.formatSignedInr(analytics.grossVehicleProfit)} − Misc ${Formatters.formatInr(analytics.miscExpenses)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "PARTNER PROFIT BREAKDOWN (EQUAL SPLIT ÷ ${analytics.partnerCount})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )

            if (analytics.partnerBreakdowns.isEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Share per partner",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatSignedInr(analytics.sharePerPartner),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = profitColor
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    analytics.partnerBreakdowns.forEach { partner ->
                        val pendingColor = when {
                            partner.pending > 0.5 -> VahanBookColors.ProfitGreen
                            partner.pending < -0.5 -> VahanBookColors.LossRed
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = partner.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Share ${Formatters.formatSignedInr(partner.shareEarned)} • Paid ${Formatters.formatInr(partner.paidOut)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatSignedInr(partner.pending),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = pendingColor
                                    )
                                    Text(
                                        text = "Pending",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessHealthKpiGrid(analytics: BusinessAnalytics) {
    val avgProfitColor = when {
        analytics.soldCount == 0 -> MaterialTheme.colorScheme.onSurface
        analytics.avgProfitPerVehicle >= 0.0 -> VahanBookColors.ProfitGreen
        else -> VahanBookColors.LossRed
    }
    val marginSubtitle = if (analytics.soldCount > 0) {
        "${String.format(Locale.ENGLISH, "%.1f", analytics.avgMarginPercent)}% avg margin"
    } else {
        "No sales in period"
    }
    val avgDaysValue = if (analytics.soldCount > 0) {
        "${analytics.avgDaysToSell.roundToInt()} Days"
    } else {
        "—"
    }
    val hasStuck = analytics.stuckVehicleCount > 0

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTileCard(
                label = "Sold vs. In Stock",
                value = "${analytics.soldCount} / ${analytics.activeStockCount}",
                subtitle = "Sold (${analytics.timeRange.shortLabel}) • Active",
                modifier = Modifier.weight(1f)
            )
            KpiTileCard(
                label = "Avg. Profit / Vehicle",
                value = if (analytics.soldCount > 0) {
                    Formatters.formatSignedInr(analytics.avgProfitPerVehicle)
                } else {
                    "—"
                },
                subtitle = marginSubtitle,
                valueColor = avgProfitColor,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiTileCard(
                label = "Avg. Days to Sell",
                value = avgDaysValue,
                subtitle = "Buy to sale turnaround",
                modifier = Modifier.weight(1f)
            )
            KpiTileCard(
                label = "Stuck (>45 Days)",
                value = "${analytics.stuckVehicleCount} Vehicles",
                subtitle = "${Formatters.formatInr(analytics.stuckCapitalAmount)} locked",
                valueColor = if (hasStuck) {
                    VahanBookColors.LossRed
                } else {
                    VahanBookColors.ProfitGreen
                },
                containerColor = if (hasStuck) {
                    VahanBookColors.LossRed.copy(alpha = 0.10f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiTileCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = MaterialTheme.colorScheme.surface
) {
    ElevatedCard(
        modifier = modifier,
        colors = CardDefaults.elevatedCardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class CostSegment(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
private fun CostStructureCard(
    timeRange: AnalyticsTimeRange,
    costBreakdown: CostBreakdown
) {
    val segments = listOf(
        CostSegment("Buy Price", costBreakdown.buyPrice, Color(0xFF283593)),
        CostSegment("Repair", costBreakdown.repairCost, Color(0xFF0284C7)),
        CostSegment("RTO & Paper", costBreakdown.rtoPaperCost, Color(0xFF0F766E)),
        CostSegment("Transfer", costBreakdown.transferCost, Color(0xFF7C3AED)),
        CostSegment("Rent", costBreakdown.rentCost, Color(0xFFD97706)),
        CostSegment("Other", costBreakdown.otherCost, Color(0xFF64748B))
    )
    val total = costBreakdown.total
    val scopeNote = if (timeRange == AnalyticsTimeRange.ALL_TIME) {
        "All vehicles"
    } else {
        "Sold in ${timeRange.displayName}"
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Cost Structure",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$scopeNote • Total ${Formatters.formatInr(total)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (total <= 0.0) {
                Text(
                    text = "No cost breakdown recorded for this period.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(trackColor)
                ) {
                    val activeSegments = segments.filter { it.amount > 0.0 }
                    var startX = 0f
                    activeSegments.forEachIndexed { index, segment ->
                        val width = if (index == activeSegments.lastIndex) {
                            (size.width - startX).coerceAtLeast(0f)
                        } else {
                            ((segment.amount / total) * size.width).toFloat()
                        }
                        if (width > 0f) {
                            drawRect(
                                color = segment.color,
                                topLeft = Offset(startX, 0f),
                                size = Size(width, size.height)
                            )
                            startX += width
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    segments.forEach { segment ->
                        val pct = (segment.amount / total) * 100.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(segment.color)
                                )
                                Text(
                                    text = segment.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${String.format(Locale.ENGLISH, "%.1f", pct)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatInr(segment.amount),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyProfitBarChartCard(points: List<MonthlyProfitPoint>) {
    val textMeasurer = rememberTextMeasurer()
    val axisColor = MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelTextColor = MaterialTheme.colorScheme.onSurfaceVariant
    val valueTextStyle = MaterialTheme.typography.labelSmall
    val axisTextStyle = MaterialTheme.typography.labelSmall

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "6-Month Net Profit",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Realized monthly profit across the last 6 months",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (points.isEmpty()) {
                Text(
                    text = "No monthly profit history yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val hasNonZero = points.any { abs(it.netProfit) >= 0.5 }
                val hasNegative = points.any { it.netProfit < -0.5 }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    val topValueReserve = 22.dp.toPx()
                    val monthAxisHeight = 22.dp.toPx()
                    val bottomNegativeReserve = if (hasNegative) 20.dp.toPx() else 6.dp.toPx()

                    val plotTop = topValueReserve
                    val plotBottom = (size.height - monthAxisHeight - bottomNegativeReserve)
                        .coerceAtLeast(plotTop + 20f)
                    val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)

                    val maxPos = points.maxOf { max(0.0, it.netProfit) }
                    val maxNeg = points.maxOf { max(0.0, -it.netProfit) }
                    val totalSpan = maxPos + maxNeg

                    val baselineY = when {
                        totalSpan <= 0.0 -> plotBottom
                        maxNeg <= 0.0 -> plotBottom
                        maxPos <= 0.0 -> plotTop
                        else -> plotTop + (plotHeight * (maxPos / totalSpan)).toFloat()
                    }

                    // Subtle top/mid reference gridlines
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, plotTop),
                        end = Offset(size.width, plotTop),
                        strokeWidth = 1.dp.toPx()
                    )
                    if (maxPos > 0.0 && maxNeg <= 0.0) {
                        val midY = plotTop + (baselineY - plotTop) / 2f
                        drawLine(
                            color = gridColor.copy(alpha = 0.5f),
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Zero baseline
                    drawLine(
                        color = axisColor,
                        start = Offset(0f, baselineY),
                        end = Offset(size.width, baselineY),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    val slotWidth = size.width / points.size
                    val barWidth = (slotWidth * 0.48f).coerceIn(14.dp.toPx(), 34.dp.toPx())
                    val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    points.forEachIndexed { index, point ->
                        val centerX = slotWidth * index + slotWidth / 2f
                        val barLeft = centerX - barWidth / 2f

                        val monthLayout = textMeasurer.measure(
                            text = point.monthLabel,
                            style = axisTextStyle
                        )
                        val monthX = (centerX - monthLayout.size.width / 2f)
                            .coerceIn(0f, (size.width - monthLayout.size.width).coerceAtLeast(0f))
                        val monthY = size.height - monthLayout.size.height
                        drawText(
                            textLayoutResult = monthLayout,
                            color = labelTextColor,
                            topLeft = Offset(monthX, monthY)
                        )

                        val value = point.netProfit
                        if (abs(value) >= 0.5 && totalSpan > 0.0) {
                            val isPositive = value > 0.0
                            val barColor = if (isPositive) {
                                VahanBookColors.ProfitGreen
                            } else {
                                VahanBookColors.LossRed
                            }
                            val rawHeight = ((abs(value) / totalSpan) * plotHeight).toFloat()
                            val barHeight = rawHeight.coerceAtLeast(4.dp.toPx())
                            val barTop = if (isPositive) {
                                (baselineY - barHeight).coerceAtLeast(plotTop)
                            } else {
                                baselineY
                            }
                            val clampedHeight = if (isPositive) {
                                (baselineY - barTop).coerceAtLeast(0f)
                            } else {
                                barHeight.coerceAtMost((plotBottom - baselineY).coerceAtLeast(0f))
                            }

                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(barLeft, barTop),
                                size = Size(barWidth, clampedHeight),
                                cornerRadius = cornerRadius
                            )

                            val valueText = Formatters.formatCompactInr(value)
                            val valueLayout = textMeasurer.measure(
                                text = valueText,
                                style = valueTextStyle
                            )
                            val valueX = (centerX - valueLayout.size.width / 2f)
                                .coerceIn(0f, (size.width - valueLayout.size.width).coerceAtLeast(0f))
                            val valueY = if (isPositive) {
                                (barTop - valueLayout.size.height - 3.dp.toPx()).coerceAtLeast(0f)
                            } else {
                                (barTop + clampedHeight + 3.dp.toPx())
                                    .coerceAtMost((monthY - valueLayout.size.height - 2.dp.toPx()).coerceAtLeast(0f))
                            }
                            drawText(
                                textLayoutResult = valueLayout,
                                color = barColor,
                                topLeft = Offset(valueX, valueY)
                            )
                        } else {
                            // Zero-value subtle baseline tick
                            drawRoundRect(
                                color = gridColor,
                                topLeft = Offset(barLeft, baselineY - 2.dp.toPx()),
                                size = Size(barWidth, 2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                    }
                }

                if (!hasNonZero) {
                    Text(
                        text = "No closed sales recorded in the last 6 months.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelPerformanceLeaderboardCard(
    timeRange: AnalyticsTimeRange,
    models: List<ModelPerformance>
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Top Performing Models",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Ranked by net profit (${timeRange.displayName})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (models.isEmpty()) {
                Text(
                    text = "No sold vehicles in the selected period yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                models.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    ModelLeaderboardRow(rank = index + 1, item = item)
                }
            }
        }
    }
}

@Composable
private fun ModelLeaderboardRow(
    rank: Int,
    item: ModelPerformance
) {
    val profitColor = if (item.totalProfit >= 0.0) {
        VahanBookColors.ProfitGreen
    } else {
        VahanBookColors.LossRed
    }
    val unitsLabel = if (item.unitsSold == 1) "1 sold" else "${item.unitsSold} sold"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.displayName.ifBlank { "Unnamed Model" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$unitsLabel • ${item.avgDaysToSell.roundToInt()}d avg hold",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = Formatters.formatSignedInr(item.totalProfit),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = profitColor
            )
            Text(
                text = "${Formatters.formatSignedInr(item.avgProfit)}/unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AgingWatchlistCard(
    vehicles: List<Vehicle>,
    onVehicleClick: (String) -> Unit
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Aging Watchlist (>30 Days)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Unsold vehicles held over 30 days, oldest first",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (vehicles.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = VahanBookColors.badgeBackground(VahanBookColors.ProfitGreen)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = VahanBookColors.ProfitGreen
                        )
                        Text(
                            text = "All stock moving fast — zero vehicles over 30 days",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = VahanBookColors.ProfitGreen
                        )
                    }
                }
            } else {
                vehicles.forEachIndexed { index, vehicle ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    AgingWatchlistRow(
                        vehicle = vehicle,
                        onClick = { onVehicleClick(vehicle.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AgingWatchlistRow(
    vehicle: Vehicle,
    onClick: () -> Unit
) {
    val days = vehicle.daysHeld()
    val tier = vehicle.agingTier()
    val pillColor = when (tier) {
        AgingTier.CRITICAL -> VahanBookColors.LossRed
        AgingTier.WARNING -> VahanBookColors.WarningAmber
        AgingTier.NORMAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val title = listOf(vehicle.brand, vehicle.model)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "Unnamed Vehicle" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val reg = Formatters.sanitizeVehicleNumber(vehicle.vehicleNumber)
                if (reg.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = reg,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Locked ${Formatters.formatInr(vehicle.totalCost)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = VahanBookColors.badgeBackground(pillColor)
            ) {
                Text(
                    text = Formatters.formatDaysHeld(days),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = pillColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "View vehicle detail",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AnalyticsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.BarChart,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No analytics yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add vehicles in Inventory and record sales to see profit splits, cost charts, and aging alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
