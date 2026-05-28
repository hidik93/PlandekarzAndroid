package com.warehouse.mobile.di

import com.google.gson.Gson
import com.warehouse.mobile.data.local.preferences.TokenManager
import com.warehouse.mobile.data.remote.api.AuthApi
import com.warehouse.mobile.data.remote.api.WarehouseApi
import com.warehouse.mobile.data.repository.AuthRepositoryImpl
import com.warehouse.mobile.data.repository.WarehouseRepositoryImpl
import com.warehouse.mobile.domain.repository.AuthRepository
import com.warehouse.mobile.domain.repository.WarehouseRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideAuthRepository(
        authApi: AuthApi,
        tokenManager: TokenManager
    ): AuthRepository {
        return AuthRepositoryImpl(authApi, tokenManager)
    }

    @Provides
    @Singleton
    fun provideWarehouseRepository(
        warehouseApi: WarehouseApi,
        gson: Gson
    ): WarehouseRepository {
        return WarehouseRepositoryImpl(warehouseApi, gson)
    }

    @Provides
    @Singleton
    fun provideShipmentRepository(
        shipmentApiService: com.warehouse.mobile.data.remote.api.ShipmentApiService,
        gson: Gson
    ): com.warehouse.mobile.domain.repository.ShipmentRepository {
        return com.warehouse.mobile.data.repository.ShipmentRepositoryImpl(shipmentApiService, gson)
    }
}
