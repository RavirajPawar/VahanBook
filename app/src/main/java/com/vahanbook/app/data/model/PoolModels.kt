package com.vahanbook.app.data.model

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class PoolTxType(val displayName: String) {
    CAPITAL_IN("Capital In"),
    PROFIT_PAYOUT("Profit Payout"),
    CAPITAL_WITHDRAWAL("Capital Out"),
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
    val partnerUid: String = "",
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
data class PartnerProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val updatedAt: Long = 0L
)

@Serializable
data class PartnerContribution(
    val uid: String = "",
    val name: String = "",
    val capitalIn: Double = 0.0,
    val capitalOut: Double = 0.0,
    val netCapital: Double = 0.0,
    val profitShareEarned: Double = 0.0,
    val profitPaidOut: Double = 0.0,
    val pendingProfit: Double = 0.0
)

@Serializable
data class CapitalSummary(
    val totalCapitalInvested: Double = 0.0,
    val capitalLockedInVehicles: Double = 0.0,
    val totalRealizedProfit: Double = 0.0,
    val netDistributableProfit: Double = 0.0,
    val sharePerPartner: Double = 0.0,
    val totalProfitPaidOut: Double = 0.0,
    val totalMiscExpenses: Double = 0.0,
    val undistributedProfit: Double = 0.0,
    val cashInHand: Double = 0.0,
    val totalBusinessValue: Double = 0.0,
    val partnerContributions: List<PartnerContribution> = emptyList()
) {
    companion object {
        const val JOINT_POOL_NAME = "Joint Pool"

        fun from(
            vehicles: List<Vehicle>,
            transactions: List<PoolTransaction>,
            partnerProfiles: List<PartnerProfile> = emptyList()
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

            val grossVehicleProfit = vehicles
                .filter { it.status == VehicleStatus.SOLD }
                .sumOf { it.netProfit ?: 0.0 }

            val totalProfitPaidOut = transactions
                .filter { it.type == PoolTxType.PROFIT_PAYOUT }
                .sumOf { it.amount }

            val totalMiscExpenses = transactions
                .filter { it.type == PoolTxType.MISC_EXPENSE }
                .sumOf { it.amount }

            val netDistributableProfit = grossVehicleProfit - totalMiscExpenses
            val partnerCount = partnerProfiles.size.coerceAtLeast(1)
            val sharePerPartner = netDistributableProfit / partnerCount
            val undistributedProfit = netDistributableProfit - totalProfitPaidOut

            val cashInHand = totalCapitalInvested +
                netDistributableProfit -
                capitalLockedInVehicles -
                totalProfitPaidOut

            val totalBusinessValue = cashInHand + capitalLockedInVehicles

            val partnerContributions = computePartnerContributions(
                transactions = transactions,
                partnerProfiles = partnerProfiles,
                sharePerPartner = sharePerPartner
            )

            return CapitalSummary(
                totalCapitalInvested = totalCapitalInvested,
                capitalLockedInVehicles = capitalLockedInVehicles,
                totalRealizedProfit = grossVehicleProfit,
                netDistributableProfit = netDistributableProfit,
                sharePerPartner = sharePerPartner,
                totalProfitPaidOut = totalProfitPaidOut,
                totalMiscExpenses = totalMiscExpenses,
                undistributedProfit = undistributedProfit,
                cashInHand = cashInHand,
                totalBusinessValue = totalBusinessValue,
                partnerContributions = partnerContributions
            )
        }

        private fun computePartnerContributions(
            transactions: List<PoolTransaction>,
            partnerProfiles: List<PartnerProfile>,
            sharePerPartner: Double
        ): List<PartnerContribution> {
            val contributionTxs = transactions.filter { tx ->
                tx.type == PoolTxType.CAPITAL_IN ||
                    tx.type == PoolTxType.CAPITAL_WITHDRAWAL ||
                    tx.type == PoolTxType.PROFIT_PAYOUT
            }

            data class Bucket(
                val uid: String,
                val name: String,
                val isActivePartner: Boolean,
                var capitalIn: Double = 0.0,
                var capitalOut: Double = 0.0,
                var profitPaidOut: Double = 0.0
            )

            val bucketsByKey = linkedMapOf<String, Bucket>()
            val profileByUid = partnerProfiles.associateBy { it.uid }

            partnerProfiles.forEach { profile ->
                val displayName = profile.name.trim().ifBlank {
                    profile.email.substringBefore('@').ifBlank { "Partner" }
                }
                bucketsByKey["uid:${profile.uid}"] = Bucket(
                    uid = profile.uid,
                    name = displayName,
                    isActivePartner = true
                )
            }

            contributionTxs.forEach { tx ->
                val matchedProfile = when {
                    tx.partnerUid.isNotBlank() -> profileByUid[tx.partnerUid]
                    else -> {
                        val trimmedName = tx.partnerName.trim()
                        if (trimmedName.isBlank() ||
                            trimmedName.equals(JOINT_POOL_NAME, ignoreCase = true)
                        ) {
                            null
                        } else {
                            partnerProfiles.firstOrNull { profile ->
                                profile.name.trim().equals(trimmedName, ignoreCase = true) ||
                                    profile.email.trim().equals(trimmedName, ignoreCase = true)
                            }
                        }
                    }
                }

                val bucket: Bucket? = if (matchedProfile != null) {
                    bucketsByKey["uid:${matchedProfile.uid}"]
                } else {
                    val trimmedName = tx.partnerName.trim()
                    if (tx.partnerUid.isNotBlank()) {
                        bucketsByKey.getOrPut("uid:${tx.partnerUid}") {
                            Bucket(
                                uid = tx.partnerUid,
                                name = trimmedName.ifBlank { "Partner" },
                                isActivePartner = false
                            )
                        }
                    } else if (trimmedName.isNotBlank() &&
                        !trimmedName.equals(JOINT_POOL_NAME, ignoreCase = true)
                    ) {
                        val nameKey = "name:${trimmedName.lowercase(Locale.ROOT)}"
                        bucketsByKey.getOrPut(nameKey) {
                            Bucket(
                                uid = "",
                                name = trimmedName,
                                isActivePartner = false
                            )
                        }
                    } else {
                        null
                    }
                }

                if (bucket != null) {
                    when (tx.type) {
                        PoolTxType.CAPITAL_IN -> bucket.capitalIn += tx.amount
                        PoolTxType.CAPITAL_WITHDRAWAL -> bucket.capitalOut += tx.amount
                        PoolTxType.PROFIT_PAYOUT -> bucket.profitPaidOut += tx.amount
                        PoolTxType.MISC_EXPENSE -> Unit
                    }
                }
            }

            return bucketsByKey.values
                .map { bucket ->
                    val earnedShare = if (bucket.isActivePartner) sharePerPartner else 0.0
                    PartnerContribution(
                        uid = bucket.uid,
                        name = bucket.name,
                        capitalIn = bucket.capitalIn,
                        capitalOut = bucket.capitalOut,
                        netCapital = bucket.capitalIn - bucket.capitalOut,
                        profitShareEarned = earnedShare,
                        profitPaidOut = bucket.profitPaidOut,
                        pendingProfit = earnedShare - bucket.profitPaidOut
                    )
                }
                .sortedWith(
                    compareByDescending<PartnerContribution> { it.netCapital }
                        .thenBy { it.name.lowercase(Locale.ROOT) }
                )
        }
    }
}

fun resolvePartnerDisplayName(
    emailOrName: String,
    profiles: List<PartnerProfile>
): String {
    val trimmed = emailOrName.trim()
    if (trimmed.isBlank()) return "Partner"
    val match = profiles.firstOrNull { profile ->
        profile.email.trim().equals(trimmed, ignoreCase = true) ||
            profile.uid.trim().equals(trimmed, ignoreCase = true) ||
            profile.name.trim().equals(trimmed, ignoreCase = true)
    }
    return match?.name?.trim()?.takeIf { it.isNotEmpty() } ?: trimmed
}
