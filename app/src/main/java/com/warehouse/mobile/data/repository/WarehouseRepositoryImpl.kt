package com.warehouse.mobile.data.repository

import com.google.gson.Gson
import com.warehouse.mobile.data.remote.api.MovePalletRequest
import com.warehouse.mobile.data.remote.api.ReceivePalletRequest
import com.warehouse.mobile.data.remote.api.SendShipmentRequest
import com.warehouse.mobile.data.remote.api.ShipmentItem
import com.warehouse.mobile.data.remote.api.ValidatePalletRequest
import com.warehouse.mobile.data.remote.api.WarehouseApi
import com.warehouse.mobile.data.remote.api.WarehouseOperationResponse
import com.warehouse.mobile.domain.model.AppException
import com.warehouse.mobile.domain.model.PalletValidation
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.repository.WarehouseRepository
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WarehouseRepositoryImpl @Inject constructor(
    private val warehouseApi: WarehouseApi,
    private val gson: Gson
) : WarehouseRepository {

    override suspend fun validatePallet(palletCode: String): Result<PalletValidation> {
        return try {
            val request = ValidatePalletRequest(palletCode = palletCode)
            
            Timber.d("Sending validate pallet request: $request")
            val response = warehouseApi.validatePallet(request)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                Timber.d("Pallet validation response: $body")
                Result.Success(
                    PalletValidation(
                        canReceive = body.canReceive,
                        message = body.message,
                        calculatedWeight = body.calculatedWeight,
                        minWeight = body.minWeight,
                        maxWeight = body.maxWeight
                    )
                )
            } else {
                val errorMessage = try {
                    val errorBody = response.errorBody()?.string()
                    Timber.e("Error response body: $errorBody")
                    
                    if (errorBody != null) {
                        val errorResponse = gson.fromJson(errorBody, WarehouseOperationResponse::class.java)
                        errorResponse?.message
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to parse error body")
                    null
                }
                
                val finalMessage = errorMessage ?: when (response.code()) {
                    400 -> "Nieprawidłowe dane wejściowe"
                    401 -> "Sesja wygasła. Zaloguj się ponownie"
                    403 -> "Brak uprawnień do wykonania tej operacji"
                    404 -> "Paleta nie została znaleziona"
                    500 -> "Błąd serwera. Spróbuj ponownie później"
                    else -> "Nie udało się zwalidować palety (kod: ${response.code()})"
                }
                
                Timber.e("Pallet validation failed with code: ${response.code()}, message: $finalMessage")
                Result.Error(
                    AppException.ServerException(
                        code = response.code(),
                        message = finalMessage
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Pallet validation failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Pallet validation failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Nieoczekiwany błąd podczas walidacji palety",
                    cause = e
                )
            )
        }
    }

    override suspend fun receivePallet(requestId: String, palletCode: String, rackCode: String): Result<String> {
        return try {
            val request = ReceivePalletRequest(
                requestId = requestId,
                palletCode = palletCode,
                rackCode = rackCode
            )
            
            Timber.d("Sending receive pallet request: $request")
            val response = warehouseApi.receivePallet(request)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Timber.d("Pallet received successfully: $palletCode on rack: $rackCode")
                    Result.Success(body.message)
                } else {
                    Timber.e("Pallet receive failed: ${body.message}")
                    Result.Error(
                        AppException.ServerException(
                            code = response.code(),
                            message = body.message
                        )
                    )
                }
            } else {
                // Spróbuj sparsować błąd z response body
                val errorMessage = try {
                    val errorBody = response.errorBody()?.string()
                    Timber.e("Error response body: $errorBody")
                    
                    // Spróbuj sparsować jako JSON z message
                    if (errorBody != null) {
                        val errorResponse = gson.fromJson(errorBody, WarehouseOperationResponse::class.java)
                        errorResponse?.message
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to parse error body")
                    null
                }
                
                val finalMessage = errorMessage ?: when (response.code()) {
                    400 -> "Nieprawidłowe dane wejściowe"
                    401 -> "Sesja wygasła. Zaloguj się ponownie"
                    403 -> "Brak uprawnień do wykonania tej operacji"
                    404 -> "Paleta lub regał nie został znaleziony"
                    409 -> "Paleta jest już przypisana do innego regału"
                    500 -> "Błąd serwera. Spróbuj ponownie później"
                    else -> "Nie udało się przyjąć palety (kod: ${response.code()})"
                }
                
                Timber.e("Pallet receive failed with code: ${response.code()}, message: $finalMessage")
                Result.Error(
                    AppException.ServerException(
                        code = response.code(),
                        message = finalMessage
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Pallet receive failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Pallet receive failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Nieoczekiwany błąd podczas przyjmowania palety",
                    cause = e
                )
            )
        }
    }

    override suspend fun movePallet(requestId: String, palletCode: String, newLocationCode: String): Result<String> {
        return try {
            val request = MovePalletRequest(
                requestId = requestId,
                palletCode = palletCode,
                newLocationCode = newLocationCode
            )
            
            Timber.d("Sending move pallet request: $request")
            val response = warehouseApi.movePallet(request)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Timber.d("Pallet moved successfully: $palletCode to location: $newLocationCode")
                    Result.Success(body.message)
                } else {
                    Timber.e("Pallet move failed: ${body.message}")
                    Result.Error(
                        AppException.ServerException(
                            code = response.code(),
                            message = body.message
                        )
                    )
                }
            } else {
                val errorMessage = try {
                    val errorBody = response.errorBody()?.string()
                    Timber.e("Error response body: $errorBody")
                    
                    if (errorBody != null) {
                        val errorResponse = gson.fromJson(errorBody, WarehouseOperationResponse::class.java)
                        errorResponse?.message
                    } else {
                        null
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to parse error body")
                    null
                }
                
                val finalMessage = errorMessage ?: when (response.code()) {
                    400 -> "Nieprawidłowe dane wejściowe"
                    401 -> "Sesja wygasła. Zaloguj się ponownie"
                    403 -> "Brak uprawnień do wykonania tej operacji"
                    404 -> "Paleta lub lokalizacja nie została znaleziona"
                    409 -> "Nie można przenieść palety - konflikt"
                    500 -> "Błąd serwera. Spróbuj ponownie później"
                    else -> "Nie udało się przenieść palety (kod: ${response.code()})"
                }
                
                Timber.e("Pallet move failed with code: ${response.code()}, message: $finalMessage")
                Result.Error(
                    AppException.ServerException(
                        code = response.code(),
                        message = finalMessage
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Pallet move failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Pallet move failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Nieoczekiwany błąd podczas przenoszenia palety",
                    cause = e
                )
            )
        }
    }

    override suspend fun sendShipment(shipmentCode: String, palletCodes: List<String>): Result<Unit> {
        return try {
            val items = palletCodes.map { palletCode ->
                ShipmentItem(palletCode = palletCode, quantity = 1)
            }
            
            val request = SendShipmentRequest(
                shipmentCode = shipmentCode,
                items = items,
                scannedAt = Instant.now().toString()
            )
            
            val response = warehouseApi.sendShipment(request)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Timber.d("Shipment sent successfully: $shipmentCode")
                    Result.Success(Unit)
                } else {
                    Timber.e("Shipment send failed: ${body.message}")
                    Result.Error(
                        AppException.ServerException(
                            code = response.code(),
                            message = body.message
                        )
                    )
                }
            } else {
                Timber.e("Shipment send failed with code: ${response.code()}")
                Result.Error(
                    AppException.ServerException(
                        code = response.code(),
                        message = "Failed to send shipment"
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Shipment send failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Shipment send failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Failed to send shipment",
                    cause = e
                )
            )
        }
    }
}
