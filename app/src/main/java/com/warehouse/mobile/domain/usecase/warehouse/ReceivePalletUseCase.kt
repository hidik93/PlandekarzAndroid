package com.warehouse.mobile.domain.usecase.warehouse

import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.repository.WarehouseRepository
import java.util.UUID
import javax.inject.Inject

class ReceivePalletUseCase @Inject constructor(
    private val warehouseRepository: WarehouseRepository
) {
    suspend operator fun invoke(palletCode: String, rackCode: String): Result<String> {
        if (palletCode.isBlank()) {
            return Result.Error(
                com.warehouse.mobile.domain.model.AppException.ValidationException(
                    message = "Kod palety nie może być pusty",
                    errors = mapOf("palletCode" to "Wymagane")
                )
            )
        }

        if (rackCode.isBlank()) {
            return Result.Error(
                com.warehouse.mobile.domain.model.AppException.ValidationException(
                    message = "Kod regału nie może być pusty",
                    errors = mapOf("rackCode" to "Wymagane")
                )
            )
        }

        val requestId = UUID.randomUUID().toString()
        return warehouseRepository.receivePallet(requestId, palletCode, rackCode)
    }
}
