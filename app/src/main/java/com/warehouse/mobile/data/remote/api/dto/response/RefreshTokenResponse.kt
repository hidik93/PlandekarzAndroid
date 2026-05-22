package com.warehouse.mobile.data.remote.api.dto.response

import com.google.gson.annotations.SerializedName

data class RefreshTokenResponse(
    @SerializedName("accessToken")
    val accessToken: String,
    
    @SerializedName("expiresIn")
    val expiresIn: Long,
    
    @SerializedName("tokenType")
    val tokenType: String
)
