package com.warehouse.mobile.presentation.screens.pallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.scanner.DataWedgeManager
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.usecase.warehouse.MovePalletUseCase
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
class MovePalletViewModel @Inject constructor(
    private val movePalletUseCase: MovePalletUseCase,
    private val dataWedgeManager: DataWedgeManager,
    private val authErrorHandler: AuthErrorHandler
) : ViewModel() {

    private val _state = MutableStateFlow(MovePalletState())
    val state: StateFlow<MovePalletState> = _state.asStateFlow()

    init {
        Timber.d("MovePalletViewModel initialized")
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
        Timber.d("MovePalletViewModel cleared")
    }

    private fun handleScan(scannedData: String) {
        _state.update { currentState ->
            when {
                currentState.isWaitingForPalletScan -> {
                    Timber.d("Setting pallet code: $scannedData")
                    currentState.copy(
                        palletCode = scannedData,
                        isWaitingForPalletScan = false,
                        isWaitingForLocationScan = true,
                        error = null
                    )
                }
                currentState.isWaitingForLocationScan -> {
                    Timber.d("Setting location code: $scannedData")
                    currentState.copy(
                        newLocationCode = scannedData,
                        isWaitingForLocationScan = false,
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

    fun onLocationCodeChange(code: String) {
        _state.update { it.copy(newLocationCode = code, error = null) }
    }

    fun onSubmit() {
        val currentState = _state.value

        if (!currentState.canSubmit) {
            Timber.w("Cannot submit - validation failed")
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, successMessage = null) }

            Timber.d("Moving pallet: ${currentState.palletCode} to location: ${currentState.newLocationCode}")

            when (val result = movePalletUseCase(currentState.palletCode, currentState.newLocationCode)) {
                is Result.Success -> {
                    Timber.d("Pallet moved successfully: ${result.data}")
                    _state.update {
                        it.copy(
                            isLoading = false,
                            successMessage = result.data,
                            error = null
                        )
                    }
                    kotlinx.coroutines.delay(2000)
                    resetForm()
                }
                is Result.Error -> {
                    Timber.e("Failed to move pallet: ${result.exception.message}")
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
                }
            }
        }
    }

    fun resetForm() {
        Timber.d("Resetting form")
        _state.value = MovePalletState()
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun clearSuccess() {
        _state.update { it.copy(successMessage = null) }
    }
}
