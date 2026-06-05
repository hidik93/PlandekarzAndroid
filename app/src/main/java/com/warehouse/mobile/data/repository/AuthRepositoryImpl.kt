package com.warehouse.mobile.data.repository

import com.warehouse.mobile.data.local.preferences.TokenManager
import com.warehouse.mobile.data.mapper.toAuthToken
import com.warehouse.mobile.data.mapper.toDomain
import com.warehouse.mobile.data.mapper.toUser
import com.warehouse.mobile.data.remote.api.AuthApi
import com.warehouse.mobile.data.remote.api.dto.request.LoginRequest
import com.warehouse.mobile.data.remote.api.dto.request.LogoutRequest
import com.warehouse.mobile.data.remote.api.dto.request.RefreshTokenRequest
import com.warehouse.mobile.domain.model.AppException
import com.warehouse.mobile.domain.model.AuthToken
import com.warehouse.mobile.domain.model.LoginResult
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.model.User
import com.warehouse.mobile.domain.repository.AuthRepository
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val tokenManager: TokenManager
) : AuthRepository {

    private val allowedRoles = setOf(
        "supervisor_magazynu",
        "magazynier_paczkowy"
    )

    override suspend fun login(username: String, password: String): Result<LoginResult> {
        return try {
            Timber.d("AuthRepository.login called - username: $username")
            val request = LoginRequest(username, password)
            Timber.d("Calling authApi.login with request: $request")
            Timber.d("About to make network call to API...")
            val response = authApi.login(request)
            Timber.d("Network call completed")
            Timber.d("AuthApi response received - code: ${response.code()}, isSuccessful: ${response.isSuccessful}")

            if (response.isSuccessful && response.body() != null) {
                val loginResponse = response.body()!!
                val authToken = loginResponse.toAuthToken()
                val user = loginResponse.toUser()

                if (!hasAnyAllowedRole(user.roles)) {
                    Timber.w("Login blocked due to missing required role. User roles: ${user.roles}")
                    tokenManager.clearAuthData()
                    return Result.Error(
                        AppException.UnauthorizedException(
                            message = "Brak przypisanej odpowiedniej roli do korzystania z aplikacji"
                        )
                    )
                }

                tokenManager.saveAuthToken(authToken)
                tokenManager.saveUser(user)

                Timber.d("Login successful for user: ${user.username}")
                Result.Success(LoginResult(authToken, user))
            } else {
                Timber.e("Login failed with code: ${response.code()}")
                Result.Error(
                    AppException.AuthenticationException(
                        message = "Login failed. Please check your credentials."
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Login failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Login failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "An unexpected error occurred during login",
                    cause = e
                )
            )
        }
    }

    private fun hasAnyAllowedRole(roles: List<String>): Boolean {
        return roles
            .asSequence()
            .map { it.trim().lowercase() }
            .any { it in allowedRoles }
    }

    override suspend fun refreshToken(refreshToken: String): Result<AuthToken> {
        return try {
            val request = RefreshTokenRequest(refreshToken)
            val response = authApi.refreshToken(request)

            if (response.isSuccessful && response.body() != null) {
                val refreshResponse = response.body()!!
                val authToken = refreshResponse.toAuthToken(refreshToken)

                tokenManager.saveAuthToken(authToken)

                Timber.d("Token refreshed successfully")
                Result.Success(authToken)
            } else {
                Timber.e("Token refresh failed with code: ${response.code()}")
                Result.Error(
                    AppException.AuthenticationException(
                        message = "Session expired. Please login again."
                    )
                )
            }
        } catch (e: AppException) {
            Timber.e(e, "Token refresh failed with AppException")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Token refresh failed with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Failed to refresh session",
                    cause = e
                )
            )
        }
    }

    override suspend fun logout(refreshToken: String): Result<Unit> {
        return try {
            val request = LogoutRequest(refreshToken)
            val response = authApi.logout(request)

            tokenManager.clearAuthData()

            if (response.isSuccessful) {
                Timber.d("Logout successful")
                Result.Success(Unit)
            } else {
                Timber.w("Logout request failed but local data cleared")
                Result.Success(Unit)
            }
        } catch (e: Exception) {
            Timber.e(e, "Logout failed but local data cleared")
            tokenManager.clearAuthData()
            Result.Success(Unit)
        }
    }

    override suspend fun getCurrentUser(): Result<User?> {
        return try {
            val cachedUser = tokenManager.getUser()
            if (cachedUser != null) {
                return Result.Success(cachedUser)
            }

            val response = authApi.getCurrentUser()

            if (response.isSuccessful && response.body() != null) {
                val user = response.body()!!.toDomain()
                tokenManager.saveUser(user)
                Result.Success(user)
            } else {
                Result.Success(null)
            }
        } catch (e: AppException) {
            Timber.e(e, "Failed to get current user")
            Result.Error(e)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get current user with unexpected exception")
            Result.Error(
                AppException.UnknownException(
                    message = "Failed to retrieve user information",
                    cause = e
                )
            )
        }
    }

    override suspend fun isLoggedIn(): Boolean {
        return tokenManager.getAccessToken() != null && !tokenManager.isTokenExpired()
    }

    override suspend fun saveAuthToken(token: AuthToken) {
        tokenManager.saveAuthToken(token)
    }

    override suspend fun saveUser(user: User) {
        tokenManager.saveUser(user)
    }

    override suspend fun getAccessToken(): String? {
        return tokenManager.getAccessToken()
    }

    override suspend fun getRefreshToken(): String? {
        return tokenManager.getRefreshToken()
    }

    override suspend fun clearAuthData() {
        tokenManager.clearAuthData()
    }
}
