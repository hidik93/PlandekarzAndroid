package com.warehouse.mobile.data.repository

import com.warehouse.mobile.data.mapper.toDomain
import com.warehouse.mobile.data.remote.api.ShipmentApiService
import com.warehouse.mobile.data.remote.dto.ConfirmShipmentRequestDto
import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import timber.log.Timber
import javax.inject.Inject

class ShipmentRepositoryImpl @Inject constructor(
    private val apiService: ShipmentApiService
) : ShipmentRepository {

    override suspend fun getShipment(shipmentCode: String): Result<Shipment> {
        return try {
            Timber.d("Fetching shipment: $shipmentCode")
            val response = apiService.getShipment(shipmentCode)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Timber.d("Shipment fetched successfully: ${body.shipmentCode}, allReceived: ${body.allReceived}")
                    Result.Success(body.toDomain())
                } else {
                    Timber.e("Response body is null")
                    Result.Error("Empty response from server")
                }
            } else {
                val errorMessage = when (response.code()) {
                    404 -> "Shipment not found"
                    401 -> "Unauthorized"
                    403 -> "Forbidden"
                    500 -> "Server error"
                    else -> "Error: ${response.code()}"
                }
                Timber.e("API error: ${response.code()} - ${response.message()}")
                Result.Error(errorMessage)
            }
        } catch (e: Exception) {
            Timber.e(e, "Exception while fetching shipment")
            Result.Error(e.message ?: "Network error")
        }
    }

    override suspend fun confirmShipment(
        shipmentCode: String,
        scannedPallets: List<String>,
        transportNumber: String
    ): Result<Boolean> {
        return try {
            Timber.d("Confirming shipment: $shipmentCode with ${scannedPallets.size} pallets")
            val request = ConfirmShipmentRequestDto(
                shipmentCode = shipmentCode,
                scannedPallets = scannedPallets,
                transportNumber = transportNumber
            )

            val response = apiService.confirmShipment(request)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success) {
                    Timber.d("Shipment confirmed successfully")
                    Result.Success(true)
                } else {
                    Timber.e("Confirmation failed: ${body?.message}")
                    Result.Error(body?.message ?: "Confirmation failed")
                }
            } else {
                val errorMessage = when (response.code()) {
                    400 -> "Invalid request"
                    404 -> "Shipment not found"
                    401 -> "Unauthorized"
                    500 -> "Server error"
                    else -> "Error: ${response.code()}"
                }
                Timber.e("API error: ${response.code()} - ${response.message()}")
                Result.Error(errorMessage)
            }
        } catch (e: Exception) {
            Timber.e(e, "Exception while confirming shipment")
            Result.Error(e.message ?: "Network error")
        }
    }
}
