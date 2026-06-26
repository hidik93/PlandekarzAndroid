package com.warehouse.mobile.domain.repository

import com.warehouse.mobile.domain.model.PalletValidation
import com.warehouse.mobile.domain.model.Result

interface WarehouseRepository {
    suspend fun validatePallet(palletCode: String): Result<PalletValidation>
    
    suspend fun receivePallet(requestId: String, palletCode: String, rackCode: String): Result<String>
    
    suspend fun movePallet(requestId: String, palletCode: String, newLocationCode: String): Result<String>
    
    suspend fun sendShipment(shipmentCode: String, palletCodes: List<String>): Result<Unit>
}
