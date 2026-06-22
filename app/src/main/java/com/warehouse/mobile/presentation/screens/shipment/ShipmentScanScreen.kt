package com.warehouse.mobile.presentation.screens.shipment

import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.warehouse.mobile.domain.model.Pallet
import kotlinx.coroutines.delay

@Composable
fun ShipmentScanScreen(
    shipmentCode: String,
    onNavigateBack: () -> Unit,
    viewModel: ShipmentScanViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val transportNumber by viewModel.transportNumber.collectAsState()

    LaunchedEffect(shipmentCode) {
        viewModel.loadShipment(shipmentCode)
    }

    LaunchedEffect(state) {
        if (state is ShipmentScanUiState.Confirmed) {
            delay(2000)
            onNavigateBack()
        }
    }

    when (val currentState = state) {
        is ShipmentScanUiState.Initial -> {
            LoadingScreen()
        }
        is ShipmentScanUiState.LoadingShipment -> {
            LoadingScreen()
        }
        is ShipmentScanUiState.Scanning -> {
            ScanningScreen(
                state = currentState,
                onConfirm = viewModel::confirmShipment,
                onNavigateBack = onNavigateBack,
                onClearScanResult = viewModel::clearLastScanResult,
                onBarcodeScanned = viewModel::onBarcodeScanned,
                transportNumber = transportNumber,
                onTransportNumberChanged = viewModel::onTransportNumberChanged
            )
        }
        is ShipmentScanUiState.Confirming -> {
            ConfirmingScreen()
        }
        is ShipmentScanUiState.Confirmed -> {
            ConfirmedScreen(shipmentCode = currentState.shipmentCode)
        }
        is ShipmentScanUiState.Error -> {
            ErrorScreen(
                message = currentState.message,
                onRetry = { viewModel.loadShipment(shipmentCode) },
                onNavigateBack = onNavigateBack
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScanningScreen(
    state: ShipmentScanUiState.Scanning,
    onConfirm: () -> Unit,
    onNavigateBack: () -> Unit,
    onClearScanResult: () -> Unit,
    onBarcodeScanned: (String) -> Unit,
    transportNumber: String,
    onTransportNumberChanged: (String) -> Unit
) {
    val scanState = state.scanState

    val context = LocalContext.current
    var keyboardWedgeBuffer by remember { mutableStateOf("") }
    val editText = remember {
        EditText(context).apply {
            try {
                showSoftInputOnFocus = false
            } catch (_: Throwable) {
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
        val barcode = keyboardWedgeBuffer.trim()
        if (barcode.isNotBlank()) {
            keyboardWedgeBuffer = ""
            editText.setText("")
            onBarcodeScanned(barcode)
        }
        editText.requestFocus()
    }

    LaunchedEffect(state.lastScanResult) {
        if (state.lastScanResult != null) {
            delay(2000)
            onClearScanResult()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Skanowanie wysyłki") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            AndroidView(
                factory = { editText },
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
            )

            ShipmentInfoCard(
                shipmentCode = scanState.shipment.shipmentCode,
                scannedCount = scanState.scannedCount,
                totalCount = scanState.totalCount,
                progress = scanState.progress
            )

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedVisibility(
                visible = state.lastScanResult != null,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                ScanResultBanner(scanResult = state.lastScanResult)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Palety",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scanState.palletsWithScanStatus) { pallet ->
                    PalletItem(pallet = pallet)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = transportNumber,
                onValueChange = onTransportNumberChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Numer transportowy") }
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onConfirm,
                modifier = Modifier.fillMaxWidth(),
                enabled = scanState.isComplete && transportNumber.isNotBlank()
            ) {
                Text(
                    text = if (scanState.isComplete) "Wyślij" else "Zeskanuj wszystkie palety",
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun ShipmentInfoCard(
    shipmentCode: String,
    scannedCount: Int,
    totalCount: Int,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Kod wysyłki",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Text(
                text = shipmentCode,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Postęp",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = "$scannedCount / $totalCount",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
            )
        }
    }
}

@Composable
private fun ScanResultBanner(scanResult: ScanResultType?) {
    val (backgroundColor, icon, text) = when (scanResult) {
        ScanResultType.Success -> Triple(
            Color(0xFF4CAF50),
            Icons.Default.CheckCircle,
            "Paleta zeskanowana poprawnie"
        )
        ScanResultType.Duplicate -> Triple(
            Color(0xFFFFA726),
            Icons.Default.Warning,
            "Paleta już zeskanowana"
        )
        ScanResultType.NotInShipment -> Triple(
            Color(0xFFF44336),
            Icons.Default.Error,
            "Paleta nie należy do tej wysyłki"
        )
        ScanResultType.NotReceived -> Triple(
            Color(0xFFF44336),
            Icons.Default.Error,
            "Paleta nie została przyjęta na magazyn"
        )
        ScanResultType.Saving -> Triple(
            Color(0xFF2196F3),
            Icons.Default.CheckCircle,
            "Zapisywanie..."
        )
        is ScanResultType.Error -> Triple(
            Color(0xFFF44336),
            Icons.Default.Error,
            scanResult.message
        )
        null -> return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = text,
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PalletItem(pallet: Pallet) {
    val isDisabled = !pallet.isReceived
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isDisabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                pallet.isScanned -> Color(0xFFE8F5E9)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .alpha(if (isDisabled) 0.4f else 1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    pallet.isScanned -> Icons.Default.CheckCircle
                    isDisabled -> Icons.Default.Error
                    else -> Icons.Default.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = when {
                    pallet.isScanned -> Color(0xFF4CAF50)
                    isDisabled -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                },
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = pallet.barcode,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (pallet.isScanned) FontWeight.Bold else FontWeight.Normal
                )
                if (isDisabled) {
                    Text(
                        text = "Nie przyjęta",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShipmentNotReadyScreen(
    shipmentCode: String,
    missingPallets: List<String>,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Wysyłka niekompletna") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Wstecz")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color(0xFFFFA726),
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Wysyłka $shipmentCode",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Nie wszystkie palety zostały przyjęte",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Brakujące palety:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    missingPallets.forEach { barcode ->
                        Text(
                            text = "• $barcode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Powrót")
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Ładowanie wysyłki...",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun ConfirmingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Potwierdzanie wysyłki...",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun ConfirmedScreen(shipmentCode: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF4CAF50)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = "Wysyłka potwierdzona!",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = shipmentCode,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ErrorScreen(
    message: String,
    onRetry: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Błąd") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Wstecz")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Wystąpił błąd",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Spróbuj ponownie")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Powrót")
            }
        }
    }
}
