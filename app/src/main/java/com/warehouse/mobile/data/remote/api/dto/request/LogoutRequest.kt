package com.warehouse.mobile.data.remote.api.dto.request

import com.google.gson.annotations.SerializedName

data class LogoutRequest(
    @SerializedName("refreshToken")
    val refreshToken: String
)
