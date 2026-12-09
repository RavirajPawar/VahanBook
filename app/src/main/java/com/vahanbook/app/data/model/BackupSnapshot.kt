package com.vahanbook.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val lastBackedUpAt: String = "",
    val exportedBy: String = "",
    val vehicles: List<Vehicle> = emptyList(),
    val poolTransactions: List<PoolTransaction> = emptyList(),
    val partnerProfiles: List<PartnerProfile> = emptyList(),
    val customBrands: List<String> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}
