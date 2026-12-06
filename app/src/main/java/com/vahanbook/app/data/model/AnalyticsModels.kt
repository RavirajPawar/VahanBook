package com.vahanbook.app.data.model

enum class AnalyticsTimeRange(val displayName: String, val shortLabel: String) {
    ALL_TIME("All Time", "All"),
    THIS_MONTH("This Month", "Month"),
    LAST_3_MONTHS("Last 3 Months", "3M"),
    THIS_YEAR("This Year", "Year")
}

data class ModelPerformance(
    val brand: String,
    val model: String,
    val unitsSold: Int,
    val totalProfit: Double,
    val avgProfit: Double,
    val avgDaysToSell: Double
) {
    val displayName: String
        get() = listOf(brand, model).filter { it.isNotBlank() }.joinToString(" ")
}

data class MonthlyProfitPoint(
    val monthLabel: String,
    val yearMonthKey: String,
    val netProfit: Double,
    val unitsSold: Int = 0
)

data class CostBreakdown(
    val buyPrice: Double = 0.0,
    val repairCost: Double = 0.0,
    val rtoPaperCost: Double = 0.0,
    val rentCost: Double = 0.0,
    val otherCost: Double = 0.0
) {
    val total: Double
        get() = buyPrice + repairCost + rtoPaperCost + rentCost + otherCost
}

data class BusinessAnalytics(
    val timeRange: AnalyticsTimeRange = AnalyticsTimeRange.ALL_TIME,
    val totalProfit: Double = 0.0,
    val partnerShareEach: Double = 0.0,
    val soldCount: Int = 0,
    val activeStockCount: Int = 0,
    val avgProfitPerVehicle: Double = 0.0,
    val avgMarginPercent: Double = 0.0,
    val avgDaysToSell: Double = 0.0,
    val stuckVehicleCount: Int = 0,
    val stuckCapitalAmount: Double = 0.0,
    val costBreakdown: CostBreakdown = CostBreakdown(),
    val monthlyProfits: List<MonthlyProfitPoint> = emptyList(),
    val topModels: List<ModelPerformance> = emptyList(),
    val agingWatchlist: List<Vehicle> = emptyList()
)
