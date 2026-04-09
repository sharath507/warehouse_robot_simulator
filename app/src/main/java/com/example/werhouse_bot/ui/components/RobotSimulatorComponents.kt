package com.example.werhouse_bot.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.example.werhouse_bot.model.*
import com.example.werhouse_bot.util.FormatUtils
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors

@Composable
fun DestinationReachedCard(
    isScanning: Boolean,
    destinationReached: Boolean,
    isCountingDown: Boolean,
    countdownSeconds: Int,
    onDestinationReached: () -> Unit,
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
                text = "Destination Control",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (isScanning && !destinationReached) {
                Button(
                    onClick = onDestinationReached,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Reached Destination",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (isCountingDown) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Starting OCR in...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$countdownSeconds",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFF9800),
                        fontSize = 48.sp
                    )
                }
            } else if (destinationReached && !isCountingDown) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.Green,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Destination reached - OCR in progress",
                        color = Color.Green,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                Text(
                    text = "Waiting for task to start...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun NetworkStatusCard(
    isServerRunning: Boolean,
    serverIp: String,
    connectedClients: Int,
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
                text = "Network Status",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Server Status:",
                    style = MaterialTheme.typography.bodyMedium
                )
                
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isServerRunning) Icons.Default.Settings else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isServerRunning) Color.Green else Color.Red,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isServerRunning) "Running" else "Stopped",
                        color = if (isServerRunning) Color.Green else Color.Red,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            StatusRow("Server IP:", serverIp)
            StatusRow("Connected Clients:", "$connectedClients")
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Connection URL display
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = "🌐 Browser Access URL:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "http://$serverIp:8080",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Connection instructions
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.Blue.copy(alpha = 0.1f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = "📱 Connection Steps:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Blue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "1. Ensure devices are on same network\n2. Open web browser on any device\n3. Enter URL above\n4. Control robot remotely!",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Blue
                    )
                }
            }
        }
    }
}

