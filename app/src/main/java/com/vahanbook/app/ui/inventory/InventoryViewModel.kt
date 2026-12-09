package com.vahanbook.app.ui.inventory

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vahanbook.app.data.model.BackupSnapshot
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.Vehicle
import com.vahanbook.app.data.model.VehicleStatus
import com.vahanbook.app.data.repository.VahanBookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InventorySortOption(val displayName: String) {
    NEWEST_BOUGHT("Newest Bought"),
    OLDEST_HELD("Oldest Held"),
    HIGHEST_PROFIT("Highest Profit"),
    HIGHEST_COST("Highest Cost")
}

data class InventoryUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSavingProfile: Boolean = false,
    val allVehicles: List<Vehicle> = emptyList(),
    val filteredVehicles: List<Vehicle> = emptyList(),
    val capitalSummary: CapitalSummary = CapitalSummary(),
    val partnerProfiles: List<PartnerProfile> = emptyList(),
    val availableBrands: List<String> = VahanBookRepository.DEFAULT_BRANDS,
    val selectedStatusFilter: VehicleStatus? = null,
    val sortOption: InventorySortOption = InventorySortOption.NEWEST_BOUGHT,
    val searchQuery: String = "",
    val statusCounts: Map<VehicleStatus?, Int> = emptyMap(),
    val lastBackupTimestamp: Long? = null,
    val backupFileSizeBytes: Long = 0L,
    val pendingRestoreSnapshot: BackupSnapshot? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class InventoryViewModel(
    private val repository: VahanBookRepository
) : ViewModel() {

    private val statusFilterFlow = MutableStateFlow<VehicleStatus?>(null)
    private val sortOptionFlow = MutableStateFlow(InventorySortOption.NEWEST_BOUGHT)
    private val searchQueryFlow = MutableStateFlow("")

    private val _uiState = MutableStateFlow(
        InventoryUiState(
            lastBackupTimestamp = repository.lastBackupTimestamp.value,
            backupFileSizeBytes = repository.getBackupFileSizeBytes()
        )
    )
    val uiState: StateFlow<InventoryUiState> = _uiState.asStateFlow()

    init {
        observeInventoryData()
    }

    private fun observeInventoryData() {
        viewModelScope.launch {
            val vehiclesFlow = repository.observeVehicles()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load vehicles."
                        )
                    }
                }

            val summaryFlow = repository.observeCapitalSummary()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to compute capital summary."
                        )
                    }
                }

            val profilesFlow = repository.observePartnerProfiles()
                .catch { emit(emptyList()) }

            val brandsFlow = repository.observeAvailableBrands()
                .catch { emit(VahanBookRepository.DEFAULT_BRANDS) }

            val dataTripleFlow = combine(
                vehiclesFlow,
                summaryFlow,
                profilesFlow,
                brandsFlow
            ) { vehicles, summary, profiles, brands ->
                DataSnapshot(vehicles, summary, profiles, brands)
            }

            combine(
                dataTripleFlow,
                statusFilterFlow,
                sortOptionFlow,
                searchQueryFlow,
                repository.lastBackupTimestamp
            ) { data, statusFilter, sortOption, query, backupTs ->
                val filtered = filterAndSortVehicles(
                    vehicles = data.vehicles,
                    statusFilter = statusFilter,
                    sortOption = sortOption,
                    searchQuery = query
                )
                val counts = mapOf(
                    null to data.vehicles.size,
                    VehicleStatus.IN_REPAIR to data.vehicles.count { it.status == VehicleStatus.IN_REPAIR },
                    VehicleStatus.IN_STOCK to data.vehicles.count { it.status == VehicleStatus.IN_STOCK },
                    VehicleStatus.SOLD to data.vehicles.count { it.status == VehicleStatus.SOLD }
                )

                UiCombinedSnapshot(
                    data = data,
                    filteredVehicles = filtered,
                    statusCounts = counts,
                    backupTimestamp = backupTs
                )
            }.collect { combined ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        allVehicles = combined.data.vehicles,
                        filteredVehicles = combined.filteredVehicles,
                        capitalSummary = combined.data.summary,
                        partnerProfiles = combined.data.profiles,
                        availableBrands = combined.data.brands,
                        selectedStatusFilter = statusFilterFlow.value,
                        sortOption = sortOptionFlow.value,
                        searchQuery = searchQueryFlow.value,
                        statusCounts = combined.statusCounts,
                        lastBackupTimestamp = combined.backupTimestamp,
                        backupFileSizeBytes = repository.getBackupFileSizeBytes()
                    )
                }
            }
        }
    }

    fun ensureCurrentPartnerProfile() {
        viewModelScope.launch {
            repository.ensureCurrentPartnerProfile()
        }
    }

    fun savePartnerProfile(name: String, phone: String, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSavingProfile) return
        _uiState.update { it.copy(isSavingProfile = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.savePartnerProfile(name = name, phone = phone)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = "Profile updated."
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            errorMessage = error.message ?: "Unable to update profile."
                        )
                    }
                }
        }
    }

    fun setStatusFilter(status: VehicleStatus?) {
        statusFilterFlow.value = status
    }

    fun setSortOption(option: InventorySortOption) {
        sortOptionFlow.value = option
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun saveVehicle(vehicle: Vehicle, onSuccess: (Vehicle) -> Unit = {}) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.saveVehicle(vehicle)
                .onSuccess { saved ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = if (vehicle.id.isBlank()) {
                                "Vehicle added and backed up."
                            } else {
                                "Vehicle updated and backed up."
                            }
                        )
                    }
                    onSuccess(saved)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Unable to save vehicle."
                        )
                    }
                }
        }
    }

    fun markAsSold(
        vehicle: Vehicle,
        soldDate: Long,
        soldPrice: Double,
        onSuccess: (Vehicle) -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.markVehicleAsSold(vehicle, soldDate, soldPrice)
                .onSuccess { saved ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = "Marked as Sold."
                        )
                    }
                    onSuccess(saved)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Unable to mark vehicle as sold."
                        )
                    }
                }
        }
    }

    fun toggleRepairStockStatus(vehicle: Vehicle) {
        if (vehicle.status == VehicleStatus.SOLD) return
        val nextStatus = if (vehicle.status == VehicleStatus.IN_REPAIR) {
            VehicleStatus.IN_STOCK
        } else {
            VehicleStatus.IN_REPAIR
        }
        saveVehicle(vehicle.copy(status = nextStatus))
    }

    fun deleteVehicle(vehicleId: String, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.deleteVehicle(vehicleId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = "Vehicle deleted."
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Unable to delete vehicle."
                        )
                    }
                }
        }
    }

    fun triggerBackup() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.triggerManualBackup()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = "Local JSON backup updated."
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Backup failed."
                        )
                    }
                }
        }
    }

    fun readBackupForPreview(uri: Uri) {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            repository.readBackupFromUri(uri)
                .onSuccess { snapshot ->
                    _uiState.update { it.copy(pendingRestoreSnapshot = snapshot) }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            pendingRestoreSnapshot = null,
                            errorMessage = error.message ?: "Invalid backup JSON file."
                        )
                    }
                }
        }
    }

    fun dismissRestorePreview() {
        _uiState.update { it.copy(pendingRestoreSnapshot = null) }
    }

    fun confirmRestoreBackup(snapshot: BackupSnapshot) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.restoreFromBackup(snapshot)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            pendingRestoreSnapshot = null,
                            backupFileSizeBytes = repository.getBackupFileSizeBytes(),
                            statusMessage = "Restored ${snapshot.vehicles.size} vehicles & ${snapshot.poolTransactions.size} pool entries."
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Restore failed."
                        )
                    }
                }
        }
    }

    fun getBackupShareUri(): Uri? = repository.getBackupShareUri()

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private fun filterAndSortVehicles(
        vehicles: List<Vehicle>,
        statusFilter: VehicleStatus?,
        sortOption: InventorySortOption,
        searchQuery: String
    ): List<Vehicle> {
        val nowMillis = System.currentTimeMillis()
        val normalizedQuery = searchQuery.trim().lowercase()

        val filtered = vehicles.filter { vehicle ->
            val matchesStatus = statusFilter == null || vehicle.status == statusFilter
            val matchesQuery = normalizedQuery.isEmpty() ||
                vehicle.brand.lowercase().contains(normalizedQuery) ||
                vehicle.model.lowercase().contains(normalizedQuery) ||
                "${vehicle.brand} ${vehicle.model}".lowercase().contains(normalizedQuery) ||
                vehicle.vehicleNumber.lowercase().contains(normalizedQuery) ||
                vehicle.boughtFrom.lowercase().contains(normalizedQuery) ||
                vehicle.monthYear.lowercase().contains(normalizedQuery) ||
                vehicle.remarks.lowercase().contains(normalizedQuery)
            matchesStatus && matchesQuery
        }

        return when (sortOption) {
            InventorySortOption.NEWEST_BOUGHT ->
                filtered.sortedByDescending { it.buyDate }

            InventorySortOption.OLDEST_HELD ->
                filtered.sortedByDescending { it.daysHeld(nowMillis) }

            InventorySortOption.HIGHEST_PROFIT ->
                filtered.sortedByDescending {
                    it.netProfit ?: it.expectedProfit ?: Double.NEGATIVE_INFINITY
                }

            InventorySortOption.HIGHEST_COST ->
                filtered.sortedByDescending { it.totalCost }
        }
    }

    private data class DataSnapshot(
        val vehicles: List<Vehicle>,
        val summary: CapitalSummary,
        val profiles: List<PartnerProfile>,
        val brands: List<String>
    )

    private data class UiCombinedSnapshot(
        val data: DataSnapshot,
        val filteredVehicles: List<Vehicle>,
        val statusCounts: Map<VehicleStatus?, Int>,
        val backupTimestamp: Long?
    )

    companion object {
        fun provideFactory(repository: VahanBookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(InventoryViewModel::class.java)) {
                        return InventoryViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
