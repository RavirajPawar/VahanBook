package com.vahanbook.app.ui.capital

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vahanbook.app.data.model.CapitalSummary
import com.vahanbook.app.data.model.PartnerProfile
import com.vahanbook.app.data.model.PoolTransaction
import com.vahanbook.app.data.model.PoolTxType
import com.vahanbook.app.data.repository.VahanBookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CapitalUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val summary: CapitalSummary = CapitalSummary(),
    val transactions: List<PoolTransaction> = emptyList(),
    val filteredTransactions: List<PoolTransaction> = emptyList(),
    val partnerProfiles: List<PartnerProfile> = emptyList(),
    val selectedTypeFilter: PoolTxType? = null,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class CapitalViewModel(
    private val repository: VahanBookRepository
) : ViewModel() {

    private val typeFilterFlow = MutableStateFlow<PoolTxType?>(null)

    private val _uiState = MutableStateFlow(CapitalUiState())
    val uiState: StateFlow<CapitalUiState> = _uiState.asStateFlow()

    init {
        observeCapitalData()
    }

    private fun observeCapitalData() {
        viewModelScope.launch {
            val summaryFlow = repository.observeCapitalSummary()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load capital summary."
                        )
                    }
                }

            val txFlow = repository.observePoolTransactions()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Failed to load pool transactions."
                        )
                    }
                }

            val profilesFlow = repository.observePartnerProfiles()
                .catch { emit(emptyList()) }

            combine(summaryFlow, txFlow, profilesFlow, typeFilterFlow) { summary, transactions, profiles, filter ->
                val filtered = if (filter == null) {
                    transactions
                } else {
                    transactions.filter { it.type == filter }
                }
                CapitalCombined(summary, transactions, profiles, filtered)
            }.collect { combined ->
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        summary = combined.summary,
                        transactions = combined.transactions,
                        filteredTransactions = combined.filtered,
                        partnerProfiles = combined.profiles,
                        selectedTypeFilter = typeFilterFlow.value
                    )
                }
            }
        }
    }

    private data class CapitalCombined(
        val summary: CapitalSummary,
        val transactions: List<PoolTransaction>,
        val profiles: List<PartnerProfile>,
        val filtered: List<PoolTransaction>
    )

    fun setTypeFilter(type: PoolTxType?) {
        typeFilterFlow.value = type
    }

    fun saveTransaction(tx: PoolTransaction, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.savePoolTransaction(tx)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            statusMessage = if (tx.id.isBlank()) {
                                "Transaction recorded and backed up."
                            } else {
                                "Transaction updated and backed up."
                            }
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Unable to save transaction."
                        )
                    }
                }
        }
    }

    fun deleteTransaction(txId: String, onSuccess: () -> Unit = {}) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }

        viewModelScope.launch {
            repository.deletePoolTransaction(txId)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            statusMessage = "Transaction deleted."
                        )
                    }
                    onSuccess()
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message ?: "Unable to delete transaction."
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    companion object {
        fun provideFactory(repository: VahanBookRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(CapitalViewModel::class.java)) {
                        return CapitalViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
