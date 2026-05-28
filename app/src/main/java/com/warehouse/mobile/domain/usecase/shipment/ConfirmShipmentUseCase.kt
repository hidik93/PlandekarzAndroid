package com.warehouse.mobile.domain.usecase.shipment

import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import javax.inject.Inject

class ConfirmShipmentUseCase @Inject constructor(
    private val repository: ShipmentRepository
) {
    suspend operator fun invoke(
        shipmentCode: String,
        scannedPallets: List<String>,
        transportNumber: String
    ): Result<Boolean> {
        return repository.confirmShipment(shipmentCode, scannedPallets, transportNumber)
    }
}
