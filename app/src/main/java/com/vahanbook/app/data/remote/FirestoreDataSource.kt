package com.vahanbook.app.data.remote

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.Vehicle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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

    suspend fun restoreBackupSnapshot(snapshot: BackupSnapshot) {
        val operations = buildList<Pair<DocumentReference, Any>> {
            snapshot.vehicles.forEach { vehicle ->
                require(vehicle.id.isNotBlank()) { "Backup vehicle has blank id" }
                add(vehiclesCollection.document(vehicle.id) to vehicle)
            }
            snapshot.poolTransactions.forEach { tx ->
                require(tx.id.isNotBlank()) { "Backup pool transaction has blank id" }
                add(poolTransactionsCollection.document(tx.id) to tx)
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

    companion object {
        const val COLLECTION_VEHICLES = "vehicles"
        const val COLLECTION_POOL_TRANSACTIONS = "pool_transactions"
        private const val FIELD_BUY_DATE = "buyDate"
        private const val FIELD_DATE = "date"
        private const val MAX_BATCH_OPERATIONS = 450
    }
}
