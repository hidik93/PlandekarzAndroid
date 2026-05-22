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

    override suspend fun receivePallet(palletCode: String, locationCode: String): Result<Unit> {
        return try {
            val request = ReceivePalletRequest(
                palletCode = palletCode,
                locationCode = locationCode,
                scannedAt = Instant.now().toString()
            )
            
            val response = warehouseApi.receivePallet(request)

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    Timber.d("Pallet received successfully: $palletCode")
                    Result.Success(Unit)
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
                        message = "Failed to receive pallet"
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
                    message = "Failed to receive pallet",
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
