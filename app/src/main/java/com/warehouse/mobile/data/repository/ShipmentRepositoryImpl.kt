package com.warehouse.mobile.data.repository

import com.google.gson.Gson
import com.warehouse.mobile.data.mapper.toDomain
import com.warehouse.mobile.data.remote.api.ShipmentApiService
import com.warehouse.mobile.data.remote.dto.ConfirmShipmentRequestDto
import com.warehouse.mobile.data.remote.dto.MarkPalletScannedRequestDto
import com.warehouse.mobile.data.remote.dto.ShipmentResponseDto
import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import timber.log.Timber
import javax.inject.Inject

class ShipmentRepositoryImpl @Inject constructor(
    private val apiService: ShipmentApiService,
    private val gson: Gson
) : ShipmentRepository {

    override suspend fun getShipment(shipmentCode: String): Result<Shipment> {
        return try {
            Timber.d("Fetching shipment: $shipmentCode")
            val response = apiService.getShipment(shipmentCode)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    if (body.success == false) {
                        Timber.e("Backend returned success=false: ${body.errorCode} - ${body.message}")
                        return Result.Error(body.message ?: "Błąd serwera")
                    }
                    Timber.d("Shipment fetched successfully: ${body.shipmentCode}, allReceived: ${body.allReceived}")
                    Result.Success(body.toDomain())
                } else {
                    Timber.e("Response body is null")
                    Result.Error("Empty response from server")
                }
            } else {
                val parsedError = parseShipmentError(response.errorBody()?.string())

                val errorMessage = when {
                    parsedError?.message != null -> parsedError.message
                    response.code() == 404 -> "Nie znaleziono wysyłki o podanym numerze"
                    response.code() == 409 -> "Wysyłka została już wysłana"
                    response.code() == 401 -> "Unauthorized"
                    response.code() == 403 -> "Forbidden"
                    response.code() == 500 -> "Server error"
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

    private fun parseShipmentError(rawJson: String?): ShipmentResponseDto? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            gson.fromJson(rawJson, ShipmentResponseDto::class.java)
        } catch (e: Exception) {
            Timber.w(e, "Failed to parse shipment error body")
            null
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

    override suspend fun markPalletScanned(
        shipmentCode: String,
        palletBarcode: String
    ): Result<Boolean> {
        return try {
            Timber.d("Marking pallet as scanned: $palletBarcode for shipment: $shipmentCode")
            val request = MarkPalletScannedRequestDto(
                shipmentCode = shipmentCode,
                palletBarcode = palletBarcode
            )

            val response = apiService.markPalletScanned(request)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.success) {
                    Timber.d("Pallet marked as scanned successfully")
                    Result.Success(true)
                } else {
                    Timber.e("Mark pallet scanned failed: ${body?.message}")
                    Result.Error(body?.message ?: "Failed to mark pallet as scanned")
                }
            } else {
                val errorMessage = when (response.code()) {
                    400 -> "Invalid request"
                    404 -> "Shipment or pallet not found"
                    401 -> "Unauthorized"
                    500 -> "Server error"
                    else -> "Error: ${response.code()}"
                }
                Timber.e("API error: ${response.code()} - ${response.message()}")
                Result.Error(errorMessage)
            }
        } catch (e: Exception) {
            Timber.e(e, "Exception while marking pallet as scanned")
            Result.Error(e.message ?: "Network error")
        }
    }
}
