package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.CurrencyEntity
import com.example.data.remote.CbrApiService
import com.example.data.repository.CurrencyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CurrencyViewModel(application: Application) : AndroidViewModel(application) {

    private val apiService = CbrApiService.create()
    private val database = AppDatabase.getDatabase(application)
    private val repository = CurrencyRepository(apiService, database.currencyDao())

    // UI state
    val currencies: StateFlow<List<CurrencyEntity>> = repository.currencies
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _amountRub = MutableStateFlow("1000")
    val amountRub: StateFlow<String> = _amountRub.asStateFlow()

    private val _selectedCurrency = MutableStateFlow<CurrencyEntity?>(null)
    val selectedCurrency: StateFlow<CurrencyEntity?> = _selectedCurrency.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private var periodicJob: Job? = null

    init {
        // Initial fetch and start periodic updates
        refresh()
        startPeriodicUpdateTimer()
    }

    fun onAmountChanged(newAmount: String) {
        // Allow only valid float input (or empty)
        if (newAmount.isEmpty()) {
            _amountRub.value = ""
            return
        }
        val validated = newAmount.filter { it.isDigit() || it == '.' || it == ',' }
            .replace(',', '.')
            
        // Make sure there is at most one decimal point
        val parts = validated.split('.')
        if (parts.size <= 2) {
            _amountRub.value = validated
        }
    }

    fun selectCurrency(currency: CurrencyEntity) {
        _selectedCurrency.value = currency
    }

    fun refresh() {
        if (_isLoading.value) return
        viewModelScope.launch {
            _isLoading.value = true
            _lastError.value = null
            val result = repository.refreshRates()
            result.onFailure { t ->
                _lastError.value = t.localizedMessage ?: "Network error occurred"
            }
            _isLoading.value = false
            
            // Auto-select the first currency if none is selected yet and elements exist
            if (_selectedCurrency.value == null) {
                currencies.value.firstOrNull()?.let {
                    _selectedCurrency.value = it
                }
            }
        }
    }

    private fun startPeriodicUpdateTimer() {
        periodicJob?.cancel()
        periodicJob = viewModelScope.launch {
            while (true) {
                delay(5 * 60 * 1000) // Delay for 5 minutes
                repository.refreshRates()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        periodicJob?.cancel()
    }

    // Factory Class for convenient injection
    class Factory(private val application: Application) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CurrencyViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return CurrencyViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
