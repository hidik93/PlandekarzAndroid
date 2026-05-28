package com.warehouse.mobile.data.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataWedgeManager @Inject constructor(
    private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _scanFlow = MutableSharedFlow<ScanResult>(replay = 0, extraBufferCapacity = 10)
    private var receiver: BroadcastReceiver? = null
    
    init {
        // Konfiguruj DataWedge przy starcie
        configureDataWedge()
        // Zarejestruj receiver raz na zawsze
        registerReceiver()
    }
    
    companion object {
        private const val PROFILE_NAME = "WarehouseMobile"
        // Custom intent action
        private const val DATAWEDGE_SCAN_ACTION = "com.warehouse.mobile.SCAN"
        // Default DataWedge action as fallback
        private const val DEFAULT_DATAWEDGE_ACTION = "com.symbol.datawedge.api.RESULT_ACTION"
        
        // Custom tags (if configured in DataWedge)
        private const val CUSTOM_SCAN_SOURCE = "SCAN_SOURCE"
        private const val CUSTOM_LABEL_TYPE = "LABEL_TYPE"
        private const val CUSTOM_SCAN_DATA = "SCAN_DATA"
        
        // Default Zebra DataWedge tags (fallback)
        private const val DEFAULT_SCAN_SOURCE = "com.symbol.datawedge.source"
        private const val DEFAULT_LABEL_TYPE = "com.symbol.datawedge.label_type"
        private const val DEFAULT_SCAN_DATA = "com.symbol.datawedge.data_string"
    }

    private fun registerReceiver() {
        if (receiver != null) {
            Timber.w("Receiver already registered, skipping")
            return
        }
        
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                Timber.d("=== BROADCAST RECEIVED ===")
                Timber.d("Action: ${intent?.action}")
                Timber.d("Extras keys: ${intent?.extras?.keySet()?.joinToString()}")
                
                // Log ALL extras for debugging
                intent?.extras?.keySet()?.forEach { key ->
                    Timber.d("  Extra: $key = ${intent.extras?.get(key)}")
                }
                
                if (intent?.action == DATAWEDGE_SCAN_ACTION || intent?.action == DEFAULT_DATAWEDGE_ACTION) {
                    // Try custom tags first, then fall back to default Zebra tags
                    val scanData = intent.getStringExtra(CUSTOM_SCAN_DATA) 
                        ?: intent.getStringExtra(DEFAULT_SCAN_DATA)
                    val labelType = intent.getStringExtra(CUSTOM_LABEL_TYPE)
                        ?: intent.getStringExtra(DEFAULT_LABEL_TYPE)
                    val scanSource = intent.getStringExtra(CUSTOM_SCAN_SOURCE)
                        ?: intent.getStringExtra(DEFAULT_SCAN_SOURCE)

                    Timber.d("Scan received - Data: $scanData, Type: $labelType, Source: $scanSource")

                    if (!scanData.isNullOrBlank()) {
                        Timber.d("Emitting scan to SharedFlow: $scanData")
                        scope.launch {
                            val result = ScanResult(
                                data = scanData,
                                labelType = labelType ?: "UNKNOWN",
                                source = scanSource ?: "UNKNOWN"
                            )
                            _scanFlow.emit(result)
                            Timber.d("Scan emitted successfully to ${_scanFlow.subscriptionCount.value} subscribers")
                        }
                    } else {
                        Timber.w("Scan received but data is empty. Intent extras: ${intent.extras?.keySet()}")
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(DATAWEDGE_SCAN_ACTION)
            // Dodaj też standardowe akcje DataWedge jako fallback
            addAction("com.symbol.datawedge.api.RESULT_ACTION")
            addAction("com.symbol.datawedge.api.NOTIFICATION_ACTION")
            // Dodaj wszystkie możliwe akcje DataWedge
            addAction("com.symbol.datawedge.data")
            addAction("android.intent.action.DECODE_DATA")
            // Catch-all dla innych możliwych akcji
            addAction("com.symbol.datawedge.api.ACTION")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }

        Timber.d("DataWedge receiver registered ONCE for action: $DATAWEDGE_SCAN_ACTION")
        Timber.d("Also listening for: com.symbol.datawedge.api.RESULT_ACTION")
    }
    
    fun observeScans(): SharedFlow<ScanResult> {
        Timber.d("observeScans() called - returning SharedFlow")
        return _scanFlow.asSharedFlow()
    }
    
    private fun configureDataWedge() {
        Timber.d("Configuring DataWedge profile...")
        
        // Utwórz profil
        val createProfileIntent = Intent().apply {
            action = "com.symbol.datawedge.api.ACTION"
            putExtra("com.symbol.datawedge.api.CREATE_PROFILE", PROFILE_NAME)
        }
        context.sendBroadcast(createProfileIntent)
        
        // Skonfiguruj profil
        val configBundle = android.os.Bundle().apply {
            putString("PROFILE_NAME", PROFILE_NAME)
            putString("PROFILE_ENABLED", "true")
            putString("CONFIG_MODE", "UPDATE")
            
            // App association
            val appConfig = android.os.Bundle().apply {
                putString("PACKAGE_NAME", context.packageName)
                putStringArray("ACTIVITY_LIST", arrayOf("*"))
            }
            putBundle("APP_LIST", appConfig)
            
            // Plugin config
            val pluginConfig = android.os.Bundle().apply {
                putString("PLUGIN_NAME", "BARCODE")
                putString("RESET_CONFIG", "true")
                
                val paramList = android.os.Bundle().apply {
                    putString("scanner_selection", "auto")
                    putString("scanner_input_enabled", "true")
                }
                putBundle("PARAM_LIST", paramList)
            }
            putBundle("PLUGIN_CONFIG", pluginConfig)
            
            // Intent output
            val intentConfig = android.os.Bundle().apply {
                putString("PLUGIN_NAME", "INTENT")
                putString("RESET_CONFIG", "true")
                
                val paramList = android.os.Bundle().apply {
                    putString("intent_output_enabled", "true")
                    putString("intent_action", DATAWEDGE_SCAN_ACTION)
                    putString("intent_delivery", "2") // Broadcast intent
                }
                putBundle("PARAM_LIST", paramList)
            }
            putBundle("PLUGIN_CONFIG", intentConfig)
        }
        
        val setConfigIntent = Intent().apply {
            action = "com.symbol.datawedge.api.ACTION"
            putExtra("com.symbol.datawedge.api.SET_CONFIG", configBundle)
        }
        context.sendBroadcast(setConfigIntent)
        
        Timber.d("DataWedge configuration sent")
    }
}

data class ScanResult(
    val data: String,
    val labelType: String,
    val source: String
)
