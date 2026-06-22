package com.warehouse.mobile.presentation.screens.shipment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.scanner.DataWedgeManager
import com.warehouse.mobile.domain.model.Pallet
import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.model.ShipmentScanState
import com.warehouse.mobile.domain.usecase.shipment.ConfirmShipmentUseCase
import com.warehouse.mobile.domain.usecase.shipment.GetShipmentUseCase
import com.warehouse.mobile.domain.usecase.shipment.MarkPalletScannedUseCase
import com.warehouse.mobile.util.FeedbackManager
import com.warehouse.mobile.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

sealed class ShipmentScanUiState {
    data object Initial : ShipmentScanUiState()
    data object LoadingShipment : ShipmentScanUiState()
    data class Scanning(
        val scanState: ShipmentScanState,
        val lastScanResult: ScanResultType? = null
    ) : ShipmentScanUiState()
    data object Confirming : ShipmentScanUiState()
    data class Confirmed(val shipmentCode: String) : ShipmentScanUiState()
    data class Error(val message: String) : ShipmentScanUiState()
}

sealed class ScanResultType {
    data object Success : ScanResultType()
    data object Duplicate : ScanResultType()
    data object NotInShipment : ScanResultType()
    data object NotReceived : ScanResultType()
    data object Saving : ScanResultType()
    data class Error(val message: String) : ScanResultType()
}

