package com.warehouse.mobile.presentation.screens.pallet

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Divider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceivePalletScreen(
    onNavigateBack: () -> Unit,
    viewModel: ReceivePalletViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val palletFocusRequester = remember { FocusRequester() }
    val rackFocusRequester = remember { FocusRequester() }

    // Auto-focus na pole palety gdy ekran się otwiera
    LaunchedEffect(Unit) {
        palletFocusRequester.requestFocus()
    }

    // Auto-focus na pole regału gdy kod palety zostanie zeskanowany
    LaunchedEffect(state.palletCode) {
        if (state.palletCode.isNotBlank() && state.rackCode.isBlank()) {
            kotlinx.coroutines.delay(100) // Małe opóźnienie aby TextField był gotowy
            rackFocusRequester.requestFocus()
        }
    }

    LaunchedEffect(state.error) {
        state.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.clearError()
        }
    }

    LaunchedEffect(state.successMessage) {
        state.successMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Przyjmij Paletę",
                        fontWeight = FontWeight.Bold
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Wstecz"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Pallet Code Card
            ScanCard(
                title = "Kod Palety",
                value = state.palletCode,
                onValueChange = viewModel::onPalletCodeChange,
                isWaiting = state.isWaitingForPalletScan,
                isCompleted = state.palletCode.isNotBlank(),
                placeholder = "Zeskanuj kod palety...",
                focusRequester = palletFocusRequester
            )

            // Rack Code Card
            ScanCard(
                title = "Kod Regału",
                value = state.rackCode,
                onValueChange = viewModel::onRackCodeChange,
                isWaiting = state.isWaitingForRackScan,
                isCompleted = state.rackCode.isNotBlank(),
                placeholder = "Zeskanuj kod regału...",
                enabled = state.palletCode.isNotBlank(),
                focusRequester = rackFocusRequester
            )

            Spacer(modifier = Modifier.weight(1f))

            // Submit Button
            Button(
                onClick = viewModel::onSubmit,
                enabled = state.canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = "Przyjmij na Regał",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Reset Button
            if (state.palletCode.isNotBlank() || state.rackCode.isNotBlank()) {
                Button(
                    onClick = viewModel::resetForm,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Wyczyść")
                }
            }
        }
        
        // Validation Dialog
        state.validationDialogData?.let { dialogData ->
            ValidationDialog(
                dialogData = dialogData,
                onAccept = viewModel::onAcceptValidation,
                onReject = viewModel::onRejectValidation,
                onDismiss = viewModel::dismissValidationDialog
            )
        }
    }
}

@Composable
private fun ValidationDialog(
    dialogData: ValidationDialogData,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onDismiss: () -> Unit
) {
    val validation = dialogData.validation
    
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (validation.canReceive) Icons.Default.Warning else Icons.Default.Error,
                contentDescription = null,
                tint = if (validation.canReceive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
        },
        title = {
            Text(
                text = if (validation.canReceive) "Walidacja palety" else "Paleta niedostępna",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Kod palety: ${dialogData.palletCode}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                
                Divider()
                
                Text(
                    text = validation.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (validation.canReceive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                )
                
                if (validation.canReceive && validation.calculatedWeight != null) {
                    Divider()
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Informacje o wadze:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        
                        WeightInfoRow(
                            label = "Waga wyliczona:",
                            value = validation.calculatedWeight,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        if (validation.minWeight != null) {
                            WeightInfoRow(
                                label = "Waga minimalna:",
                                value = validation.minWeight,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        if (validation.maxWeight != null) {
                            WeightInfoRow(
                                label = "Waga maksymalna:",
                                value = validation.maxWeight,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (validation.canReceive) {
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Akceptuj")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = if (validation.canReceive) onReject else onDismiss
            ) {
                Text(if (validation.canReceive) "Odrzuć" else "Zamknij")
            }
        }
    )
}

@Composable
private fun WeightInfoRow(
    label: String,
    value: Double,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = String.format(Locale.getDefault(), "%.2f kg", value),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ScanCard(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    isWaiting: Boolean,
    isCompleted: Boolean,
    placeholder: String,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isCompleted -> MaterialTheme.colorScheme.primaryContainer
                isWaiting -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isCompleted -> MaterialTheme.colorScheme.primary
                                isWaiting -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (focusRequester != null) Modifier.focusRequester(focusRequester)
                        else Modifier
                    ),
                placeholder = { Text(placeholder) },
                enabled = enabled && !isCompleted,
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            if (isWaiting && value.isBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Oczekiwanie na skan...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
