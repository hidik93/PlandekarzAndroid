package com.warehouse.mobile.data.remote.dto

import com.google.gson.annotations.SerializedName

data class ShipmentResponseDto(
    @SerializedName("success")
    val success: Boolean? = null,
    @SerializedName("shipmentCode")
    val shipmentCode: String,
    @SerializedName("errorCode")
    val errorCode: String? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("allReceived")
    val allReceived: Boolean,
    @SerializedName("pallets")
    val pallets: List<PalletDto>? = null,
    @SerializedName("missingPallets")
    val missingPallets: List<String>? = null
)

data class PalletDto(
    @SerializedName("id")
    val id: String,
    @SerializedName("barcode")
    val barcode: String
)

data class ConfirmShipmentRequestDto(
    @SerializedName("shipmentCode")
    val shipmentCode: String,
    @SerializedName("scannedPallets")
    val scannedPallets: List<String>,
    @SerializedName("transportNumber")
    val transportNumber: String
)

data class ConfirmShipmentResponseDto(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String? = null
)
