package com.vahanbook.app

import com.vahanbook.app.data.model.AgingTier
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class VehicleEconomicsTest {

    private fun istMillis(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        LocalDate.of(year, month, day)
            .atTime(hour, 0)
            .atZone(Formatters.IST_ZONE)
            .toInstant()
            .toEpochMilli()

    @Test
    fun totalCost_sumsAllSixCostComponentsIncludingTransferCost() {
        val vehicle = Vehicle(
            id = "v1",
            buyPrice = 42_000.0,
            repairCost = 2_500.0,
            rtoPaperCost = 1_200.0,
            transferCost = 1_500.0,
            rentCost = 500.0,
            otherCost = 300.0
        )

        assertEquals(48_000.0, vehicle.totalCost, 0.001)
    }

    @Test
    fun netProfitAndEqualPartnerShare_calculatedCorrectlyWhenSold() {
        val profitable = Vehicle(
            id = "v1",
            buyPrice = 40_000.0,
            repairCost = 3_000.0,
            rtoPaperCost = 1_000.0,
            transferCost = 1_000.0,
            status = VehicleStatus.SOLD,
            soldPrice = 54_000.0
        )
        assertEquals(9_000.0, profitable.netProfit!!, 0.001)
        assertEquals(4_500.0, profitable.equalPartnerShare(2)!!, 0.001)
        assertEquals(3_000.0, profitable.equalPartnerShare(3)!!, 0.001)
        assertEquals(9_000.0, profitable.equalPartnerShare(1)!!, 0.001)
        assertEquals(9_000.0, profitable.equalPartnerShare(0)!!, 0.001)

        val lossMaker = Vehicle(
            id = "v2",
            buyPrice = 50_000.0,
            repairCost = 5_000.0,
            status = VehicleStatus.SOLD,
            soldPrice = 51_000.0
        )
        assertEquals(-4_000.0, lossMaker.netProfit!!, 0.001)
        assertEquals(-2_000.0, lossMaker.equalPartnerShare(2)!!, 0.001)
    }

    @Test
    fun netProfitAndEqualPartnerShare_nullWhenUnsoldOrMissingSoldPrice() {
        val inStock = Vehicle(
            id = "v1",
            buyPrice = 40_000.0,
            status = VehicleStatus.IN_STOCK,
            targetPrice = 48_000.0
        )
        assertNull(inStock.netProfit)
        assertNull(inStock.equalPartnerShare(2))
        assertEquals(8_000.0, inStock.expectedProfit!!, 0.001)

        val soldWithoutPrice = Vehicle(
            id = "v2",
            buyPrice = 40_000.0,
            status = VehicleStatus.SOLD,
            soldPrice = null
        )
        assertNull(soldWithoutPrice.netProfit)
        assertNull(soldWithoutPrice.equalPartnerShare(2))
        assertNull(soldWithoutPrice.expectedProfit)
    }

    @Test
    fun expectedProfit_nullWhenSoldOrNoTargetPrice() {
        val noTarget = Vehicle(id = "v1", buyPrice = 30_000.0, targetPrice = 0.0)
        assertNull(noTarget.expectedProfit)

        val sold = Vehicle(
            id = "v2",
            buyPrice = 30_000.0,
            targetPrice = 40_000.0,
            status = VehicleStatus.SOLD,
            soldPrice = 38_000.0
        )
        assertNull(sold.expectedProfit)
    }

    @Test
    fun agingTierAndDaysHeld_respectThresholdsAndSoldFreeze() {
        val now = istMillis(2026, 6, 15, hour = 18)

        val day30 = Vehicle(
            id = "v30",
            buyDate = istMillis(2026, 5, 16),
            status = VehicleStatus.IN_STOCK
        )
        assertEquals(30, day30.daysHeld(now))
        assertEquals(AgingTier.NORMAL, day30.agingTier(now))

        val day31 = Vehicle(
            id = "v31",
            buyDate = istMillis(2026, 5, 15),
            status = VehicleStatus.IN_REPAIR
        )
        assertEquals(31, day31.daysHeld(now))
        assertEquals(AgingTier.WARNING, day31.agingTier(now))

        val day45 = Vehicle(
            id = "v45",
            buyDate = istMillis(2026, 5, 1),
            status = VehicleStatus.IN_STOCK
        )
        assertEquals(45, day45.daysHeld(now))
        assertEquals(AgingTier.WARNING, day45.agingTier(now))

        val day46 = Vehicle(
            id = "v46",
            buyDate = istMillis(2026, 4, 30),
            status = VehicleStatus.IN_STOCK
        )
        assertEquals(46, day46.daysHeld(now))
        assertEquals(AgingTier.CRITICAL, day46.agingTier(now))

        val oldButSold = Vehicle(
            id = "vSold",
            buyDate = istMillis(2026, 1, 1),
            soldDate = istMillis(2026, 1, 11),
            soldPrice = 50_000.0,
            status = VehicleStatus.SOLD
        )
        assertEquals(10, oldButSold.daysHeld(now))
        assertEquals(AgingTier.NORMAL, oldButSold.agingTier(now))
    }
}
