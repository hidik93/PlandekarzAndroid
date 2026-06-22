package com.warehouse.mobile.domain.repository

import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.util.Result

interface ShipmentRepository {
    suspend fun getShipment(shipmentCode: String): Result<Shipment>
    suspend fun confirmShipment(
        shipmentCode: String,
        scannedPallets: List<String>,
        transportNumber: String
    ): Result<Boolean>
    suspend fun markPalletScanned(
        shipmentCode: String,
        palletBarcode: String
    ): Result<Boolean>
}
