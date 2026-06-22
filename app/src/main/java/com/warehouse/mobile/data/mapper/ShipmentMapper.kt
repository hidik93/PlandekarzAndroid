package com.warehouse.mobile.data.mapper

import com.warehouse.mobile.data.remote.dto.PalletDto
import com.warehouse.mobile.data.remote.dto.ShipmentResponseDto
import com.warehouse.mobile.domain.model.Pallet
import com.warehouse.mobile.domain.model.Shipment

fun ShipmentResponseDto.toDomain(): Shipment {
    val receivedPallets = pallets?.map { 
        Pallet(
            id = it.id,
            barcode = it.barcode,
            isScanned = it.scannedForShipment,
            isReceived = true
        )
    } ?: emptyList()
    
    val notReceivedPallets = (missingPallets ?: emptyList()).map { barcode ->
        Pallet(
            id = barcode,
            barcode = barcode,
            isScanned = false,
            isReceived = false
        )
    }
    
    return Shipment(
        shipmentCode = shipmentCode,
        allReceived = allReceived,
        pallets = receivedPallets + notReceivedPallets,
        missingPallets = missingPallets ?: emptyList()
    )
}
