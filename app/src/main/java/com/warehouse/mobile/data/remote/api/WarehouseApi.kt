package com.warehouse.mobile.data.remote.api

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface WarehouseApi {
    
    @POST("api/mobile/v1/warehouse/pallet/receive")
    suspend fun receivePallet(@Body request: ReceivePalletRequest): Response<WarehouseOperationResponse>
    
    @POST("api/mobile/v1/warehouse/shipment/send")
    suspend fun sendShipment(@Body request: SendShipmentRequest): Response<WarehouseOperationResponse>
}

data class ReceivePalletRequest(
    @SerializedName("palletCode")
    val palletCode: String,
    
    @SerializedName("locationCode")
    val locationCode: String,
    
    @SerializedName("scannedAt")
    val scannedAt: String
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
