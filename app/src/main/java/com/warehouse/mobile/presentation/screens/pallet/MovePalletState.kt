package com.warehouse.mobile.presentation.screens.pallet

data class MovePalletState(
    val palletCode: String = "",
    val newLocationCode: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val isWaitingForPalletScan: Boolean = true,
    val isWaitingForLocationScan: Boolean = false
) {
    val canSubmit: Boolean
        get() = palletCode.isNotBlank() && newLocationCode.isNotBlank() && !isLoading
}
