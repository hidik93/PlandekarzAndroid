package com.warehouse.mobile.domain.usecase.shipment

import com.warehouse.mobile.domain.model.Pallet
import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.repository.ShipmentRepository
import com.warehouse.mobile.util.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetShipmentUseCaseTest {

    private lateinit var repository: ShipmentRepository
    private lateinit var useCase: GetShipmentUseCase

    @Before
    fun setup() {
        repository = mockk()
        useCase = GetShipmentUseCase(repository)
    }

    @Test
    fun `invoke should return success when repository returns success`() = runTest {
        val shipmentCode = "SH123"
        val expectedShipment = Shipment(
            shipmentCode = shipmentCode,
            allReceived = true,
            pallets = listOf(
                Pallet(id = "P1", barcode = "PALLET001"),
                Pallet(id = "P2", barcode = "PALLET002")
            )
        )

        coEvery { repository.getShipment(shipmentCode) } returns Result.Success(expectedShipment)

        val result = useCase(shipmentCode)

        assertTrue(result is Result.Success)
        assertEquals(expectedShipment, (result as Result.Success).data)
        coVerify(exactly = 1) { repository.getShipment(shipmentCode) }
    }

    @Test
    fun `invoke should return error when repository returns error`() = runTest {
        val shipmentCode = "SH123"
        val errorMessage = "Network error"

        coEvery { repository.getShipment(shipmentCode) } returns Result.Error(errorMessage)

        val result = useCase(shipmentCode)

        assertTrue(result is Result.Error)
        assertEquals(errorMessage, (result as Result.Error).message)
        coVerify(exactly = 1) { repository.getShipment(shipmentCode) }
    }
}
