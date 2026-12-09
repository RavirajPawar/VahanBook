package com.vahanbook.app.data.remote

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.Vehicle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FirestoreDataSource(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    init {
        runCatching {
            firestore.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings {})
            }
        }
    }

    private val vehiclesCollection
        get() = firestore.collection(COLLECTION_VEHICLES)

    private val poolTransactionsCollection
        get() = firestore.collection(COLLECTION_POOL_TRANSACTIONS)

    private val partnerProfilesCollection
        get() = firestore.collection(COLLECTION_PARTNER_PROFILES)

    private val brandsConfigDoc
        get() = firestore.collection(COLLECTION_CONFIG).document(DOC_BRANDS)

    fun observeVehicles(): Flow<List<Vehicle>> = callbackFlow {
        val registration = vehiclesCollection
            .orderBy(FIELD_BUY_DATE, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val vehicles = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(Vehicle::class.java)?.let { parsed ->
                        if (parsed.id.isBlank()) parsed.copy(id = doc.id) else parsed
                    }
                }
                trySend(vehicles)
            }

        awaitClose { registration.remove() }
    }

    fun observePoolTransactions(): Flow<List<PoolTransaction>> = callbackFlow {
        val registration = poolTransactionsCollection
            .orderBy(FIELD_DATE, Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val transactions = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(PoolTransaction::class.java)?.let { parsed ->
                        if (parsed.id.isBlank()) parsed.copy(id = doc.id) else parsed
                    }
                }
                trySend(transactions)
            }

        awaitClose { registration.remove() }
    }

    fun observePartnerProfiles(): Flow<List<PartnerProfile>> = callbackFlow {
        val registration = partnerProfilesCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val profiles = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(PartnerProfile::class.java)?.let { parsed ->
                        if (parsed.uid.isBlank()) parsed.copy(uid = doc.id) else parsed
                    }
                }.sortedBy { it.name.lowercase(Locale.ROOT) }
                trySend(profiles)
            }

        awaitClose { registration.remove() }
    }

    fun observeCustomBrands(): Flow<List<String>> = callbackFlow {
        val registration = brandsConfigDoc
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val rawBrands = snapshot?.get(FIELD_BRANDS) as? List<*>
                val brands = deduplicateBrands(
                    rawBrands.orEmpty().mapNotNull { it as? String }
                )
                trySend(brands)
            }

        awaitClose { registration.remove() }
    }

    suspend fun upsertVehicle(vehicle: Vehicle) {
        require(vehicle.id.isNotBlank()) { "Vehicle id must not be blank" }
        vehiclesCollection.document(vehicle.id).set(vehicle).await()
    }

    suspend fun deleteVehicle(vehicleId: String) {
        require(vehicleId.isNotBlank()) { "Vehicle id must not be blank" }
        vehiclesCollection.document(vehicleId).delete().await()
    }

    suspend fun upsertPoolTransaction(tx: PoolTransaction) {
        require(tx.id.isNotBlank()) { "Transaction id must not be blank" }
        poolTransactionsCollection.document(tx.id).set(tx).await()
    }

    suspend fun deletePoolTransaction(txId: String) {
        require(txId.isNotBlank()) { "Transaction id must not be blank" }
        poolTransactionsCollection.document(txId).delete().await()
    }

    suspend fun ensurePartnerProfile(uid: String, email: String) {
        require(uid.isNotBlank()) { "Partner uid must not be blank" }
        val docRef = partnerProfilesCollection.document(uid)
        val existing = docRef.get().await()
        if (!existing.exists()) {
            val prefix = email.substringBefore('@').trim()
            val defaultName = prefix.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.ENGLISH) else ch.toString()
            }.ifBlank { "Partner" }
            val initialProfile = PartnerProfile(
                uid = uid,
                name = defaultName,
                email = email.trim(),
                phone = "",
                updatedAt = System.currentTimeMillis()
            )
            docRef.set(initialProfile).await()
        }
    }

    suspend fun upsertPartnerProfile(profile: PartnerProfile) {
        require(profile.uid.isNotBlank()) { "Partner uid must not be blank" }
        partnerProfilesCollection.document(profile.uid).set(profile).await()
    }

    suspend fun addCustomBrand(brand: String) {
        val trimmed = brand.trim()
        if (trimmed.isBlank()) return

        val existing = fetchCustomBrands()
        if (existing.any { it.equals(trimmed, ignoreCase = true) }) {
            return
        }

        val updated = deduplicateBrands(existing + trimmed).sortedBy { it.lowercase(Locale.ROOT) }
        val payload = mapOf(
            FIELD_BRANDS to updated,
            FIELD_UPDATED_AT to System.currentTimeMillis()
        )
        brandsConfigDoc.set(payload).await()
    }

    suspend fun fetchAllVehicles(): List<Vehicle> {
        val snapshot = vehiclesCollection
            .orderBy(FIELD_BUY_DATE, Query.Direction.DESCENDING)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Vehicle::class.java)?.let { parsed ->
                if (parsed.id.isBlank()) parsed.copy(id = doc.id) else parsed
            }
        }
    }

    suspend fun fetchAllPoolTransactions(): List<PoolTransaction> {
        val snapshot = poolTransactionsCollection
            .orderBy(FIELD_DATE, Query.Direction.DESCENDING)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(PoolTransaction::class.java)?.let { parsed ->
                if (parsed.id.isBlank()) parsed.copy(id = doc.id) else parsed
            }
        }
    }

    suspend fun fetchAllPartnerProfiles(): List<PartnerProfile> {
        val snapshot = partnerProfilesCollection.get().await()
        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(PartnerProfile::class.java)?.let { parsed ->
                if (parsed.uid.isBlank()) parsed.copy(uid = doc.id) else parsed
            }
        }.sortedBy { it.name.lowercase(Locale.ROOT) }
    }

    suspend fun fetchCustomBrands(): List<String> {
        val snapshot = brandsConfigDoc.get().await()
        val rawBrands = snapshot.get(FIELD_BRANDS) as? List<*>
        return deduplicateBrands(rawBrands.orEmpty().mapNotNull { it as? String })
    }

    suspend fun restoreBackupSnapshot(snapshot: BackupSnapshot) {
        val existingBrands = if (snapshot.customBrands.isNotEmpty()) {
            fetchCustomBrands()
        } else {
            emptyList()
        }
        val mergedBrands = deduplicateBrands(existingBrands + snapshot.customBrands)
            .sortedBy { it.lowercase(Locale.ROOT) }

        val operations = buildList<Pair<DocumentReference, Any>> {
            snapshot.vehicles.forEach { vehicle ->
                require(vehicle.id.isNotBlank()) { "Backup vehicle has blank id" }
                add(vehiclesCollection.document(vehicle.id) to vehicle)
            }
            snapshot.poolTransactions.forEach { tx ->
                require(tx.id.isNotBlank()) { "Backup pool transaction has blank id" }
                add(poolTransactionsCollection.document(tx.id) to tx)
            }
            snapshot.partnerProfiles.forEach { profile ->
                require(profile.uid.isNotBlank()) { "Backup partner profile has blank uid" }
                add(partnerProfilesCollection.document(profile.uid) to profile)
            }
            if (mergedBrands.isNotEmpty()) {
                val payload = mapOf(
                    FIELD_BRANDS to mergedBrands,
                    FIELD_UPDATED_AT to System.currentTimeMillis()
                )
                add(brandsConfigDoc to payload)
            }
        }

        operations.chunked(MAX_BATCH_OPERATIONS).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { (docRef, payload) ->
                batch.set(docRef, payload)
            }
            batch.commit().await()
        }
    }

    private fun deduplicateBrands(brands: List<String>): List<String> {
        val seen = linkedMapOf<String, String>()
        brands.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isNotEmpty()) {
                val key = trimmed.lowercase(Locale.ROOT)
                if (!seen.containsKey(key)) {
                    seen[key] = trimmed
                }
            }
        }
        return seen.values.toList()
    }

    companion object {
        const val COLLECTION_VEHICLES = "vehicles"
        const val COLLECTION_POOL_TRANSACTIONS = "pool_transactions"
        const val COLLECTION_PARTNER_PROFILES = "partner_profiles"
        const val COLLECTION_CONFIG = "vahanbook_config"
        const val DOC_BRANDS = "brands"

        private const val FIELD_BUY_DATE = "buyDate"
        private const val FIELD_DATE = "date"
        private const val FIELD_BRANDS = "brands"
        private const val FIELD_UPDATED_AT = "updatedAt"
        private const val MAX_BATCH_OPERATIONS = 450
    }
}
