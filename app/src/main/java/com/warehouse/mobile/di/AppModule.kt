package com.warehouse.mobile.di

import android.content.Context
import com.warehouse.mobile.data.local.preferences.TokenManager
import com.warehouse.mobile.data.scanner.DataWedgeManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTokenManager(
        @ApplicationContext context: Context
    ): TokenManager {
        return TokenManager(context)
    }

    @Provides
    @Singleton
    fun provideDataWedgeManager(
        @ApplicationContext context: Context
    ): DataWedgeManager {
        return DataWedgeManager(context)
    }
}
