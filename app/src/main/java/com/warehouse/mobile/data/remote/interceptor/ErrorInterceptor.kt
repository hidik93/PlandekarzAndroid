package com.warehouse.mobile.data.remote.interceptor

import com.google.gson.Gson
import com.warehouse.mobile.data.local.preferences.TokenManager
import com.warehouse.mobile.data.remote.api.dto.response.ErrorResponse
import com.warehouse.mobile.domain.manager.AuthStateManager
import okhttp3.Interceptor
import okhttp3.Response
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ErrorInterceptor @Inject constructor(
    private val gson: Gson,
    private val tokenManager: TokenManager,
    private val authStateManager: AuthStateManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        
        return try {
            val response = chain.proceed(request)
            
            // Just log errors, don't throw exceptions
            // Let the repository handle error responses
            if (!response.isSuccessful) {
                logErrorResponse(response)
            }
            
            response
        } catch (e: IOException) {
            Timber.e(e, "Network error occurred")
            throw e // Re-throw IOException as it's expected by OkHttp
        }
    }

    private fun logErrorResponse(response: Response) {
        // Use source().peek() to read without consuming the body
        val errorBody = try {
            response.peekBody(Long.MAX_VALUE).string()
        } catch (e: Exception) {
            null
        }
        
        when (response.code) {
            401 -> {
                val errorResponse = parseErrorResponse(errorBody)
                Timber.e("Authentication failed: ${errorResponse?.message ?: "Unknown error"}")

                runBlocking {
                    Timber.w("401 received, clearing tokens and notifying session expired")
                    tokenManager.clearAuthData()
                    authStateManager.notifySessionExpired()
                }
            }
            403 -> {
                val errorResponse = parseErrorResponse(errorBody)
                Timber.e("Access denied: ${errorResponse?.message ?: "Unknown error"}")
            }
            422 -> {
                val errorResponse = parseErrorResponse(errorBody)
                Timber.e("Validation failed: ${errorResponse?.message ?: "Unknown error"}")
            }
            in 500..599 -> {
                val errorResponse = parseErrorResponse(errorBody)
                Timber.e("Server error (${response.code}): ${errorResponse?.message ?: "Unknown error"}")
            }
            else -> {
                val errorResponse = parseErrorResponse(errorBody)
                Timber.e("HTTP error (${response.code}): ${errorResponse?.message ?: "Unknown error"}")
            }
        }
    }

    private fun parseErrorResponse(errorBody: String?): ErrorResponse? {
        return try {
            if (errorBody != null) {
                gson.fromJson(errorBody, ErrorResponse::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to parse error response")
            null
        }
    }
}
