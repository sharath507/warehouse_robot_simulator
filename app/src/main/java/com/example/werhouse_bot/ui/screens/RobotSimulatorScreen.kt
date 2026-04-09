package com.example.werhouse_bot.ui.screens

import android.Manifest
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.werhouse_bot.ui.components.*
import com.example.werhouse_bot.viewmodel.RobotSimulatorViewModel
import com.example.werhouse_bot.viewmodel.RobotSimulatorViewModelFactory
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun RobotSimulatorScreen(
    viewModel: RobotSimulatorViewModel = viewModel(factory = RobotSimulatorViewModelFactory(LocalContext.current))
) {
    val uiState by viewModel.uiState.collectAsState()
    val cameraState by viewModel.cameraState.collectAsState()
    val networkState by viewModel.networkState.collectAsState()
    val ocrState by viewModel.ocrState.collectAsState()

    val cameraPermissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Robot Simulator Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Robot Simulator",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
        }
        
        // Network Status Indicator
        NetworkStatusCard(
            isServerRunning = networkState.isServerRunning,
            serverIp = networkState.serverIp,
            connectedClients = networkState.connectedClients
        )
        
        // Error message
        ErrorMessageCard(
            message = uiState.errorMessage,
            onDismiss = { viewModel.clearError() }
        )
        
        // Current Task Display (received from web)
        CurrentTaskCard(
            currentTask = uiState.currentTask,
            taskStatus = uiState.currentStatus
        )
        
        // Destination Reached Control
        DestinationReachedCard(
            isScanning = ocrState.isScanning,
            destinationReached = ocrState.destinationReached,
            isCountingDown = ocrState.isCountingDown,
            countdownSeconds = ocrState.countdownSeconds,
            onDestinationReached = { viewModel.onDestinationReached() }
        )
        
        // Robot Status Card
        RobotStatusCard(
            status = uiState.currentStatus
        )
        
        // Live Camera Feed (small window)
        LiveCameraFeedCard(
            cameraState = cameraState,
            hasCameraPermission = cameraPermissionState.status.isGranted,
            onCameraControl = { /* Camera controls handled by web interface */ },
            onFrame = { bmp -> viewModel.onRealCameraFrame(bmp) },
            ocrState = ocrState
        )
        
        // Captured Image Preview
        CapturedImagePreviewCard(
            capturedImage = ocrState.capturedImage,
            lastRawText = ocrState.lastRawText,
            lastFilteredText = ocrState.lastFilteredText
        )
        
        // Operation Results
        OperationResultCard(
            result = uiState.lastOperationResult
        )
        
        // Robot Controls (limited - emergency only)
        EmergencyControlsCard(
            onEmergencyStop = { viewModel.abortTask() },
            onReturnToBase = { viewModel.returnHome() },
            isLoading = uiState.isLoading
        )
        
        // Task Submitted Indicator
        if (uiState.taskSubmitted) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Executing task from web controller...",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
