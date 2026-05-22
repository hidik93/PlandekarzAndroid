package com.warehouse.mobile.data.remote.api

import com.warehouse.mobile.data.remote.api.dto.request.LoginRequest
import com.warehouse.mobile.data.remote.api.dto.request.LogoutRequest
import com.warehouse.mobile.data.remote.api.dto.request.RefreshTokenRequest
import com.warehouse.mobile.data.remote.api.dto.response.LoginResponse
import com.warehouse.mobile.data.remote.api.dto.response.RefreshTokenResponse
import com.warehouse.mobile.data.remote.api.dto.response.UserResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApi {
    
    @POST("api/mobile/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>
    
    @POST("api/mobile/v1/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshTokenResponse>
    
    @POST("api/mobile/v1/auth/logout")
    suspend fun logout(@Body request: LogoutRequest): Response<Unit>
    
    @GET("api/mobile/v1/auth/me")
    suspend fun getCurrentUser(): Response<UserResponse>
}
