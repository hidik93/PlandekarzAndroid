package com.warehouse.mobile.data.remote.api.dto.response

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    @SerializedName("accessToken")
    val accessToken: String,
    
    @SerializedName("refreshToken")
    val refreshToken: String,
    
    @SerializedName("expiresIn")
    val expiresIn: Long,
    
    @SerializedName("tokenType")
    val tokenType: String,
    
    @SerializedName("user")
    val user: UserResponse
)
