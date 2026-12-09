package com.vahanbook.app.data.model

import com.google.firebase.firestore.Exclude
import com.vahanbook.app.util.calendarDaysBetween
import kotlinx.serialization.Serializable

@Serializable
enum class VehicleType(val displayName: String) {
    TWO_WHEELER("Two-Wheeler"),
    FOUR_WHEELER("Four-Wheeler"),
    TRACTOR("Tractor")
}

@Serializable
enum class VehicleStatus(val displayName: String) {
    IN_REPAIR("In Repair"),
    IN_STOCK("In Stock"),
    SOLD("Sold")
}

@Serializable
enum class AgingTier(val displayName: String) {
    NORMAL("Normal"),
    WARNING("Warning"),
    CRITICAL("Stuck")
}

@Serializable
data class Vehicle(
    val id: String = "",
    val vehicleType: VehicleType = VehicleType.TWO_WHEELER,
    val brand: String = "",
    val model: String = "",
    val monthYear: String = "",
    val vehicleNumber: String = "",
    val buyDate: Long = 0L,
    val boughtFrom: String = "",
    val buyPrice: Double = 0.0,
    val repairCost: Double = 0.0,
    val rtoPaperCost: Double = 0.0,
    val transferCost: Double = 0.0,
    val rentCost: Double = 0.0,
    val otherCost: Double = 0.0,
    val status: VehicleStatus = VehicleStatus.IN_STOCK,
    val targetPrice: Double = 0.0,
    val soldDate: Long? = null,
    val soldPrice: Double? = null,
    val remarks: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val createdBy: String = "",
    val updatedBy: String = ""
) {
    @get:Exclude
    val totalCost: Double
        get() = buyPrice + repairCost + rtoPaperCost + transferCost + rentCost + otherCost

    @get:Exclude
    val netProfit: Double?
        get() = if (status == VehicleStatus.SOLD && soldPrice != null) {
            soldPrice - totalCost
        } else {
            null
        }

    @Exclude
    fun equalPartnerShare(partnerCount: Int): Double? {
        val profit = netProfit ?: return null
        return profit / partnerCount.coerceAtLeast(1)
    }

    @get:Exclude
    val expectedProfit: Double?
        get() = if (targetPrice > 0.0 && status != VehicleStatus.SOLD) {
            targetPrice - totalCost
        } else {
            null
        }

    @Exclude
    fun daysHeld(nowMillis: Long = System.currentTimeMillis()): Int {
        if (buyDate <= 0L) return 0
        val endMillis = if (status == VehicleStatus.SOLD && soldDate != null) soldDate else nowMillis
        return calendarDaysBetween(buyDate, endMillis).coerceAtLeast(0)
    }

    @Exclude
    fun agingTier(nowMillis: Long = System.currentTimeMillis()): AgingTier {
        if (status == VehicleStatus.SOLD) return AgingTier.NORMAL
        val days = daysHeld(nowMillis)
        return when {
            days > 45 -> AgingTier.CRITICAL
            days in 31..45 -> AgingTier.WARNING
            else -> AgingTier.NORMAL
        }
    }
}
