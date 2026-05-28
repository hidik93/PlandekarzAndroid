package com.warehouse.mobile.data.mapper

import com.warehouse.mobile.data.remote.dto.PalletDto
import com.warehouse.mobile.data.remote.dto.ShipmentResponseDto
import com.warehouse.mobile.domain.model.Pallet
import com.warehouse.mobile.domain.model.Shipment

fun ShipmentResponseDto.toDomain(): Shipment {
    return Shipment(
        shipmentCode = shipmentCode,
        allReceived = allReceived,
        pallets = pallets?.map { it.toDomain() } ?: emptyList(),
        missingPallets = missingPallets ?: emptyList()
    )
}

fun PalletDto.toDomain(): Pallet {
    return Pallet(
        id = id,
        barcode = barcode,
        isScanned = false
    )
}
