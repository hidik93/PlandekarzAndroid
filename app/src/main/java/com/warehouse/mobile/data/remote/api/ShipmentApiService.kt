package com.warehouse.mobile.data.remote.api

import com.warehouse.mobile.data.remote.dto.ConfirmShipmentRequestDto
import com.warehouse.mobile.data.remote.dto.ConfirmShipmentResponseDto
import com.warehouse.mobile.data.remote.dto.MarkPalletScannedRequestDto
import com.warehouse.mobile.data.remote.dto.MarkPalletScannedResponseDto
import com.warehouse.mobile.data.remote.dto.ShipmentResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ShipmentApiService {

    @GET("api/mobile/v1/warehouse/shipment/{shipmentId}")
    suspend fun getShipment(
        @Path("shipmentId") shipmentCode: String
    ): Response<ShipmentResponseDto>

    @POST("api/mobile/v1/warehouse/shipment/send-verified")
    suspend fun confirmShipment(
        @Body request: ConfirmShipmentRequestDto
    ): Response<ConfirmShipmentResponseDto>

    @POST("api/mobile/v1/warehouse/shipment/mark-pallet-scanned")
    suspend fun markPalletScanned(
        @Body request: MarkPalletScannedRequestDto
    ): Response<MarkPalletScannedResponseDto>
}
