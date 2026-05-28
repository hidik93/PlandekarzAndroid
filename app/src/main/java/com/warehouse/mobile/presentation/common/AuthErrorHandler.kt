package com.warehouse.mobile.presentation.common

import com.warehouse.mobile.data.local.preferences.TokenManager
import com.warehouse.mobile.domain.manager.AuthStateManager
import com.warehouse.mobile.domain.model.AppException
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthErrorHandler @Inject constructor(
    private val authStateManager: AuthStateManager,
    private val tokenManager: TokenManager
) {
    suspend fun handleError(exception: AppException) {
        when (exception) {
            is AppException.ServerException -> {
                if (exception.code == 401) {
                    Timber.w("Session expired (401), clearing tokens and notifying")
                    tokenManager.clearAuthData()
                    authStateManager.notifySessionExpired()
                }
            }
            is AppException.UnauthorizedException -> {
                Timber.w("Unauthorized access, clearing tokens and notifying")
                tokenManager.clearAuthData()
                authStateManager.notifySessionExpired()
            }
            is AppException.AuthenticationException -> {
                Timber.w("Authentication failed, clearing tokens and notifying")
                tokenManager.clearAuthData()
                authStateManager.notifySessionExpired()
            }
            else -> {
                // Other errors don't trigger logout
            }
        }
    }
}
