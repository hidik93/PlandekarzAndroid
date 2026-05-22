package com.warehouse.mobile.data.remote.interceptor

import com.warehouse.mobile.data.local.preferences.TokenManager
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val tokenManager: TokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        
        val isAuthEndpoint = originalRequest.url.encodedPath.contains("/auth/login") ||
                originalRequest.url.encodedPath.contains("/auth/refresh")
        
        if (isAuthEndpoint) {
            return chain.proceed(originalRequest)
        }
        
        val accessToken = runBlocking {
            tokenManager.getAccessToken()
        }
        
        val newRequest = if (accessToken != null) {
            originalRequest.newBuilder()
                .header("Authorization", "Bearer $accessToken")
                .build()
        } else {
            originalRequest
        }
        
        return chain.proceed(newRequest)
    }
}
