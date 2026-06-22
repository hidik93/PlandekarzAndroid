package com.warehouse.mobile.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.warehouse.mobile.BuildConfig
import com.warehouse.mobile.data.remote.api.AuthApi
import com.warehouse.mobile.data.remote.api.WarehouseApi
import com.warehouse.mobile.data.remote.interceptor.AuthInterceptor
import com.warehouse.mobile.data.remote.interceptor.ErrorInterceptor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // Use 10.0.2.2 to access host machine from Android emulator
    // For physical device, replace with your computer's IP address
    private const val BASE_URL = "http://192.168.0.22:9000/"  // <-- ZMIEŃ NA SWOJE IP!
    private const val CONNECT_TIMEOUT = 60L  // Increased for development
    private const val READ_TIMEOUT = 60L     // Increased for development
    private const val WRITE_TIMEOUT = 60L    // Increased for development

    @Provides
    @Singleton
    @Named("baseUrl")
    fun provideBaseUrl(): String = BASE_URL

    @Provides
    @Singleton
    fun provideGson(): Gson {
        return GsonBuilder()
            .setLenient()
            .create()
    }

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor { message ->
            timber.log.Timber.tag("OkHttp").d(message)
        }.apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        errorInterceptor: ErrorInterceptor,
        loggingInterceptor: HttpLoggingInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(WRITE_TIMEOUT, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(errorInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideWarehouseApi(retrofit: Retrofit): WarehouseApi {
        return retrofit.create(WarehouseApi::class.java)
    }

    @Provides
    @Singleton
    fun provideShipmentApiService(retrofit: Retrofit): com.warehouse.mobile.data.remote.api.ShipmentApiService {
        return retrofit.create(com.warehouse.mobile.data.remote.api.ShipmentApiService::class.java)
    }
}
