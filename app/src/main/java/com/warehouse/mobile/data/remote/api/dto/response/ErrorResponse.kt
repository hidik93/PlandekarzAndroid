package com.warehouse.mobile.data.remote.api.dto.response

import com.google.gson.annotations.SerializedName

data class ErrorResponse(
    @SerializedName("error")
    val error: String,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("details")
    val details: Map<String, String>? = null,
    
    @SerializedName("timestamp")
    val timestamp: String? = null
)
