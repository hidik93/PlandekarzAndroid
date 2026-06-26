package com.warehouse.mobile.presentation.screens.pallet

import com.warehouse.mobile.domain.model.PalletValidation

data class ReceivePalletState(
    val palletCode: String = "",
    val rackCode: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null,
    val isWaitingForPalletScan: Boolean = true,
    val isWaitingForRackScan: Boolean = false,
    val validationDialogData: ValidationDialogData? = null,
    val isValidating: Boolean = false
) {
    val canSubmit: Boolean
        get() = palletCode.isNotBlank() && rackCode.isNotBlank() && !isLoading
}

data class ValidationDialogData(
    val palletCode: String,
    val validation: PalletValidation
)
