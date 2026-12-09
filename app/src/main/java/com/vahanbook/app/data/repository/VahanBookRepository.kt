package com.vahanbook.app.data.repository

import android.net.Uri
import com.vahanbook.app.auth.AuthRepository
import com.vahanbook.app.data.backup.LocalJsonBackupManager
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.remote.FirestoreDataSource
import com.vahanbook.app.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.Locale
import java.util.UUID

class VahanBookRepository(
    private val firestoreDataSource: FirestoreDataSource,
    private val authRepository: AuthRepository,
    private val backupManager: LocalJsonBackupManager
) {
    val lastBackupTimestamp: StateFlow<Long?> = backupManager.lastBackupTimestamp

    fun observeVehicles(): Flow<List<Vehicle>> = firestoreDataSource.observeVehicles()

    fun observePoolTransactions(): Flow<List<PoolTransaction>> =
        firestoreDataSource.observePoolTransactions()

    fun observePartnerProfiles(): Flow<List<PartnerProfile>> =
        firestoreDataSource.observePartnerProfiles()

    fun observeAvailableBrands(): Flow<List<String>> = combine(
        firestoreDataSource.observeCustomBrands(),
        observeVehicles()
    ) { customBrands, vehicles ->
        val merged = linkedMapOf<String, String>()
        (DEFAULT_BRANDS + customBrands + vehicles.map { it.brand }).forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty()) {
                val key = trimmed.lowercase(Locale.ROOT)
                if (!merged.containsKey(key)) {
                    merged[key] = trimmed
                }
            }
        }
        merged.values.sortedBy { it.lowercase(Locale.ROOT) }
    }

    fun observeCapitalSummary(): Flow<CapitalSummary> = combine(
        observeVehicles(),
        observePoolTransactions(),
        observePartnerProfiles()
    ) { vehicles, transactions, profiles ->
        CapitalSummary.from(vehicles, transactions, profiles)
    }

    fun getBackupFileSizeBytes(): Long = backupManager.getBackupFileSizeBytes()

    fun getBackupShareUri(): Uri? = backupManager.getShareableUri()

    suspend fun readBackupFromUri(uri: Uri): Result<BackupSnapshot> =
        backupManager.readBackupFromUri(uri)

    suspend fun ensureCurrentPartnerProfile(): Result<Unit> {
        return try {
            val uid = authRepository.currentUserUid()
            val email = authRepository.currentUserEmail()
            if (uid.isNotBlank() && email.isNotBlank()) {
                firestoreDataSource.ensurePartnerProfile(uid = uid, email = email)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun savePartnerProfile(name: String, phone: String): Result<PartnerProfile> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name is required."))
        }

        return try {
            val uid = authRepository.currentUserUid().takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Authenticated partner session is required.")
            val email = requireCurrentUserEmail()
            val profile = PartnerProfile(
                uid = uid,
                name = trimmedName,
                email = email,
                phone = phone.trim(),
                updatedAt = System.currentTimeMillis()
            )
            firestoreDataSource.upsertPartnerProfile(profile)
            syncLocalBackup(email)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun saveVehicle(vehicle: Vehicle): Result<Vehicle> {
        return try {
            val actor = requireCurrentUserEmail()
            val now = System.currentTimeMillis()
            val isNew = vehicle.id.isBlank()
            val resolvedId = if (isNew) UUID.randomUUID().toString() else vehicle.id
            val trimmedBrand = vehicle.brand.trim()

            val stamped = vehicle.copy(
                id = resolvedId,
                brand = trimmedBrand,
                model = vehicle.model.trim(),
                monthYear = vehicle.monthYear.trim(),
                vehicleNumber = Formatters.sanitizeVehicleNumber(vehicle.vehicleNumber),
                boughtFrom = vehicle.boughtFrom.trim(),
                remarks = vehicle.remarks.trim(),
                buyDate = if (vehicle.buyDate > 0L) vehicle.buyDate else now,
                soldDate = if (vehicle.status == VehicleStatus.SOLD) {
                    vehicle.soldDate ?: now
                } else {
                    null
                },
                soldPrice = if (vehicle.status == VehicleStatus.SOLD) {
                    vehicle.soldPrice
                } else {
                    null
                },
                createdAt = if (isNew || vehicle.createdAt <= 0L) now else vehicle.createdAt,
                updatedAt = now,
                createdBy = if (isNew || vehicle.createdBy.isBlank()) actor else vehicle.createdBy,
                updatedBy = actor
            )

            firestoreDataSource.upsertVehicle(stamped)
            if (trimmedBrand.isNotBlank() &&
                DEFAULT_BRANDS.none { it.equals(trimmedBrand, ignoreCase = true) }
            ) {
                firestoreDataSource.addCustomBrand(trimmedBrand)
            }
            syncLocalBackup(actor)
            Result.success(stamped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun markVehicleAsSold(
        vehicle: Vehicle,
        soldDate: Long,
        soldPrice: Double
    ): Result<Vehicle> {
        if (soldPrice < 0.0) {
            return Result.failure(IllegalArgumentException("Sold price cannot be negative."))
        }
        val resolvedSoldDate = if (soldDate > 0L) soldDate else System.currentTimeMillis()
        return saveVehicle(
            vehicle.copy(
                status = VehicleStatus.SOLD,
                soldDate = resolvedSoldDate,
                soldPrice = soldPrice
            )
        )
    }

    suspend fun deleteVehicle(vehicleId: String): Result<Unit> {
        return try {
            val actor = requireCurrentUserEmail()
            firestoreDataSource.deleteVehicle(vehicleId)
            syncLocalBackup(actor)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun savePoolTransaction(tx: PoolTransaction): Result<PoolTransaction> {
        if (tx.amount <= 0.0) {
            return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
        }
        if (tx.partnerName.isBlank()) {
            return Result.failure(IllegalArgumentException("Partner name is required."))
        }

        return try {
            val actor = requireCurrentUserEmail()
            val now = System.currentTimeMillis()
            val isNew = tx.id.isBlank()
            val resolvedId = if (isNew) UUID.randomUUID().toString() else tx.id

            val stamped = tx.copy(
                id = resolvedId,
                partnerUid = tx.partnerUid.trim(),
                partnerName = tx.partnerName.trim(),
                note = tx.note.trim(),
                date = if (tx.date > 0L) tx.date else now,
                createdAt = if (isNew || tx.createdAt <= 0L) now else tx.createdAt,
                updatedAt = now,
                createdBy = if (isNew || tx.createdBy.isBlank()) actor else tx.createdBy,
                updatedBy = actor
            )

            firestoreDataSource.upsertPoolTransaction(stamped)
            syncLocalBackup(actor)
            Result.success(stamped)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun deletePoolTransaction(txId: String): Result<Unit> {
        return try {
            val actor = requireCurrentUserEmail()
            firestoreDataSource.deletePoolTransaction(txId)
            syncLocalBackup(actor)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun restoreFromBackup(snapshot: BackupSnapshot): Result<Unit> {
        return try {
            val actor = requireCurrentUserEmail()
            firestoreDataSource.restoreBackupSnapshot(snapshot)
            syncLocalBackup(actor)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun triggerManualBackup(): Result<File> {
        return try {
            val actor = requireCurrentUserEmail()
            val file = syncLocalBackup(actor)
            Result.success(file)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    private suspend fun syncLocalBackup(exportedBy: String): File {
        val vehicles = firestoreDataSource.fetchAllVehicles()
        val transactions = firestoreDataSource.fetchAllPoolTransactions()
        val profiles = firestoreDataSource.fetchAllPartnerProfiles()
        val customBrands = firestoreDataSource.fetchCustomBrands()
        val snapshot = BackupSnapshot(
            schemaVersion = BackupSnapshot.CURRENT_SCHEMA_VERSION,
            lastBackedUpAt = Formatters.currentIstIsoTimestamp(),
            exportedBy = exportedBy,
            vehicles = vehicles,
            poolTransactions = transactions,
            partnerProfiles = profiles,
            customBrands = customBrands
        )
        return backupManager.writeBackup(snapshot).getOrThrow()
    }

    private fun requireCurrentUserEmail(): String {
        return authRepository.currentUserEmail().takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Authenticated partner session is required.")
    }

    companion object {
        val DEFAULT_BRANDS = listOf(
            "Hero",
            "Honda",
            "TVS",
            "Bajaj",
            "Suzuki",
            "Yamaha",
            "Royal Enfield"
        )
    }
}
