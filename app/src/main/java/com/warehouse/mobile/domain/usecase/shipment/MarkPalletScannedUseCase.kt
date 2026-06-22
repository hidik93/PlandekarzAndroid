package com.warehouse.mobile.domain.usecase.shipment

import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import javax.inject.Inject

class MarkPalletScannedUseCase @Inject constructor(
    private val repository: ShipmentRepository
) {
    suspend operator fun invoke(
        shipmentCode: String,
        palletBarcode: String
    ): Result<Boolean> {
        return repository.markPalletScanned(shipmentCode, palletBarcode)
    }
}
