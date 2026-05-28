package com.warehouse.mobile.domain.usecase.shipment

import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import javax.inject.Inject

class GetShipmentUseCase @Inject constructor(
    private val repository: ShipmentRepository
) {
    suspend operator fun invoke(shipmentCode: String): Result<Shipment> {
        return repository.getShipment(shipmentCode)
    }
}
