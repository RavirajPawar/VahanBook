package com.vahanbook.app

import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapitalSummaryTest {

    @Test
    fun summaryFromEmptyData_returnsAllZeros() {
        val summary = CapitalSummary.from(emptyList(), emptyList())

        assertEquals(0.0, summary.totalCapitalInvested, 0.001)
        assertEquals(0.0, summary.capitalLockedInVehicles, 0.001)
        assertEquals(0.0, summary.totalRealizedProfit, 0.001)
        assertEquals(0.0, summary.netDistributableProfit, 0.001)
        assertEquals(0.0, summary.sharePerPartner, 0.001)
        assertEquals(0.0, summary.totalProfitPaidOut, 0.001)
        assertEquals(0.0, summary.totalMiscExpenses, 0.001)
        assertEquals(0.0, summary.undistributedProfit, 0.001)
        assertEquals(0.0, summary.cashInHand, 0.001)
        assertEquals(0.0, summary.totalBusinessValue, 0.001)
        assertTrue(summary.partnerContributions.isEmpty())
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
        // Gross Vehicle Profit = 8,000 - 2,000 = 6,000
        assertEquals(6_000.0, summary.totalRealizedProfit, 0.001)
        assertEquals(3_000.0, summary.totalProfitPaidOut, 0.001)
        assertEquals(1_200.0, summary.totalMiscExpenses, 0.001)
        // Net Distributable Profit = 6,000 - 1,200 = 4,800
        assertEquals(4_800.0, summary.netDistributableProfit, 0.001)
        // Undistributed Profit = 4,800 - 3,000 = 1,800
        assertEquals(1_800.0, summary.undistributedProfit, 0.001)
        // Cash in Hand = 180,000 + 6,000 - 85,000 - 3,000 - 1,200 = 96,800
        assertEquals(96_800.0, summary.cashInHand, 0.001)
        // Total Business Value = 96,800 + 85,000 = 181,800
        assertEquals(181_800.0, summary.totalBusinessValue, 0.001)
    }

    @Test
    fun partnerContributions_aggregatesByUidAndFallsBackToCaseInsensitiveName() {
        val profiles = listOf(
            PartnerProfile(uid = "uid-1", name = "Raviraj", email = "raviraj@vahanbook.app"),
            PartnerProfile(uid = "uid-2", name = "Suresh", email = "suresh@vahanbook.app")
        )
        val transactions = listOf(
            // New v1.1 tx with UID (even if stored name changed later, UID wins)
            PoolTransaction(
                id = "t1",
                type = PoolTxType.CAPITAL_IN,
                amount = 150_000.0,
                partnerUid = "uid-1",
                partnerName = "Raviraj Old"
            ),
            // Legacy v1.0 Capital Out tx without UID, matched case-insensitively by name
            PoolTransaction(
                id = "t2",
                type = PoolTxType.CAPITAL_WITHDRAWAL,
                amount = 25_000.0,
                partnerUid = "",
                partnerName = "raviraj"
            ),
            PoolTransaction(
                id = "t3",
                type = PoolTxType.PROFIT_PAYOUT,
                amount = 12_000.0,
                partnerUid = "uid-1",
                partnerName = "Raviraj"
            ),
            // Second partner Capital In + Payout
            PoolTransaction(
                id = "t4",
                type = PoolTxType.CAPITAL_IN,
                amount = 80_000.0,
                partnerUid = "uid-2",
                partnerName = "Suresh"
            ),
            PoolTransaction(
                id = "t5",
                type = PoolTxType.PROFIT_PAYOUT,
                amount = 5_000.0,
                partnerUid = "",
                partnerName = "SURESH"
            ),
            // Joint Pool Misc Expense should NOT create a partner contribution row
            PoolTransaction(
                id = "t6",
                type = PoolTxType.MISC_EXPENSE,
                amount = 2_000.0,
                partnerUid = "",
                partnerName = "Joint Pool"
            ),
            // Unmatched legacy partner name still rolls up cleanly
            PoolTransaction(
                id = "t7",
                type = PoolTxType.CAPITAL_IN,
                amount = 10_000.0,
                partnerUid = "",
                partnerName = "Investor Three"
            )
        )

        val summary = CapitalSummary.from(
            vehicles = emptyList(),
            transactions = transactions,
            partnerProfiles = profiles
        )

        assertEquals("Capital Out", PoolTxType.CAPITAL_WITHDRAWAL.displayName)
        assertEquals(3, summary.partnerContributions.size)

        val raviraj = summary.partnerContributions[0]
        assertEquals("uid-1", raviraj.uid)
        assertEquals("Raviraj", raviraj.name)
        assertEquals(150_000.0, raviraj.capitalIn, 0.001)
        assertEquals(25_000.0, raviraj.capitalOut, 0.001)
        assertEquals(125_000.0, raviraj.netCapital, 0.001)
        assertEquals(12_000.0, raviraj.profitPaidOut, 0.001)

        val suresh = summary.partnerContributions[1]
        assertEquals("uid-2", suresh.uid)
        assertEquals("Suresh", suresh.name)
        assertEquals(80_000.0, suresh.capitalIn, 0.001)
        assertEquals(0.0, suresh.capitalOut, 0.001)
        assertEquals(80_000.0, suresh.netCapital, 0.001)
        assertEquals(5_000.0, suresh.profitPaidOut, 0.001)

        val legacyThree = summary.partnerContributions[2]
        assertEquals("", legacyThree.uid)
        assertEquals("Investor Three", legacyThree.name)
        assertEquals(10_000.0, legacyThree.netCapital, 0.001)
        assertEquals(0.0, legacyThree.profitShareEarned, 0.001)
    }

    @Test
    fun profitDistribution_deductsMiscAndSplitsEquallyAcrossTwoAndThreePartners() {
        val soldVehicles = listOf(
            Vehicle(
                id = "v1",
                buyPrice = 100_000.0,
                status = VehicleStatus.SOLD,
                soldPrice = 135_000.0 // +35,000 gross vehicle profit
            )
        )
        val transactions = listOf(
            PoolTransaction(
                id = "m1",
                type = PoolTxType.MISC_EXPENSE,
                amount = 5_000.0,
                partnerName = CapitalSummary.JOINT_POOL_NAME
            ),
            PoolTransaction(
                id = "p1",
                type = PoolTxType.PROFIT_PAYOUT,
                amount = 10_000.0,
                partnerUid = "uid-r",
                partnerName = "Raviraj"
            )
        )

        val twoPartners = listOf(
            PartnerProfile(uid = "uid-r", name = "Raviraj", email = "raviraj@vahanbook.app"),
            PartnerProfile(uid = "uid-i", name = "Imran", email = "imran@vahanbook.app")
        )
        val twoPartnerSummary = CapitalSummary.from(soldVehicles, transactions, twoPartners)

        assertEquals(35_000.0, twoPartnerSummary.totalRealizedProfit, 0.001)
        assertEquals(5_000.0, twoPartnerSummary.totalMiscExpenses, 0.001)
        assertEquals(30_000.0, twoPartnerSummary.netDistributableProfit, 0.001)
        assertEquals(15_000.0, twoPartnerSummary.sharePerPartner, 0.001)
        assertEquals(10_000.0, twoPartnerSummary.totalProfitPaidOut, 0.001)
        assertEquals(20_000.0, twoPartnerSummary.undistributedProfit, 0.001)

        val raviraj = twoPartnerSummary.partnerContributions.first { it.uid == "uid-r" }
        assertEquals(15_000.0, raviraj.profitShareEarned, 0.001)
        assertEquals(10_000.0, raviraj.profitPaidOut, 0.001)
        assertEquals(5_000.0, raviraj.pendingProfit, 0.001)

        val imran = twoPartnerSummary.partnerContributions.first { it.uid == "uid-i" }
        assertEquals(15_000.0, imran.profitShareEarned, 0.001)
        assertEquals(0.0, imran.profitPaidOut, 0.001)
        assertEquals(15_000.0, imran.pendingProfit, 0.001)

        // 3 partners split ₹30,000 net distributable profit -> ₹10,000 each
        val threePartners = twoPartners + PartnerProfile(
            uid = "uid-a",
            name = "Amit",
            email = "amit@vahanbook.app"
        )
        val threePartnerSummary = CapitalSummary.from(soldVehicles, transactions, threePartners)
        assertEquals(10_000.0, threePartnerSummary.sharePerPartner, 0.001)
        assertEquals(0.0, threePartnerSummary.partnerContributions.first { it.uid == "uid-r" }.pendingProfit, 0.001)
        assertEquals(10_000.0, threePartnerSummary.partnerContributions.first { it.uid == "uid-i" }.pendingProfit, 0.001)
        assertEquals(10_000.0, threePartnerSummary.partnerContributions.first { it.uid == "uid-a" }.pendingProfit, 0.001)
    }
}