@OptIn(FlowPreview::class)
@HiltViewModel
class ShipmentScanViewModel @Inject constructor(
    private val getShipmentUseCase: GetShipmentUseCase,
    private val confirmShipmentUseCase: ConfirmShipmentUseCase,
    private val markPalletScannedUseCase: MarkPalletScannedUseCase,
    private val dataWedgeManager: DataWedgeManager,
    private val feedbackManager: FeedbackManager
) : ViewModel() {

    private val _state = MutableStateFlow<ShipmentScanUiState>(ShipmentScanUiState.Initial)
    val state: StateFlow<ShipmentScanUiState> = _state.asStateFlow()

    private var currentShipment: Shipment? = null
    private val scannedBarcodes = mutableSetOf<String>()
    private val _transportNumber = MutableStateFlow("")
    val transportNumber: StateFlow<String> = _transportNumber.asStateFlow()

    init {
        observeScans()
    }

    fun onBarcodeScanned(barcode: String) {
        if (barcode.isBlank()) return
        Timber.d("Barcode scanned from UI: $barcode")
        handleScan(barcode)
    }

    private fun observeScans() {
        dataWedgeManager.observeScans()
            .debounce(300)
            .onEach { scanResult ->
                Timber.d("Scan received: ${scanResult.data}")
                handleScan(scanResult.data)
            }
            .launchIn(viewModelScope)
    }

    fun loadShipment(shipmentCode: String) {
        viewModelScope.launch {
            _state.value = ShipmentScanUiState.LoadingShipment

            when (val result = getShipmentUseCase(shipmentCode)) {
                is Result.Success -> {
                    val shipment = result.data
                    currentShipment = shipment

                    Timber.d("Shipment loaded: ${shipment.pallets.size} pallets")
                    shipment.pallets.forEach { pallet ->
                        Timber.d("  Pallet: ${pallet.barcode}, isReceived=${pallet.isReceived}, isScanned=${pallet.isScanned}")
                    }
                    scannedBarcodes.clear()
                    scannedBarcodes.addAll(
                        shipment.pallets.filter { it.isScanned }.map { it.barcode }
                    )
                    Timber.d("Already scanned pallets from backend: ${scannedBarcodes.size}")
                    _state.value = ShipmentScanUiState.Scanning(
                        scanState = ShipmentScanState(shipment)
                    )
                }
                is Result.Error -> {
                    Timber.e("Error loading shipment: ${result.message}")
                    _state.value = ShipmentScanUiState.Error(result.message)
                }
            }
        }
    }

    fun onTransportNumberChanged(value: String) {
        _transportNumber.value = value
    }

    private fun handleScan(barcode: String) {
        val currentState = _state.value
        if (currentState !is ShipmentScanUiState.Scanning) {
            Timber.w("Scan ignored - not in scanning state")
            return
        }

        val shipment = currentShipment ?: return
        val validBarcodes = shipment.pallets.map { it.barcode }
        val pallet = shipment.pallets.find { it.barcode == barcode }
        
        Timber.d("handleScan: barcode=$barcode, pallet found=${pallet != null}, isReceived=${pallet?.isReceived}, isScanned=${pallet?.isScanned}")

        viewModelScope.launch {
            when {
                barcode in scannedBarcodes -> {
                    Timber.d("Duplicate scan: $barcode")
                    feedbackManager.error()
                    _state.update {
                        ShipmentScanUiState.Scanning(
                            scanState = currentState.scanState,
                            lastScanResult = ScanResultType.Duplicate
                        )
                    }
                }
                pallet != null && !pallet.isReceived -> {
                    Timber.w("Pallet not received: $barcode")
                    feedbackManager.error()
                    _state.update {
                        ShipmentScanUiState.Scanning(
                            scanState = currentState.scanState,
                            lastScanResult = ScanResultType.NotReceived
                        )
                    }
                }
                barcode in validBarcodes -> {
                    Timber.d("Valid scan: $barcode - marking as scanned in backend")
                    
                    _state.update {
                        ShipmentScanUiState.Scanning(
                            scanState = currentState.scanState,
                            lastScanResult = ScanResultType.Saving
                        )
                    }

                    when (val result = markPalletScannedUseCase(shipment.shipmentCode, barcode)) {
                        is Result.Success -> {
                            Timber.d("Pallet marked as scanned in backend: $barcode")
                            scannedBarcodes.add(barcode)
                            feedbackManager.success()

                            val newScanState = ShipmentScanState(
                                shipment = shipment,
                                scannedBarcodes = scannedBarcodes.toSet()
                            )

                            _state.update {
                                ShipmentScanUiState.Scanning(
                                    scanState = newScanState,
                                    lastScanResult = ScanResultType.Success
                                )
                            }
                        }
                        is Result.Error -> {
                            Timber.e("Failed to mark pallet as scanned: ${result.message}")
                            feedbackManager.error()
                            _state.update {
                                ShipmentScanUiState.Scanning(
                                    scanState = currentState.scanState,
                                    lastScanResult = ScanResultType.Error(result.message)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Timber.w("Invalid scan - not in shipment: $barcode")
                    feedbackManager.error()
                    _state.update {
                        ShipmentScanUiState.Scanning(
                            scanState = currentState.scanState,
                            lastScanResult = ScanResultType.NotInShipment
                        )
                    }
                }
            }
        }
    }

    fun confirmShipment() {
        val currentState = _state.value
        if (currentState !is ShipmentScanUiState.Scanning) return

        val shipment = currentShipment ?: return

        val transportNumberValue = transportNumber.value.trim()
        if (transportNumberValue.isBlank()) {
            Timber.w("Cannot confirm - transport number is blank")
            return
        }

        if (!currentState.scanState.isComplete) {
            Timber.w("Cannot confirm - not all pallets scanned")
            return
        }

        viewModelScope.launch {
            _state.value = ShipmentScanUiState.Confirming

            when (val result = confirmShipmentUseCase(
                shipmentCode = shipment.shipmentCode,
                scannedPallets = scannedBarcodes.toList(),
                transportNumber = transportNumberValue
            )) {
                is Result.Success -> {
                    Timber.d("Shipment confirmed successfully")
                    feedbackManager.success()
                    _state.value = ShipmentScanUiState.Confirmed(shipment.shipmentCode)
                }
                is Result.Error -> {
                    Timber.e("Error confirming shipment: ${result.message}")
                    feedbackManager.error()
                    _state.value = ShipmentScanUiState.Error(result.message)
                }
            }
        }
    }

    fun resetToInitial() {
        currentShipment = null
        scannedBarcodes.clear()
        _state.value = ShipmentScanUiState.Initial
    }

    fun clearLastScanResult() {
        val currentState = _state.value
        if (currentState is ShipmentScanUiState.Scanning) {
            _state.update {
                ShipmentScanUiState.Scanning(
                    scanState = currentState.scanState,
                    lastScanResult = null
                )
            }
        }
    }
}
