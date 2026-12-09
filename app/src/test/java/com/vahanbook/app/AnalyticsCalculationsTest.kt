package com.vahanbook.app

import com.vahanbook.app.data.model.AnalyticsTimeRange
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.ui.analytics.AnalyticsViewModel
import com.vahanbook.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AnalyticsCalculationsTest {

    private fun istMillis(year: Int, month: Int, day: Int, hour: Int = 12): Long =
        LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(Formatters.IST_ZONE)
            .toInstant()
            .toEpochMilli()

    private val nowMillis = istMillis(2026, 6, 20)

    private fun sampleVehicles(): List<Vehicle> = listOf(
        // Sold this month (June 2026), Hero Splendor Plus, 10 days held, profit = +8,000 on 40,000 cost (20%)
        Vehicle(
            id = "s1",
            brand = "Hero",
            model = "Splendor Plus",
            buyDate = istMillis(2026, 6, 1),
            buyPrice = 38_000.0,
            repairCost = 1_500.0,
            rtoPaperCost = 500.0,
            status = VehicleStatus.SOLD,
            soldDate = istMillis(2026, 6, 11),
            soldPrice = 48_000.0
        ),
        // Sold this month (June 2026), lowercase brand/model normalization test, 20 days held, profit = +4,000 on 50,000 cost
        Vehicle(
            id = "s2",
            brand = "hero",
            model = "splendor plus",
            buyDate = istMillis(2026, 5, 25),
            buyPrice = 46_000.0,
            repairCost = 2_000.0,
            rtoPaperCost = 1_000.0,
            rentCost = 500.0,
            otherCost = 500.0,
            status = VehicleStatus.SOLD,
            soldDate = istMillis(2026, 6, 14),
            soldPrice = 54_000.0
        ),
        // Sold in April 2026 (within Last 3 Months & This Year, outside This Month), loss = -2,000
        Vehicle(
            id = "s3",
            brand = "Honda",
            model = "Activa 6G",
            buyDate = istMillis(2026, 4, 1),
            buyPrice = 50_000.0,
            repairCost = 2_000.0,
            status = VehicleStatus.SOLD,
            soldDate = istMillis(2026, 4, 16),
            soldPrice = 50_000.0
        ),
        // Sold in Dec 2025 (only in All Time, outside This Year / Last 3 Months / This Month, outside 6-month Jan..Jun window)
        Vehicle(
            id = "s4",
            brand = "Bajaj",
            model = "Pulsar 150",
            buyDate = istMillis(2025, 11, 20),
            buyPrice = 53_500.0,
            transferCost = 1_500.0,
            status = VehicleStatus.SOLD,
            soldDate = istMillis(2025, 12, 10),
            soldPrice = 65_000.0
        ),
        // Active unsold, 10 days held (normal)
        Vehicle(
            id = "a1",
            brand = "TVS",
            model = "Jupiter",
            buyDate = istMillis(2026, 6, 10),
            buyPrice = 45_000.0,
            status = VehicleStatus.IN_STOCK
        ),
        // Active unsold, 35 days held (warning, in watchlist)
        Vehicle(
            id = "a2",
            brand = "Suzuki",
            model = "Access 125",
            buyDate = istMillis(2026, 5, 16),
            buyPrice = 52_000.0,
            status = VehicleStatus.IN_STOCK
        ),
        // Active unsold, 55 days held (critical/stuck, in watchlist first)
        Vehicle(
            id = "a3",
            brand = "Royal Enfield",
            model = "Classic 350",
            buyDate = istMillis(2026, 4, 26),
            buyPrice = 120_000.0,
            repairCost = 5_000.0,
            status = VehicleStatus.IN_REPAIR
        )
    )

    @Test
    fun allTimeAnalytics_computesTotalsSplitKpisCostModelsSeriesAndWatchlist() {
        val result = AnalyticsViewModel.computeAnalytics(
            vehicles = sampleVehicles(),
            timeRange = AnalyticsTimeRange.ALL_TIME,
            nowMillis = nowMillis
        )

        // Total Profit = 8,000 + 4,000 - 2,000 + 10,000 = 20,000
        assertEquals(20_000.0, result.grossVehicleProfit, 0.001)
        assertEquals(0.0, result.miscExpenses, 0.001)
        assertEquals(20_000.0, result.netProfit, 0.001)
        assertEquals(1, result.partnerCount)
        assertEquals(20_000.0, result.sharePerPartner, 0.001)
        assertEquals(4, result.soldCount)
        assertEquals(3, result.activeStockCount)
        assertEquals(5_000.0, result.avgProfitPerVehicle, 0.001)
        // Total sold cost = 40k + 50k + 52k + 55k = 197k -> margin = 20k / 197k * 100
        assertEquals((20_000.0 / 197_000.0) * 100.0, result.avgMarginPercent, 0.001)
        // Days held: s1=10, s2=20, s3=15, s4=20 -> avg = 16.25
        assertEquals(16.25, result.avgDaysToSell, 0.001)

        // Stuck >45d: only a3 (55d, 125,000 locked)
        assertEquals(1, result.stuckVehicleCount)
        assertEquals(125_000.0, result.stuckCapitalAmount, 0.001)

        // Aging watchlist >30d: [a3 (55d), a2 (35d)]
        assertEquals(listOf("a3", "a2"), result.agingWatchlist.map { it.id })

        // Cost breakdown across ALL vehicles in ALL_TIME
        assertEquals(404_500.0, result.costBreakdown.buyPrice, 0.001)
        assertEquals(10_500.0, result.costBreakdown.repairCost, 0.001)
        assertEquals(1_500.0, result.costBreakdown.rtoPaperCost, 0.001)
        assertEquals(1_500.0, result.costBreakdown.transferCost, 0.001)
        assertEquals(500.0, result.costBreakdown.rentCost, 0.001)
        assertEquals(500.0, result.costBreakdown.otherCost, 0.001)
        assertEquals(419_000.0, result.costBreakdown.total, 0.001)

        // Top models: Hero Splendor Plus (2 units, +12k), Bajaj Pulsar 150 (1 unit, +10k), Honda Activa 6G (1 unit, -2k)
        assertEquals(3, result.topModels.size)
        assertEquals("Hero", result.topModels[0].brand)
        assertEquals(2, result.topModels[0].unitsSold)
        assertEquals(12_000.0, result.topModels[0].totalProfit, 0.001)
        assertEquals(15.0, result.topModels[0].avgDaysToSell, 0.001)
        assertEquals("Bajaj", result.topModels[1].brand)
        assertEquals("Honda", result.topModels[2].brand)

        // 6-Month series: Jan..Jun 2026
        assertEquals(6, result.monthlyProfits.size)
        assertEquals(
            listOf("2026-01", "2026-02", "2026-03", "2026-04", "2026-05", "2026-06"),
            result.monthlyProfits.map { it.yearMonthKey }
        )
        assertEquals(listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun"), result.monthlyProfits.map { it.monthLabel })
        assertEquals(-2_000.0, result.monthlyProfits[3].netProfit, 0.001) // Apr
        assertEquals(12_000.0, result.monthlyProfits[5].netProfit, 0.001) // Jun
    }

    @Test
    fun thisMonthFilter_restrictsSalesAndCostScopeToJune2026() {
        val result = AnalyticsViewModel.computeAnalytics(
            vehicles = sampleVehicles(),
            timeRange = AnalyticsTimeRange.THIS_MONTH,
            nowMillis = nowMillis
        )

        assertEquals(AnalyticsTimeRange.THIS_MONTH, result.timeRange)
        assertEquals(2, result.soldCount)
        assertEquals(12_000.0, result.grossVehicleProfit, 0.001)
        assertEquals(12_000.0, result.netProfit, 0.001)
        assertEquals(12_000.0, result.sharePerPartner, 0.001)
        assertEquals(6_000.0, result.avgProfitPerVehicle, 0.001)
        assertEquals(15.0, result.avgDaysToSell, 0.001)

        // Cost breakdown in non-ALL_TIME range covers filtered sold vehicles (s1 + s2 = 90,000)
        assertEquals(90_000.0, result.costBreakdown.total, 0.001)
        assertEquals(1, result.topModels.size)
        assertTrue(result.agingWatchlist.size == 2)
    }

    @Test
    fun thisYearAndLast3Months_excludeDecember2025Sale() {
        val last3Months = AnalyticsViewModel.computeAnalytics(
            vehicles = sampleVehicles(),
            timeRange = AnalyticsTimeRange.LAST_3_MONTHS,
            nowMillis = nowMillis
        )
        assertEquals(3, last3Months.soldCount)
        assertEquals(10_000.0, last3Months.netProfit, 0.001)

        val thisYear = AnalyticsViewModel.computeAnalytics(
            vehicles = sampleVehicles(),
            timeRange = AnalyticsTimeRange.THIS_YEAR,
            nowMillis = nowMillis
        )
        assertEquals(3, thisYear.soldCount)
        assertEquals(10_000.0, thisYear.netProfit, 0.001)
    }

    @Test
    fun miscDeductionAndPartnerBreakdowns_filterByRangeAndSplitAcrossPartners() {
        val vehicles = listOf(
            Vehicle(
                id = "v1",
                brand = "Hero",
                model = "Splendor Plus",
                buyDate = istMillis(2026, 6, 1),
                buyPrice = 100_000.0,
                status = VehicleStatus.SOLD,
                soldDate = istMillis(2026, 6, 10),
                soldPrice = 135_000.0 // +35,000 in June
            )
        )
        val transactions = listOf(
            // June misc expense (included in THIS_MONTH and ALL_TIME)
            PoolTransaction(
                id = "m1",
                type = PoolTxType.MISC_EXPENSE,
                amount = 5_000.0,
                date = istMillis(2026, 6, 12)
            ),
            // May misc expense (included in ALL_TIME, excluded from THIS_MONTH)
            PoolTransaction(
                id = "m2",
                type = PoolTxType.MISC_EXPENSE,
                amount = 3_000.0,
                date = istMillis(2026, 5, 10)
            ),
            // June payout to Raviraj
            PoolTransaction(
                id = "p1",
                type = PoolTxType.PROFIT_PAYOUT,
                amount = 10_000.0,
                partnerUid = "uid-r",
                partnerName = "Raviraj",
                date = istMillis(2026, 6, 15)
            )
        )
        val twoPartners = listOf(
            PartnerProfile(uid = "uid-r", name = "Raviraj", email = "raviraj@vahanbook.app"),
            PartnerProfile(uid = "uid-i", name = "Imran", email = "imran@vahanbook.app")
        )

        val juneOnly = AnalyticsViewModel.computeAnalytics(
            vehicles = vehicles,
            poolTransactions = transactions,
            partnerProfiles = twoPartners,
            timeRange = AnalyticsTimeRange.THIS_MONTH,
            nowMillis = nowMillis
        )
        assertEquals(35_000.0, juneOnly.grossVehicleProfit, 0.001)
        assertEquals(5_000.0, juneOnly.miscExpenses, 0.001)
        assertEquals(30_000.0, juneOnly.netProfit, 0.001)
        assertEquals(2, juneOnly.partnerCount)
        assertEquals(15_000.0, juneOnly.sharePerPartner, 0.001)

        val raviraj = juneOnly.partnerBreakdowns.first { it.uid == "uid-r" }
        assertEquals(15_000.0, raviraj.shareEarned, 0.001)
        assertEquals(10_000.0, raviraj.paidOut, 0.001)
        assertEquals(5_000.0, raviraj.pending, 0.001)

        val imran = juneOnly.partnerBreakdowns.first { it.uid == "uid-i" }
        assertEquals(15_000.0, imran.shareEarned, 0.001)
        assertEquals(0.0, imran.paidOut, 0.001)
        assertEquals(15_000.0, imran.pending, 0.001)

        // 3 partners equal split in THIS_MONTH
        val threePartners = twoPartners + PartnerProfile(
            uid = "uid-a",
            name = "Amit",
            email = "amit@vahanbook.app"
        )
        val threePartnerJune = AnalyticsViewModel.computeAnalytics(
            vehicles = vehicles,
            poolTransactions = transactions,
            partnerProfiles = threePartners,
            timeRange = AnalyticsTimeRange.THIS_MONTH,
            nowMillis = nowMillis
        )
        assertEquals(3, threePartnerJune.partnerCount)
        assertEquals(10_000.0, threePartnerJune.sharePerPartner, 0.001)
        assertEquals(0.0, threePartnerJune.partnerBreakdowns.first { it.uid == "uid-r" }.pending, 0.001)
        assertEquals(10_000.0, threePartnerJune.partnerBreakdowns.first { it.uid == "uid-a" }.pending, 0.001)

        // ALL_TIME includes May's ₹3,000 misc too -> 35k - 8k = 27k
        val allTime = AnalyticsViewModel.computeAnalytics(
            vehicles = vehicles,
            poolTransactions = transactions,
            partnerProfiles = twoPartners,
            timeRange = AnalyticsTimeRange.ALL_TIME,
            nowMillis = nowMillis
        )
        assertEquals(8_000.0, allTime.miscExpenses, 0.001)
        assertEquals(27_000.0, allTime.netProfit, 0.001)
        assertEquals(13_500.0, allTime.sharePerPartner, 0.001)
    }
}
