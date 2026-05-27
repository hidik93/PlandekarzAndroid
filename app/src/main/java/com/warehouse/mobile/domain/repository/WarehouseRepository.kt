package com.warehouse.mobile.domain.repository

import com.warehouse.mobile.domain.model.Result

interface WarehouseRepository {
    suspend fun receivePallet(requestId: String, palletCode: String, rackCode: String): Result<String>
    
    suspend fun movePallet(requestId: String, palletCode: String, newLocationCode: String): Result<String>
    
    suspend fun sendShipment(shipmentCode: String, palletCodes: List<String>): Result<Unit>
}
