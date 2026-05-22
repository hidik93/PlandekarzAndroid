package com.warehouse.mobile.domain.repository

import com.warehouse.mobile.domain.model.Result

interface WarehouseRepository {
    suspend fun receivePallet(palletCode: String, locationCode: String): Result<Unit>
    
    suspend fun sendShipment(shipmentCode: String, palletCodes: List<String>): Result<Unit>
}
