package com.warehouse.mobile.data.remote.api

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface WarehouseApi {
    
    @POST("api/mobile/v1/warehouse/pallet/validate")
    suspend fun validatePallet(@Body request: ValidatePalletRequest): Response<ValidatePalletResponse>
    
    @POST("api/mobile/v1/warehouse/pallet/receive")
    suspend fun receivePallet(@Body request: ReceivePalletRequest): Response<WarehouseOperationResponse>
    
    @POST("api/mobile/v1/warehouse/pallet/move")
    suspend fun movePallet(@Body request: MovePalletRequest): Response<WarehouseOperationResponse>
    
    @POST("api/mobile/v1/warehouse/shipment/send")
    suspend fun sendShipment(@Body request: SendShipmentRequest): Response<WarehouseOperationResponse>
}

data class ValidatePalletRequest(
    @SerializedName("palletCode")
    val palletCode: String
)

data class ValidatePalletResponse(
    @SerializedName("canReceive")
    val canReceive: Boolean,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("calculatedWeight")
    val calculatedWeight: Double?,
    
    @SerializedName("minWeight")
    val minWeight: Double?,
    
    @SerializedName("maxWeight")
    val maxWeight: Double?
)

data class ReceivePalletRequest(
    @SerializedName("requestId")
    val requestId: String,
    
    @SerializedName("palletCode")
    val palletCode: String,
    
    @SerializedName("rackCode")
    val rackCode: String
)

data class MovePalletRequest(
    @SerializedName("requestId")
    val requestId: String,
    
    @SerializedName("palletCode")
    val palletCode: String,
    
    @SerializedName("newLocationCode")
    val newLocationCode: String
)

data class SendShipmentRequest(
    @SerializedName("shipmentCode")
    val shipmentCode: String,
    
    @SerializedName("items")
    val items: List<ShipmentItem>,
    
    @SerializedName("scannedAt")
    val scannedAt: String
)

data class ShipmentItem(
    @SerializedName("palletCode")
    val palletCode: String,
    
    @SerializedName("quantity")
    val quantity: Int
)

data class WarehouseOperationResponse(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String
)
