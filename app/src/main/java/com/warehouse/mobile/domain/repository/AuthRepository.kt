package com.warehouse.mobile.domain.repository

import com.warehouse.mobile.domain.model.AuthToken
import com.warehouse.mobile.domain.model.LoginResult
import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.model.User

interface AuthRepository {
    suspend fun login(username: String, password: String): Result<LoginResult>
    
    suspend fun refreshToken(refreshToken: String): Result<AuthToken>
    
    suspend fun logout(refreshToken: String): Result<Unit>
    
    suspend fun getCurrentUser(): Result<User?>
    
    suspend fun isLoggedIn(): Boolean
    
    suspend fun saveAuthToken(token: AuthToken)
    
    suspend fun saveUser(user: User)
    
    suspend fun getAccessToken(): String?
    
    suspend fun getRefreshToken(): String?
    
    suspend fun clearAuthData()
}
