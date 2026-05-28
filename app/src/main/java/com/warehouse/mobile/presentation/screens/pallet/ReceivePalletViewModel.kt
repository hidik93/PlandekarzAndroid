package com.warehouse.mobile.presentation.screens.pallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.scanner.DataWedgeManager
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.usecase.warehouse.ReceivePalletUseCase
import com.warehouse.mobile.presentation.common.AuthErrorHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class ReceivePalletViewModel @Inject constructor(
    private val receivePalletUseCase: ReceivePalletUseCase,
    private val dataWedgeManager: DataWedgeManager,
    private val authErrorHandler: AuthErrorHandler
) : ViewModel() {

    private val _state = MutableStateFlow(ReceivePalletState())
    val state: StateFlow<ReceivePalletState> = _state.asStateFlow()

    init {
        Timber.d("ReceivePalletViewModel initialized")
        observeScans()
    }

    private fun observeScans() {
        viewModelScope.launch {
            Timber.d("Starting to observe scans...")
            dataWedgeManager.observeScans().collect { scanResult ->
                Timber.d("Scan received in ViewModel: ${scanResult.data}")
                handleScan(scanResult.data)
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        Timber.d("ReceivePalletViewModel cleared")
    }

    private fun handleScan(scannedData: String) {
        _state.update { currentState ->
            when {
                currentState.isWaitingForPalletScan -> {
                    Timber.d("Setting pallet code: $scannedData")
                    currentState.copy(
                        palletCode = scannedData,
                        isWaitingForPalletScan = false,
                        isWaitingForRackScan = true,
                        error = null
                    )
                }
                currentState.isWaitingForRackScan -> {
                    Timber.d("Setting rack code: $scannedData")
                    currentState.copy(
                        rackCode = scannedData,
                        isWaitingForRackScan = false,
                        error = null
                    )
                }
                else -> {
                    Timber.w("Scan received but not waiting for any scan")
                    currentState
                }
            }
        }
    }

    fun onPalletCodeChange(code: String) {
        _state.update { it.copy(palletCode = code, error = null) }
    }

    fun onRackCodeChange(code: String) {
        _state.update { it.copy(rackCode = code, error = null) }
    }

    fun onSubmit() {
        val currentState = _state.value

        if (!currentState.canSubmit) {
            Timber.w("Cannot submit - validation failed")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, successMessage = null) }

            Timber.d("Submitting pallet: ${currentState.palletCode} to rack: ${currentState.rackCode}")

            when (val result = receivePalletUseCase(currentState.palletCode, currentState.rackCode)) {
                is Result.Success -> {
                    Timber.d("Pallet received successfully: ${result.data}")
                    _state.update {
                        it.copy(
                            isLoading = false,
                            successMessage = result.data,
                            error = null
                        )
                    }
                    // Reset form after 2 seconds
                    kotlinx.coroutines.delay(2000)
                    resetForm()
                }
                is Result.Error -> {
                    Timber.e("Failed to receive pallet: ${result.exception.message}")
                    authErrorHandler.handleError(result.exception)
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = result.exception.message ?: "Nieznany błąd",
                            successMessage = null
                        )
                    }
                }
                is Result.Loading -> {
                    // Should not happen
                }
            }
        }
    }

    fun resetForm() {
        Timber.d("Resetting form")
        _state.value = ReceivePalletState()
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun clearSuccess() {
        _state.update { it.copy(successMessage = null) }
    }
}
