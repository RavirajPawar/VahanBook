package com.vahanbook.app.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vahanbook.app.data.model.AgingTier
import com.vahanbook.app.data.model.AnalyticsTimeRange
import com.vahanbook.app.data.model.BusinessAnalytics
import com.vahanbook.app.data.model.CostBreakdown
import com.vahanbook.app.data.model.ModelPerformance
import com.vahanbook.app.data.model.MonthlyProfitPoint
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PartnerProfitSummary
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.repository.VahanBookRepository
import com.vahanbook.app.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val selectedRange: AnalyticsTimeRange = AnalyticsTimeRange.ALL_TIME,
    val analytics: BusinessAnalytics = BusinessAnalytics(),
    val errorMessage: String? = null
)

class AnalyticsViewModel(
    private val repository: VahanBookRepository
) : ViewModel() {

    private val selectedRangeFlow = MutableStateFlow(AnalyticsTimeRange.ALL_TIME)

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        observeAnalytics()
    }

    private fun observeAnalytics() {
        viewModelScope.launch {
            val vehiclesFlow = repository.observeVehicles()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load analytics data."
                        )
                    }
                    emit(emptyList())
                }
            val transactionsFlow = repository.observePoolTransactions()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            errorMessage = error.message ?: "Failed to load pool transactions."
                        )
                    }
                    emit(emptyList())
                }
            val profilesFlow = repository.observePartnerProfiles()
                .catch { emit(emptyList()) }

            combine(
                vehiclesFlow,
                transactionsFlow,
                profilesFlow,
                selectedRangeFlow
            ) { vehicles, transactions, profiles, range ->
                computeAnalytics(
                    vehicles = vehicles,
                    poolTransactions = transactions,
                    partnerProfiles = profiles,
                    timeRange = range
                )
            }.collect { analytics ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        selectedRange = analytics.timeRange,
                        analytics = analytics
                    )
                }
            }
        }
    }

    fun setTimeRange(range: AnalyticsTimeRange) {
        selectedRangeFlow.value = range
    }

    companion object {
        fun computeAnalytics(
            vehicles: List<Vehicle>,
            poolTransactions: List<PoolTransaction> = emptyList(),
            partnerProfiles: List<PartnerProfile> = emptyList(),
            timeRange: AnalyticsTimeRange,
            nowMillis: Long = System.currentTimeMillis()
        ): BusinessAnalytics {
            val zone = Formatters.IST_ZONE
            val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            val rangeStartMillis = when (timeRange) {
                AnalyticsTimeRange.ALL_TIME -> null
                AnalyticsTimeRange.THIS_MONTH ->
                    today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
                AnalyticsTimeRange.LAST_3_MONTHS ->
                    today.minusMonths(3).atStartOfDay(zone).toInstant().toEpochMilli()
                AnalyticsTimeRange.THIS_YEAR ->
                    today.withDayOfYear(1).atStartOfDay(zone).toInstant().toEpochMilli()
            }

            val allSoldVehicles = vehicles.filter { it.status == VehicleStatus.SOLD }
            val filteredSoldVehicles = if (rangeStartMillis == null) {
                allSoldVehicles
            } else {
                allSoldVehicles.filter { vehicle ->
                    val effectiveSoldDate = vehicle.soldDate ?: vehicle.updatedAt
                    effectiveSoldDate >= rangeStartMillis
                }
            }

            val filteredPoolTransactions = if (rangeStartMillis == null) {
                poolTransactions
            } else {
                poolTransactions.filter { tx ->
                    val effectiveDate = if (tx.date > 0L) tx.date else tx.updatedAt
                    effectiveDate >= rangeStartMillis
                }
            }

            val activeVehicles = vehicles.filter { it.status != VehicleStatus.SOLD }
            val stuckVehicles = activeVehicles.filter {
                it.agingTier(nowMillis) == AgingTier.CRITICAL
            }
            val agingWatchlist = activeVehicles
                .filter { it.daysHeld(nowMillis) > 30 }
                .sortedByDescending { it.daysHeld(nowMillis) }

            val soldCount = filteredSoldVehicles.size
            val grossVehicleProfit = filteredSoldVehicles.sumOf { it.netProfit ?: 0.0 }
            val miscExpenses = filteredPoolTransactions
                .filter { it.type == PoolTxType.MISC_EXPENSE }
                .sumOf { it.amount }
            val netProfit = grossVehicleProfit - miscExpenses

            val partnerCount = partnerProfiles.size.coerceAtLeast(1)
            val sharePerPartner = netProfit / partnerCount
            val payoutTransactions = filteredPoolTransactions.filter {
                it.type == PoolTxType.PROFIT_PAYOUT
            }
            val partnerBreakdowns = partnerProfiles
                .map { profile ->
                    val displayName = profile.name.trim().ifBlank {
                        profile.email.substringBefore('@').ifBlank { "Partner" }
                    }
                    val paidOut = payoutTransactions
                        .filter { tx ->
                            when {
                                tx.partnerUid.isNotBlank() -> tx.partnerUid == profile.uid
                                else -> {
                                    val txName = tx.partnerName.trim()
                                    txName.equals(profile.name.trim(), ignoreCase = true) ||
                                        txName.equals(profile.email.trim(), ignoreCase = true)
                                }
                            }
                        }
                        .sumOf { it.amount }
                    PartnerProfitSummary(
                        uid = profile.uid,
                        name = displayName,
                        shareEarned = sharePerPartner,
                        paidOut = paidOut,
                        pending = sharePerPartner - paidOut
                    )
                }
                .sortedBy { it.name.lowercase(Locale.ROOT) }

            val totalSoldCost = filteredSoldVehicles.sumOf { it.totalCost }
            val avgProfitPerVehicle = if (soldCount > 0) grossVehicleProfit / soldCount else 0.0
            val avgMarginPercent = if (totalSoldCost > 0.0) {
                (grossVehicleProfit / totalSoldCost) * 100.0
            } else {
                0.0
            }
            val avgDaysToSell = if (soldCount > 0) {
                filteredSoldVehicles.map { it.daysHeld(nowMillis) }.average()
            } else {
                0.0
            }

            val costScopeVehicles = when {
                timeRange == AnalyticsTimeRange.ALL_TIME -> vehicles
                else -> filteredSoldVehicles
            }
            val costBreakdown = CostBreakdown(
                buyPrice = costScopeVehicles.sumOf { it.buyPrice },
                repairCost = costScopeVehicles.sumOf { it.repairCost },
                rtoPaperCost = costScopeVehicles.sumOf { it.rtoPaperCost },
                transferCost = costScopeVehicles.sumOf { it.transferCost },
                rentCost = costScopeVehicles.sumOf { it.rentCost },
                otherCost = costScopeVehicles.sumOf { it.otherCost }
            )

            val currentMonth = YearMonth.from(today)
            val lastSixMonths = (5L downTo 0L).map { offset ->
                currentMonth.minusMonths(offset)
            }
            val soldByMonth = allSoldVehicles.groupBy { vehicle ->
                val soldMillis = vehicle.soldDate ?: vehicle.updatedAt
                YearMonth.from(Instant.ofEpochMilli(soldMillis).atZone(zone))
            }
            val monthlyProfits = lastSixMonths.map { ym ->
                val monthVehicles = soldByMonth[ym].orEmpty()
                MonthlyProfitPoint(
                    monthLabel = ym.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    yearMonthKey = ym.toString(),
                    netProfit = monthVehicles.sumOf { it.netProfit ?: 0.0 },
                    unitsSold = monthVehicles.size
                )
            }

            val topModels = filteredSoldVehicles
                .groupBy { vehicle ->
                    val brandKey = vehicle.brand.trim().lowercase(Locale.ROOT)
                    val modelKey = vehicle.model.trim().lowercase(Locale.ROOT)
                    brandKey to modelKey
                }
                .values
                .map { group ->
                    val representative = group.first()
                    val units = group.size
                    val modelProfit = group.sumOf { it.netProfit ?: 0.0 }
                    ModelPerformance(
                        brand = representative.brand.trim(),
                        model = representative.model.trim(),
                        unitsSold = units,
                        totalProfit = modelProfit,
                        avgProfit = modelProfit / units,
                        avgDaysToSell = group.map { it.daysHeld(nowMillis) }.average()
                    )
                }
                .sortedWith(
                    compareByDescending<ModelPerformance> { it.totalProfit }
                        .thenBy { it.avgDaysToSell }
                )

            return BusinessAnalytics(
                timeRange = timeRange,
                grossVehicleProfit = grossVehicleProfit,
                miscExpenses = miscExpenses,
                netProfit = netProfit,
                partnerCount = partnerCount,
                sharePerPartner = sharePerPartner,
                partnerBreakdowns = partnerBreakdowns,
                soldCount = soldCount,
                activeStockCount = activeVehicles.size,
                avgProfitPerVehicle = avgProfitPerVehicle,
                avgMarginPercent = avgMarginPercent,
                avgDaysToSell = avgDaysToSell,
                stuckVehicleCount = stuckVehicles.size,
                stuckCapitalAmount = stuckVehicles.sumOf { it.totalCost },
                costBreakdown = costBreakdown,
                monthlyProfits = monthlyProfits,
                topModels = topModels,
                agingWatchlist = agingWatchlist
            )
        }

        fun provideFactory(repository: VahanBookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(AnalyticsViewModel::class.java)) {
                        return AnalyticsViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
