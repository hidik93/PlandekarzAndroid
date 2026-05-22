package com.warehouse.mobile.data.remote.api.dto.response

import com.google.gson.annotations.SerializedName

data class UserResponse(
    @SerializedName("id")
    val id: Long,
    
    @SerializedName("username")
    val username: String,
    
    @SerializedName("fullName")
    val fullName: String,
    
    @SerializedName("email")
    val email: String?,
    
    @SerializedName("roles")
    val roles: List<String>,
    
    @SerializedName("lastLogin")
    val lastLogin: String?
)
