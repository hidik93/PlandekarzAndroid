package com.warehouse.mobile.domain.usecase.auth

import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.repository.AuthRepository
import javax.inject.Inject

class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val refreshToken = authRepository.getRefreshToken()
        
        return if (refreshToken != null) {
            authRepository.logout(refreshToken)
        } else {
            authRepository.clearAuthData()
            Result.Success(Unit)
        }
    }
}