@Composable
fun CapturedImagePreviewCard(
    capturedImage: android.graphics.Bitmap?,
    lastRawText: String?,
    lastFilteredText: String?,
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
                text = "Captured Image Preview",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (capturedImage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(Color.Black, RoundedCornerShape(8.dp))
                ) {
                    Image(
                        bitmap = capturedImage.asImageBitmap(),
                        contentDescription = "Captured image for OCR",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // OCR Results
                if (lastRawText != null) {
                    Text(
                        text = "Raw Text:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lastRawText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Color.Gray.copy(alpha = 0.1f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(8.dp)
                    )
                }
                
                if (lastFilteredText != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Filtered Package:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Green
                    )
                    Text(
                        text = lastFilteredText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Green,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Color.Green.copy(alpha = 0.1f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(8.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(Color.Gray, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No image captured yet",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CurrentTaskCard(
    currentTask: RobotTaskRequest?,
    taskStatus: RobotStatusResponse?,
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
                text = "Current Task",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            if (currentTask != null) {
                StatusRow("Package Number:", currentTask.packageNumber)
                StatusRow("Pick Location:", currentTask.pickLocation)
                StatusRow("Destination:", currentTask.destinationLocation)
                StatusRow("Task Time:", FormatUtils.formatTimestamp(currentTask.timestamp))
                
                if (taskStatus != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusIndicator(
                        status = taskStatus.operationStatus,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                Text(
                    text = "No active task - waiting for web controller...",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun LiveCameraFeedCard(
    cameraState: com.example.werhouse_bot.viewmodel.CameraState,
    hasCameraPermission: Boolean,
    onCameraControl: () -> Unit,
    onFrame: (android.graphics.Bitmap) -> Unit,
    ocrState: com.example.werhouse_bot.viewmodel.OcrUiState = com.example.werhouse_bot.viewmodel.OcrUiState(),
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Camera Feed",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                
                // Camera status indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(
                                color = if (cameraState.isStreaming) Color.Green else Color.Red,
                                shape = CircleShape
                            )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (cameraState.isStreaming) "STREAMING" else "OFFLINE",
                        color = if (cameraState.isStreaming) Color.Green else Color.Red,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Enhanced camera preview window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        color = if (cameraState.isStreaming) Color.Black else Color.Gray,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (hasCameraPermission) {
                    val context = LocalContext.current
                    val activity = context as? ComponentActivity

                    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

                    DisposableEffect(Unit) {
                        onDispose {
                            analysisExecutor.shutdown()
                        }
                    }

                    val previewView = remember {
                        PreviewView(context).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                        }
                    }

                    LaunchedEffect(activity) {
                        if (activity == null) return@LaunchedEffect
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                        val cameraProvider = cameraProviderFuture.get()

                        val previewUseCase = Preview.Builder().build().apply {
                            setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val analysisUseCase = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .apply {
                                setAnalyzer(analysisExecutor) { imageProxy ->
                                    try {
                                        val bmp = imageProxyToBitmap(imageProxy)
                                        if (bmp != null) {
                                            onFrame(bmp)
                                        }
                                    } finally {
                                        imageProxy.close()
                                    }
                                }
                            }

                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                activity,
                                cameraSelector,
                                previewUseCase
                                ,
                                analysisUseCase
                            )
                        } catch (e: Exception) {
                            // If binding fails, just fall through and keep the card empty
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            factory = { previewView },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Draw bounding boxes overlay
                        if (ocrState.boxes.isNotEmpty()) {
                            val density = LocalDensity.current
                            Canvas(
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val scaleX = size.width / ocrState.sourceImageWidth.toFloat()
                                val scaleY = size.height / ocrState.sourceImageHeight.toFloat()
                                
                                ocrState.boxes.forEach { box ->
                                    val rect = Rect(
                                        left = box.rectLeft * scaleX,
                                        top = box.rectTop * scaleY,
                                        right = box.rectRight * scaleX,
                                        bottom = box.rectBottom * scaleY
                                    )
                                    
                                    // Draw bounding box
                                    drawRect(
                                        color = Color.Red,
                                        topLeft = rect.topLeft,
                                        size = rect.size,
                                        style = Stroke(width = with(density) { 2.dp.toPx() })
                                    )
                                    
                                    // Draw text label
                                    val paint = android.graphics.Paint().apply {
                                        color = android.graphics.Color.RED
                                        textSize = 32f
                                        setShadowLayer(4f, 2f, 2f, android.graphics.Color.BLACK)
                                    }
                                    drawContext.canvas.nativeCanvas.drawText(
                                        box.text,
                                        rect.left,
                                        rect.top - with(density) { 8.dp.toPx() },
                                        paint
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Column {
                                Text(
                                    text = "🔴 LIVE",
                                    color = Color.Red,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.5f))
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                } else if (cameraState.isStreaming && cameraState.currentFrame != null) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            bitmap = cameraState.currentFrame.asImageBitmap(),
                            contentDescription = "Live camera feed",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Camera permission required",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Camera info bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cameraState.isStreaming) 
                        "Resolution: 160x120 @ 10 FPS" 
                        else "Resolution: --",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                
                Text(
                    text = if (cameraState.isStreaming) 
                        "Web Controlled" 
                        else "Waiting for Web Control",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun EmergencyControlsCard(
    onEmergencyStop: () -> Unit,
    onReturnToBase: () -> Unit,
    isLoading: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Red.copy(alpha = 0.1f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Emergency Controls",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.Red
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEmergencyStop,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red
                    ),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("EMERGENCY STOP")
                }
                
                Button(
                    onClick = onReturnToBase,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF9800)
                    ),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Return Home")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "These controls override web commands",
                color = Color.Red,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Suppress("UnsafeOptInUsageError")
private fun imageProxyToBitmap(imageProxy: ImageProxy): android.graphics.Bitmap? {
    val image = imageProxy.image ?: return null
    if (image.format != android.graphics.ImageFormat.YUV_420_888) return null

    val yBuffer = image.planes[0].buffer
    val uBuffer = image.planes[1].buffer
    val vBuffer = image.planes[2].buffer

    val ySize = yBuffer.remaining()
    val uSize = uBuffer.remaining()
    val vSize = vBuffer.remaining()

    val nv21 = ByteArray(ySize + uSize + vSize)
    yBuffer.get(nv21, 0, ySize)

    val chromaRowStride = image.planes[1].rowStride
    val chromaPixelStride = image.planes[1].pixelStride

    val width = imageProxy.width
    val height = imageProxy.height

    val uvHeight = height / 2
    val uvWidth = width / 2

    var outputOffset = ySize

    val u = ByteArray(uSize)
    val v = ByteArray(vSize)
    uBuffer.get(u)
    vBuffer.get(v)

    for (row in 0 until uvHeight) {
        val rowStart = row * chromaRowStride
        for (col in 0 until uvWidth) {
            val idx = rowStart + col * chromaPixelStride
            if (idx < u.size && idx < v.size) {
                nv21[outputOffset++] = v[idx]
                nv21[outputOffset++] = u[idx]
            }
        }
    }

    val yuvImage = android.graphics.YuvImage(
        nv21,
        android.graphics.ImageFormat.NV21,
        width,
        height,
        null
    )

    val out = ByteArrayOutputStream()
    if (!yuvImage.compressToJpeg(android.graphics.Rect(0, 0, width, height), 85, out)) return null
    val jpegBytes = out.toByteArray()
    val bitmap = android.graphics.BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) ?: return null

    val rotation = imageProxy.imageInfo.rotationDegrees
    if (rotation == 0) return bitmap

    val matrix = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
    return android.graphics.Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}
