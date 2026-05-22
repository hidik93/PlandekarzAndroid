package com.warehouse.mobile.data.repository

import com.warehouse.mobile.data.remote.api.ReceivePalletRequest
import com.warehouse.mobile.data.remote.api.SendShipmentRequest
import com.warehouse.mobile.data.remote.api.ShipmentItem
import com.warehouse.mobile.data.remote.api.WarehouseApi
import com.warehouse.mobile.domain.model.AppException
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.repository.WarehouseRepository
import timber.log.Timber
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WarehouseRepositoryImpl @Inject constructor(
    private val warehouseApi: WarehouseApi
) : WarehouseRepository {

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
                Timber.e("Pallet receive failed with code: ${response.code()}")
                Result.Error(
                    AppException.ServerException(
                        code = response.code(),
                        message = "Nie udało się przyjąć palety"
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
