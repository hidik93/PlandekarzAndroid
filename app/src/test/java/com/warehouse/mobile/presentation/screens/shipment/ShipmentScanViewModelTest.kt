package com.warehouse.mobile.presentation.screens.shipment

import app.cash.turbine.test
import com.warehouse.mobile.data.scanner.DataWedgeManager
import com.warehouse.mobile.data.scanner.ScanResult
import com.warehouse.mobile.domain.model.Pallet
import com.warehouse.mobile.domain.model.Shipment
import com.warehouse.mobile.domain.usecase.shipment.ConfirmShipmentUseCase
import com.warehouse.mobile.domain.usecase.shipment.GetShipmentUseCase
import com.warehouse.mobile.util.FeedbackManager
import com.warehouse.mobile.util.Result
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShipmentScanViewModelTest {

    private lateinit var getShipmentUseCase: GetShipmentUseCase
    private lateinit var confirmShipmentUseCase: ConfirmShipmentUseCase
    private lateinit var dataWedgeManager: DataWedgeManager
    private lateinit var feedbackManager: FeedbackManager
    private lateinit var viewModel: ShipmentScanViewModel

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        getShipmentUseCase = mockk()
        confirmShipmentUseCase = mockk()
        dataWedgeManager = mockk()
        feedbackManager = mockk(relaxed = true)

        every { dataWedgeManager.observeScans() } returns flowOf()

        viewModel = ShipmentScanViewModel(
            getShipmentUseCase,
            confirmShipmentUseCase,
            dataWedgeManager,
            feedbackManager
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should be Initial`() = runTest {
        viewModel.state.test {
            assertEquals(ShipmentScanUiState.Initial, awaitItem())
        }
    }

    @Test
    fun `loadShipment should emit LoadingShipment then Scanning when successful`() = runTest {
        val shipmentCode = "SH123"
        val shipment = Shipment(
            shipmentCode = shipmentCode,
            allReceived = true,
            pallets = listOf(
                Pallet(id = "P1", barcode = "PALLET001"),
                Pallet(id = "P2", barcode = "PALLET002")
            )
        )

        coEvery { getShipmentUseCase(shipmentCode) } returns Result.Success(shipment)

        viewModel.state.test {
            assertEquals(ShipmentScanUiState.Initial, awaitItem())

            viewModel.loadShipment(shipmentCode)

            assertEquals(ShipmentScanUiState.LoadingShipment, awaitItem())

            val scanningState = awaitItem()
            assertTrue(scanningState is ShipmentScanUiState.Scanning)
            assertEquals(shipmentCode, (scanningState as ShipmentScanUiState.Scanning).scanState.shipment.shipmentCode)
        }
    }

    @Test
    fun `loadShipment should emit ShipmentNotReady when allReceived is false`() = runTest {
        val shipmentCode = "SH123"
        val shipment = Shipment(
            shipmentCode = shipmentCode,
            allReceived = false,
            pallets = emptyList(),
            missingPallets = listOf("PALLET003", "PALLET004")
        )

        coEvery { getShipmentUseCase(shipmentCode) } returns Result.Success(shipment)

        viewModel.state.test {
            assertEquals(ShipmentScanUiState.Initial, awaitItem())

            viewModel.loadShipment(shipmentCode)

            assertEquals(ShipmentScanUiState.LoadingShipment, awaitItem())

            val notReadyState = awaitItem()
            assertTrue(notReadyState is ShipmentScanUiState.ShipmentNotReady)
            assertEquals(2, (notReadyState as ShipmentScanUiState.ShipmentNotReady).missingPallets.size)
        }
    }

    @Test
    fun `loadShipment should emit Error when use case returns error`() = runTest {
        val shipmentCode = "SH123"
        val errorMessage = "Network error"

        coEvery { getShipmentUseCase(shipmentCode) } returns Result.Error(errorMessage)

        viewModel.state.test {
            assertEquals(ShipmentScanUiState.Initial, awaitItem())

            viewModel.loadShipment(shipmentCode)

            assertEquals(ShipmentScanUiState.LoadingShipment, awaitItem())

            val errorState = awaitItem()
            assertTrue(errorState is ShipmentScanUiState.Error)
            assertEquals(errorMessage, (errorState as ShipmentScanUiState.Error).message)
        }
    }

}
