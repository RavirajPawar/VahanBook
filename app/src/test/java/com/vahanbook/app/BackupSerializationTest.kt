package com.vahanbook.app

import com.vahanbook.app.data.backup.LocalJsonBackupManager
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.data.model.PaymentMode
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupSerializationTest {

    @Test
    fun encodeAndDecodeBackupJson_roundTripsFullSnapshotWithSchemaV1() {
        val snapshot = BackupSnapshot(
            schemaVersion = BackupSnapshot.CURRENT_SCHEMA_VERSION,
            lastBackedUpAt = "2026-06-20T14:30:00+05:30",
            exportedBy = "partner1@vahanbook.app",
            vehicles = listOf(
                Vehicle(
                    id = "veh-1",
                    vehicleType = VehicleType.TWO_WHEELER,
                    brand = "Hero",
                    model = "Splendor Plus",
                    monthYear = "03/2023",
                    vehicleNumber = "MH12AB1234",
                    buyDate = 1770000000000L,
                    boughtFrom = "Ramesh Motors",
                    buyPrice = 42_000.0,
                    repairCost = 2_500.0,
                    rtoPaperCost = 1_200.0,
                    rentCost = 500.0,
                    otherCost = 300.0,
                    status = VehicleStatus.SOLD,
                    targetPrice = 55_000.0,
                    soldDate = 1771500000000L,
                    soldPrice = 53_500.0,
                    remarks = "Clean RC & insurance",
                    createdAt = 1770000000000L,
                    updatedAt = 1771500000000L,
                    createdBy = "partner1@vahanbook.app",
                    updatedBy = "partner2@vahanbook.app"
                )
            ),
            poolTransactions = listOf(
                PoolTransaction(
                    id = "tx-1",
                    type = PoolTxType.CAPITAL_IN,
                    amount = 150_000.0,
                    partnerName = "Partner 1",
                    paymentMode = PaymentMode.UPI,
                    date = 1769900000000L,
                    note = "Opening pool deposit",
                    createdAt = 1769900000000L,
                    updatedAt = 1769900000000L,
                    createdBy = "partner1@vahanbook.app",
                    updatedBy = "partner1@vahanbook.app"
                )
            )
        )

        val jsonText = LocalJsonBackupManager.encodeBackupJson(snapshot)

        assertTrue(jsonText.contains("\n"))
        assertTrue(jsonText.contains("\"schemaVersion\": 1"))
        assertTrue(jsonText.contains("MH12AB1234"))

        val decoded = LocalJsonBackupManager.decodeAndValidateBackupJson(jsonText)
        assertTrue(decoded.isSuccess)
        assertEquals(snapshot, decoded.getOrThrow())
    }

    @Test
    fun decodeAndValidateBackupJson_rejectsMalformedBlankAndUnsupportedPayloads() {
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson("").isFailure)
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson("   \n  ").isFailure)
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson("{not valid json").isFailure)
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson("""{"foo":"bar"}""").isFailure)

        val unsupportedSchema = """
            {
              "schemaVersion": 99,
              "vehicles": [],
              "poolTransactions": []
            }
        """.trimIndent()
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson(unsupportedSchema).isFailure)

        val missingVehicleId = """
            {
              "schemaVersion": 1,
              "vehicles": [{"id": "", "brand": "Hero", "model": "Splendor"}],
              "poolTransactions": []
            }
        """.trimIndent()
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson(missingVehicleId).isFailure)

        val missingTxId = """
            {
              "schemaVersion": 1,
              "vehicles": [],
              "poolTransactions": [{"id": "   ", "amount": 5000.0}]
            }
        """.trimIndent()
        assertTrue(LocalJsonBackupManager.decodeAndValidateBackupJson(missingTxId).isFailure)
    }
}
