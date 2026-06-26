package com.warehouse.mobile.presentation.screens.pallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.scanner.DataWedgeManager
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.usecase.warehouse.ReceivePalletUseCase
import com.warehouse.mobile.domain.usecase.warehouse.ValidatePalletUseCase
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
    private val validatePalletUseCase: ValidatePalletUseCase,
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
        val currentState = _state.value
        
        when {
            currentState.isWaitingForPalletScan -> {
                Timber.d("Pallet code scanned: $scannedData, validating...")
                validatePallet(scannedData)
            }
            currentState.isWaitingForRackScan -> {
                Timber.d("Setting rack code: $scannedData")
                _state.update {
                    it.copy(
                        rackCode = scannedData,
                        isWaitingForRackScan = false,
                        error = null
                    )
                }
            }
            else -> {
                Timber.w("Scan received but not waiting for any scan")
            }
        }
    }
    
    private fun validatePallet(palletCode: String) {
        viewModelScope.launch {
            _state.update { it.copy(isValidating = true, error = null) }
            
            when (val result = validatePalletUseCase(palletCode)) {
                is Result.Success -> {
                    Timber.d("Pallet validation successful: ${result.data}")
                    
                    if (result.data.canReceive) {
                        _state.update {
                            it.copy(
                                isValidating = false,
                                validationDialogData = ValidationDialogData(
                                    palletCode = palletCode,
                                    validation = result.data
                                )
                            )
                        }
                    } else {
                        Timber.w("Pallet cannot be received: ${result.data.message}")
                        _state.update {
                            it.copy(
                                isValidating = false,
                                palletCode = "",
                                validationDialogData = ValidationDialogData(
                                    palletCode = palletCode,
                                    validation = result.data
                                )
                            )
                        }
                    }
                }
                is Result.Error -> {
                    Timber.e("Pallet validation failed: ${result.exception.message}")
                    authErrorHandler.handleError(result.exception)
                    _state.update {
                        it.copy(
                            isValidating = false,
                            palletCode = "",
                            error = result.exception.message ?: "Nieznany błąd podczas walidacji"
                        )
                    }
                }
                is Result.Loading -> {
                    // Should not happen
                }
            }
        }
    }

    fun onPalletCodeChange(code: String) {
        _state.update { it.copy(palletCode = code, error = null) }
        
        // Waliduj paletę gdy kod zostanie wprowadzony (np. przez Enter lub utratę focusu)
        if (code.isNotBlank() && _state.value.isWaitingForPalletScan) {
            Timber.d("Pallet code entered manually: $code, validating...")
            validatePallet(code)
        }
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
    
    fun onAcceptValidation() {
        val dialogData = _state.value.validationDialogData
        if (dialogData != null) {
            Timber.d("Validation accepted for pallet: ${dialogData.palletCode}")
            _state.update {
                it.copy(
                    palletCode = dialogData.palletCode,
                    isWaitingForPalletScan = false,
                    isWaitingForRackScan = true,
                    validationDialogData = null
                )
            }
        }
    }
    
    fun onRejectValidation() {
        Timber.d("Validation rejected")
        _state.update {
            it.copy(
                palletCode = "",
                validationDialogData = null,
                isWaitingForPalletScan = true,
                isWaitingForRackScan = false
            )
        }
    }
    
    fun dismissValidationDialog() {
        _state.update { it.copy(validationDialogData = null) }
    }
}
