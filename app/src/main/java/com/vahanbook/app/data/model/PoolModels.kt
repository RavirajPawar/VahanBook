package com.vahanbook.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class PoolTxType(val displayName: String) {
    CAPITAL_IN("Capital In"),
    PROFIT_PAYOUT("Profit Payout"),
    CAPITAL_WITHDRAWAL("Capital Withdrawal"),
    MISC_EXPENSE("Misc Expense")
}

@Serializable
enum class PaymentMode(val displayName: String) {
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    CASH("Cash")
}

@Serializable
data class PoolTransaction(
    val id: String = "",
    val type: PoolTxType = PoolTxType.CAPITAL_IN,
    val amount: Double = 0.0,
    val partnerName: String = "",
    val paymentMode: PaymentMode = PaymentMode.UPI,
    val date: Long = 0L,
    val note: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val createdBy: String = "",
    val updatedBy: String = ""
)

@Serializable
data class CapitalSummary(
    val totalCapitalInvested: Double = 0.0,
    val capitalLockedInVehicles: Double = 0.0,
    val totalRealizedProfit: Double = 0.0,
    val totalProfitPaidOut: Double = 0.0,
    val totalMiscExpenses: Double = 0.0,
    val undistributedProfit: Double = 0.0,
    val cashInHand: Double = 0.0,
    val totalBusinessValue: Double = 0.0
) {
    companion object {
        fun from(
            vehicles: List<Vehicle>,
            transactions: List<PoolTransaction>
        ): CapitalSummary {
            val capitalIn = transactions
                .filter { it.type == PoolTxType.CAPITAL_IN }
                .sumOf { it.amount }
            val capitalWithdrawal = transactions
                .filter { it.type == PoolTxType.CAPITAL_WITHDRAWAL }
                .sumOf { it.amount }
            val totalCapitalInvested = capitalIn - capitalWithdrawal

            val capitalLockedInVehicles = vehicles
                .filter { it.status != VehicleStatus.SOLD }
                .sumOf { it.totalCost }

            val totalRealizedProfit = vehicles
                .filter { it.status == VehicleStatus.SOLD }
                .sumOf { it.netProfit ?: 0.0 }

            val totalProfitPaidOut = transactions
                .filter { it.type == PoolTxType.PROFIT_PAYOUT }
                .sumOf { it.amount }

            val totalMiscExpenses = transactions
                .filter { it.type == PoolTxType.MISC_EXPENSE }
                .sumOf { it.amount }

            val undistributedProfit =
                totalRealizedProfit - totalProfitPaidOut - totalMiscExpenses

            val cashInHand = totalCapitalInvested +
                totalRealizedProfit -
                capitalLockedInVehicles -
                totalProfitPaidOut -
                totalMiscExpenses

            val totalBusinessValue = cashInHand + capitalLockedInVehicles

            return CapitalSummary(
                totalCapitalInvested = totalCapitalInvested,
                capitalLockedInVehicles = capitalLockedInVehicles,
                totalRealizedProfit = totalRealizedProfit,
                totalProfitPaidOut = totalProfitPaidOut,
                totalMiscExpenses = totalMiscExpenses,
                undistributedProfit = undistributedProfit,
                cashInHand = cashInHand,
                totalBusinessValue = totalBusinessValue
            )
        }
    }
}
