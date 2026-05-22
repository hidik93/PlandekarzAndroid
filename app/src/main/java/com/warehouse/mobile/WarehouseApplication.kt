package com.warehouse.mobile

import android.app.Application
import android.util.Log
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

@HiltAndroidApp
class WarehouseApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        
        println("=== APP STARTED - VERSION 2.0 ===")
        Log.e("WAREHOUSE_APP", "=== APP STARTED - VERSION 2.0 ===")
        Timber.d("WarehouseApplication initialized - VERSION 2.0")
    }
}
