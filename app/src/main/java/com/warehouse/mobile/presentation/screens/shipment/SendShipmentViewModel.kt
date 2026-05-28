package com.warehouse.mobile.presentation.screens.shipment

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.warehouse.mobile.data.scanner.DataWedgeManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SendShipmentViewModel @Inject constructor(
    private val dataWedgeManager: DataWedgeManager
) : ViewModel() {

    private val _shipmentCodeScans = MutableSharedFlow<String>(replay = 0, extraBufferCapacity = 1)
    val shipmentCodeScans: SharedFlow<String> = _shipmentCodeScans.asSharedFlow()

    init {
        Timber.d("SendShipmentViewModel created")
        observeScans()
    }

    private fun observeScans() {
        viewModelScope.launch {
            Timber.d("Starting to observe scans in SendShipmentViewModel...")
            dataWedgeManager.observeScans().collect { scanResult ->
                Timber.d("SendShipmentViewModel received scan: ${scanResult.data}")
                _shipmentCodeScans.emit(scanResult.data)
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        Timber.d("SendShipmentViewModel cleared")
    }
}
