package com.warehouse.mobile.presentation.screens.shipment

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import timber.log.Timber

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun SendShipmentScreen(
    onNavigateBack: () -> Unit,
    onNavigateToScan: (String) -> Unit = {},
    viewModel: SendShipmentViewModel = hiltViewModel()
) {
    var lastScan by remember { mutableStateOf<String?>(null) }
    var scanCount by remember { mutableStateOf(0) }
    var keyboardWedgeBuffer by remember { mutableStateOf("") }
    val context = LocalContext.current
    val editText = remember {
        EditText(context).apply {
            // Prevent soft keyboard from appearing
            try {
                showSoftInputOnFocus = false
            } catch (_: Throwable) {
                // ignore
            }
            isFocusable = true
            isFocusableInTouchMode = true
            setText("")

            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    val value = s?.toString().orEmpty()
                    if (value != keyboardWedgeBuffer) {
                        keyboardWedgeBuffer = value
                    }
                }
            })
        }
    }

    LaunchedEffect(Unit) {
        editText.requestFocus()
    }

    LaunchedEffect(keyboardWedgeBuffer) {
        if (keyboardWedgeBuffer.isBlank()) return@LaunchedEffect

        delay(150)
        val shipmentCode = keyboardWedgeBuffer.trim()
        if (shipmentCode.isNotBlank()) {
            keyboardWedgeBuffer = ""
            editText.setText("")
            scanCount++
            lastScan = shipmentCode
            Timber.d("Keyboard-wedge scan captured (delay): $shipmentCode (count: $scanCount)")
            onNavigateToScan(shipmentCode)
        }
        editText.requestFocus()
    }
    
    LaunchedEffect(Unit) {
        Timber.d("SendShipmentScreen LaunchedEffect started - collecting scans")
        viewModel.shipmentCodeScans
            .debounce(300)
            .collect { shipmentCode ->
                scanCount++
                lastScan = shipmentCode
                Timber.d("SendShipmentScreen collected shipmentCode: $shipmentCode (count: $scanCount)")
                if (shipmentCode.isNotBlank()) {
                    Timber.d("Navigating to scan screen with code: $shipmentCode")
                    onNavigateToScan(shipmentCode)
                } else {
                    Timber.w("Received blank shipment code")
                }
            }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wyślij Wysyłkę") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Wstecz"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AndroidView(
                factory = { editText },
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
            )

            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = "Zeskanuj kod wysyłki",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Użyj skanera Zebra aby zeskanować kod wysyłki",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Po zeskanowaniu automatycznie przejdziesz do ekranu skanowania palet",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
