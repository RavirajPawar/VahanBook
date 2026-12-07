package com.vahanbook.app

import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class CapitalSummaryTest {

    @Test
    fun summaryFromEmptyData_returnsAllZeros() {
        val summary = CapitalSummary.from(emptyList(), emptyList())

        assertEquals(0.0, summary.totalCapitalInvested, 0.001)
        assertEquals(0.0, summary.capitalLockedInVehicles, 0.001)
        assertEquals(0.0, summary.totalRealizedProfit, 0.001)
        assertEquals(0.0, summary.totalProfitPaidOut, 0.001)
        assertEquals(0.0, summary.totalMiscExpenses, 0.001)
        assertEquals(0.0, summary.undistributedProfit, 0.001)
        assertEquals(0.0, summary.cashInHand, 0.001)
        assertEquals(0.0, summary.totalBusinessValue, 0.001)
    }

    @Test
    fun summary_computesPoolCashLockedCapitalAndProfitSettlementCorrectly() {
        val vehicles = listOf(
            // Sold vehicle: totalCost = 45,000, soldPrice = 53,000 -> profit = +8,000
            Vehicle(
                id = "v1",
                buyPrice = 42_000.0,
                repairCost = 2_000.0,
                rtoPaperCost = 1_000.0,
                status = VehicleStatus.SOLD,
                soldPrice = 53_000.0
            ),
            // Sold vehicle with loss: totalCost = 32,000, soldPrice = 30,000 -> profit = -2,000
            Vehicle(
                id = "v2",
                buyPrice = 30_000.0,
                repairCost = 2_000.0,
                status = VehicleStatus.SOLD,
                soldPrice = 30_000.0
            ),
            // Active stock: locked = 60,000
            Vehicle(
                id = "v3",
                buyPrice = 55_000.0,
                repairCost = 3_500.0,
                rtoPaperCost = 1_500.0,
                status = VehicleStatus.IN_STOCK
            ),
            // In repair: locked = 25,000
            Vehicle(
                id = "v4",
                buyPrice = 24_000.0,
                otherCost = 1_000.0,
                status = VehicleStatus.IN_REPAIR
            )
        )

        val transactions = listOf(
            PoolTransaction(id = "t1", type = PoolTxType.CAPITAL_IN, amount = 100_000.0),
            PoolTransaction(id = "t2", type = PoolTxType.CAPITAL_IN, amount = 100_000.0),
            PoolTransaction(id = "t3", type = PoolTxType.CAPITAL_WITHDRAWAL, amount = 20_000.0),
            PoolTransaction(id = "t4", type = PoolTxType.PROFIT_PAYOUT, amount = 3_000.0),
            PoolTransaction(id = "t5", type = PoolTxType.MISC_EXPENSE, amount = 1_200.0)
        )

        val summary = CapitalSummary.from(vehicles, transactions)

        // Net Capital Invested = 200,000 - 20,000 = 180,000
        assertEquals(180_000.0, summary.totalCapitalInvested, 0.001)
        // Capital Locked = 60,000 + 25,000 = 85,000
        assertEquals(85_000.0, summary.capitalLockedInVehicles, 0.001)
        // Realized Profit = 8,000 - 2,000 = 6,000
        assertEquals(6_000.0, summary.totalRealizedProfit, 0.001)
        assertEquals(3_000.0, summary.totalProfitPaidOut, 0.001)
        assertEquals(1_200.0, summary.totalMiscExpenses, 0.001)
        // Undistributed Profit = 6,000 - 3,000 - 1,200 = 1,800
        assertEquals(1_800.0, summary.undistributedProfit, 0.001)
        // Cash in Hand = 180,000 + 6,000 - 85,000 - 3,000 - 1,200 = 96,800
        assertEquals(96_800.0, summary.cashInHand, 0.001)
        // Total Business Value = 96,800 + 85,000 = 181,800
        assertEquals(181_800.0, summary.totalBusinessValue, 0.001)
    }
}
