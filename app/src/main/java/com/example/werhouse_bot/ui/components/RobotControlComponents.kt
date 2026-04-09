package com.example.werhouse_bot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.werhouse_bot.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RobotStatusCard(
    status: RobotStatusResponse?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Robot Status",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (status != null) {
                StatusRow("Robot ID:", status.robotId)
                StatusRow("Current Location:", status.currentLocation)
                StatusRow("Target Location:", status.targetLocation ?: "None")
                StatusRow("Battery Level:", "${status.batteryLevel}%")
                
                Spacer(modifier = Modifier.height(8.dp))
                
                StatusIndicator(
                    status = status.operationStatus,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "No status data available",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun StatusIndicator(
    status: RobotOperationStatus,
    modifier: Modifier = Modifier
) {
    val (color, icon, text) = getStatusDisplay(status)
    
    Row(
        modifier = modifier
            .background(
                color = color.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        Text(
            text = text,
            color = color,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
    
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
fun TaskInputCard(
    packageNumber: String,
    pickLocation: String,
    destinationLocation: String,
    onPackageNumberChange: (String) -> Unit,
    onPickLocationChange: (String) -> Unit,
    onDestinationLocationChange: (String) -> Unit,
    onStartTask: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Task Configuration",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = packageNumber,
                onValueChange = onPackageNumberChange,
                label = { Text("Package Number") },
                placeholder = { Text("e.g., PKG-1234") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = pickLocation,
                onValueChange = onPickLocationChange,
                label = { Text("Pick Location / Rack") },
                placeholder = { Text("e.g., A1, B2, C3") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = destinationLocation,
                onValueChange = onDestinationLocationChange,
                label = { Text("Destination Location") },
                placeholder = { Text("e.g., D1, E2, F3") },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onStartTask,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading && packageNumber.isNotBlank() && 
                         pickLocation.isNotBlank() && destinationLocation.isNotBlank()
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Start Task")
            }
        }
    }
}

@Composable
fun ControlButtonsCard(
    onAbortTask: () -> Unit,
    onReturnHome: () -> Unit,
    onRefreshStatus: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Robot Controls",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAbortTask,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red
                    ),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Abort")
                }
                
                Button(
                    onClick = onReturnHome,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF9800)
                    ),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Home")
                }
                
                Button(
                    onClick = onRefreshStatus,
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Refresh")
                }
            }
        }
    }
}

@Composable
fun OperationResultCard(
    result: OperationResult?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Operation Result",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (result != null) {
                // Success/Failure indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (result.success) Color.Green else Color.Red,
                        modifier = Modifier.size(32.dp)
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Text(
                        text = if (result.success) "Operation Successful" else "Operation Failed",
                        color = if (result.success) Color.Green else Color.Red,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Package verification details
                result.packageVerification?.let { verification ->
                    Text(
                        text = "Package Verification:",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    StatusRow("Requested Package:", verification.requestedPackageNumber)
                    StatusRow("Detected Package:", verification.detectedPackageNumber)
                    StatusRow("Match Status:", verification.matchStatus.name)
                    StatusRow("Damage Status:", verification.damageStatus.name)
                    
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                StatusRow("Final Location:", result.finalLocation)
                StatusRow("Status Flag:", "${result.finalStatusFlag}")
                
                result.errorMessage?.let { error ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Error: $error",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    text = "No operation result available",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun CameraPreviewCard(
    isStreaming: Boolean,
    frameCount: Int,
    onStartStream: () -> Unit,
    onStopStream: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Robot Camera Feed",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Camera preview placeholder
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        color = if (isStreaming) Color.Black else Color.Gray,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isStreaming) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = Color.White,
                            strokeWidth = 3.dp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Camera Stream Active",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Frames: $frameCount",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Camera Stream Inactive",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartStream,
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading && !isStreaming
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start")
                }
                
                Button(
                    onClick = onStopStream,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red
                    ),
                    enabled = !isLoading && isStreaming
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop")
                }
            }
        }
    }
}

@Composable
fun ErrorMessageCard(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (message != null) {
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.Red.copy(alpha = 0.1f)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color.Red,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message,
                        color = Color.Red,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = Color.Red,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun getStatusDisplay(status: RobotOperationStatus): Triple<Color, ImageVector, String> {
    return when (status) {
        RobotOperationStatus.IDLE -> Triple(
            Color.Gray,
            Icons.Default.MoreVert,
            "Idle"
        )
        RobotOperationStatus.MOVING_TO_PICK -> Triple(
            Color.Blue,
            Icons.Default.PlayArrow,
            "Moving to Pick Location"
        )
        RobotOperationStatus.CAPTURING_IMAGE -> Triple(
            Color.Magenta,
            Icons.Default.Info,
            "Capturing Image"
        )
        RobotOperationStatus.PROCESSING_OCR -> Triple(
            Color(0xFFFF9800),
            Icons.Default.Settings,
            "Processing OCR"
        )
        RobotOperationStatus.VERIFYING_PACKAGE -> Triple(
            Color(0xFFFFC107),
            Icons.Default.Search,
            "Verifying Package"
        )
        RobotOperationStatus.PICKING_PACKAGE -> Triple(
            Color.Green,
            Icons.Default.KeyboardArrowUp,
            "Picking Package"
        )
        RobotOperationStatus.MOVING_TO_DESTINATION -> Triple(
            Color.Blue,
            Icons.Default.PlayArrow,
            "Moving to Destination"
        )
        RobotOperationStatus.PLACING_PACKAGE -> Triple(
            Color.Green,
            Icons.Default.KeyboardArrowDown,
            "Placing Package"
        )
        RobotOperationStatus.RETURNING_HOME -> Triple(
            Color(0xFFFF9800),
            Icons.Default.Home,
            "Returning Home"
        )
        RobotOperationStatus.COMPLETED -> Triple(
            Color.Green,
            Icons.Default.CheckCircle,
            "Completed"
        )
        RobotOperationStatus.ABORTED -> Triple(
            Color.Red,
            Icons.Default.Close,
            "Aborted"
        )
        RobotOperationStatus.ERROR -> Triple(
            Color.Red,
            Icons.Default.Info,
            "Error"
        )
    }
}
