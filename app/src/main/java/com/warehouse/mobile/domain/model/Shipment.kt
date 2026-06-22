package com.warehouse.mobile.domain.model

data class Shipment(
    val shipmentCode: String,
    val allReceived: Boolean,
    val pallets: List<Pallet>,
    val missingPallets: List<String> = emptyList()
)

data class Pallet(
    val id: String,
    val barcode: String,
    val isScanned: Boolean = false,
    val isReceived: Boolean = true
)

data class ShipmentScanState(
    val shipment: Shipment,
    val scannedBarcodes: Set<String> = shipment.pallets.filter { it.isScanned }.map { it.barcode }.toSet()
) {
    val scannedCount: Int
        get() = scannedBarcodes.size

    val totalCount: Int
        get() = shipment.pallets.count { it.isReceived }

    val progress: Float
        get() = if (totalCount > 0) scannedCount.toFloat() / totalCount else 0f

    val isComplete: Boolean
        get() = scannedCount == totalCount && totalCount > 0

    val palletsWithScanStatus: List<Pallet>
        get() = shipment.pallets.map { pallet ->
            pallet.copy(isScanned = scannedBarcodes.contains(pallet.barcode))
        }
}
