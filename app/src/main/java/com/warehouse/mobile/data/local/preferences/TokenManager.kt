package com.warehouse.mobile.data.local.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.warehouse.mobile.domain.model.AuthToken
import com.warehouse.mobile.domain.model.User
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val encryptedPrefs: SharedPreferences by lazy {
        try {
            Timber.d("Initializing EncryptedSharedPreferences")
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            ).also {
                Timber.d("EncryptedSharedPreferences initialized successfully")
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to initialize EncryptedSharedPreferences, falling back to regular SharedPreferences")
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: Flow<Boolean> = _isLoggedIn.asStateFlow()
    
    init {
        try {
            Timber.d("TokenManager init - checking login state")
            _isLoggedIn.value = hasValidToken()
            Timber.d("TokenManager init complete - isLoggedIn: ${_isLoggedIn.value}")
        } catch (e: Exception) {
            Timber.e(e, "Error initializing TokenManager login state")
            _isLoggedIn.value = false
        }
    }

    fun saveAuthToken(token: AuthToken) {
        encryptedPrefs.edit().apply {
            putString(KEY_ACCESS_TOKEN, token.accessToken)
            putString(KEY_REFRESH_TOKEN, token.refreshToken)
            putLong(KEY_EXPIRES_IN, token.expiresIn)
            putString(KEY_TOKEN_TYPE, token.tokenType)
            putLong(KEY_TOKEN_SAVED_AT, System.currentTimeMillis())
            apply()
        }
        _isLoggedIn.value = true
    }

    fun getAccessToken(): String? {
        return encryptedPrefs.getString(KEY_ACCESS_TOKEN, null)
    }

    fun getRefreshToken(): String? {
        return encryptedPrefs.getString(KEY_REFRESH_TOKEN, null)
    }

    fun getAuthToken(): AuthToken? {
        val accessToken = getAccessToken() ?: return null
        val refreshToken = getRefreshToken() ?: return null
        val expiresIn = encryptedPrefs.getLong(KEY_EXPIRES_IN, 0)
        val tokenType = encryptedPrefs.getString(KEY_TOKEN_TYPE, "Bearer") ?: "Bearer"

        return AuthToken(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = expiresIn,
            tokenType = tokenType
        )
    }

    fun isTokenExpired(): Boolean {
        val savedAt = encryptedPrefs.getLong(KEY_TOKEN_SAVED_AT, 0)
        val expiresIn = encryptedPrefs.getLong(KEY_EXPIRES_IN, 0)
        
        if (savedAt == 0L || expiresIn == 0L) return true
        
        val expirationTime = savedAt + (expiresIn * 1000)
        val currentTime = System.currentTimeMillis()
        
        val bufferTime = 60 * 1000
        return currentTime >= (expirationTime - bufferTime)
    }

    fun saveUser(user: User) {
        encryptedPrefs.edit().apply {
            putLong(KEY_USER_ID, user.id)
            putString(KEY_USERNAME, user.username)
            putString(KEY_FULL_NAME, user.fullName)
            putString(KEY_EMAIL, user.email)
            putString(KEY_ROLES, user.roles.joinToString(","))
            putString(KEY_LAST_LOGIN, user.lastLogin)
            apply()
        }
    }

    fun getUser(): User? {
        val userId = encryptedPrefs.getLong(KEY_USER_ID, -1)
        if (userId == -1L) return null

        val username = encryptedPrefs.getString(KEY_USERNAME, null) ?: return null
        val fullName = encryptedPrefs.getString(KEY_FULL_NAME, null) ?: return null
        val email = encryptedPrefs.getString(KEY_EMAIL, null)
        val rolesString = encryptedPrefs.getString(KEY_ROLES, null)
        val roles = rolesString?.split(",") ?: emptyList()
        val lastLogin = encryptedPrefs.getString(KEY_LAST_LOGIN, null)

        return User(
            id = userId,
            username = username,
            fullName = fullName,
            email = email,
            roles = roles,
            lastLogin = lastLogin
        )
    }

    fun clearAuthData() {
        encryptedPrefs.edit().clear().apply()
        _isLoggedIn.value = false
    }

    private fun hasValidToken(): Boolean {
        return getAccessToken() != null && !isTokenExpired()
    }

    companion object {
        private const val PREFS_NAME = "warehouse_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_EXPIRES_IN = "expires_in"
        private const val KEY_TOKEN_TYPE = "token_type"
        private const val KEY_TOKEN_SAVED_AT = "token_saved_at"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_ROLES = "roles"
        private const val KEY_LAST_LOGIN = "last_login"
    }
}
