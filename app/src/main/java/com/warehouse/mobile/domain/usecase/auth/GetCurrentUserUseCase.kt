package com.warehouse.mobile.domain.usecase.auth

import com.warehouse.mobile.domain.model.Result
import com.warehouse.mobile.domain.model.User
import com.warehouse.mobile.domain.repository.AuthRepository
import javax.inject.Inject

class GetCurrentUserUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(): Result<User?> {
        return authRepository.getCurrentUser()
    }
}
