package com.example.werhouse_bot.viewmodel

import android.content.Context
import android.net.wifi.WifiManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.os.SystemClock
import android.os.BatteryManager
import com.example.werhouse_bot.model.*
import com.example.werhouse_bot.network.MockRobotNetworkService
import com.example.werhouse_bot.network.RobotRepository
import com.example.werhouse_bot.network.RobotRepositoryImpl
import com.example.werhouse_bot.network.WebServerManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await
import java.net.InetAddress
import java.net.NetworkInterface

class RobotSimulatorViewModel(
    private val context: Context
) : ViewModel() {
    
    private val repository: RobotRepository = RobotRepositoryImpl(
        MockRobotNetworkService()
    )
    
    private val webServerManager = WebServerManager(
        context = context,
        onTaskReceived = { task -> handleExternalTask(task) },
        onCommandReceived = { command -> handleExternalCommand(command) },
        getCurrentCameraFrame = { _cameraState.value.currentFrame }
    )
    
    private var lastRealFrameTsMs: Long = 0L
    
    private val _uiState = MutableStateFlow(RobotControlUiState())
    val uiState: StateFlow<RobotControlUiState> = _uiState.asStateFlow()
    
    private val _cameraState = MutableStateFlow(CameraState())
    val cameraState: StateFlow<CameraState> = _cameraState.asStateFlow()

    private val _ocrState = MutableStateFlow(OcrUiState())
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()
    
    private val _networkState = MutableStateFlow(NetworkState())
    val networkState: StateFlow<NetworkState> = _networkState.asStateFlow()
    
    init {
        startWebServer()
        observeRobotStatus()
        observeOperationResults()
        observeNetworkClients()
        startBatteryPolling()
    }

    fun onRealCameraFrame(bitmap: Bitmap) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastRealFrameTsMs < 80) return
        lastRealFrameTsMs = now

        _cameraState.value = _cameraState.value.copy(
            isStreaming = true,
            currentFrame = bitmap,
            frameCount = _cameraState.value.frameCount + 1,
            errorMessage = null
        )

        if (_ocrState.value.isScanning && _ocrState.value.destinationReached) {
            maybeRunOcr(bitmap)
        }
    }

    private var ocrRunning = false
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    private fun maybeRunOcr(bitmap: Bitmap) {
        if (ocrRunning) return
        ocrRunning = true

        viewModelScope.launch {
            try {
                val image = InputImage.fromBitmap(bitmap, 0)
                val result = textRecognizer.process(image).await()

                val boxes = result.textBlocks.flatMap { block ->
                    block.lines.mapNotNull { line ->
                        val rect = line.boundingBox ?: return@mapNotNull null
                        DetectedBox(
                            rectLeft = rect.left,
                            rectTop = rect.top,
                            rectRight = rect.right,
                            rectBottom = rect.bottom,
                            text = line.text
                        )
                    }
                }

                val rawText = result.text
                val target = _ocrState.value.targetPackage
                if (target != null) {
                    val filtered = filterPackageText(rawText, target)
                    _ocrState.value = _ocrState.value.copy(
                        lastRawText = rawText,
                        lastFilteredText = filtered,
                        boxes = boxes,
                        sourceImageWidth = bitmap.width,
                        sourceImageHeight = bitmap.height
                    )
                    
                    if (_ocrState.value.isScanning && filtered != null) {
                        completeOcrScanSuccess(target, filtered, bitmap)
                    }
                }
            } catch (_: Exception) {
                // Keep scanning; ignore per-frame OCR failures
            } finally {
                ocrRunning = false
            }
        }
    }

    private fun filterPackageText(text: String, targetPackage: String): String? {
        val normalized = text.uppercase()
        val cleaned = normalized.replace(Regex("[^A-Z0-9-]"), "")
        
        // Check if target package exists as substring in the cleaned text
        val targetUpper = targetPackage.uppercase()
        return if (cleaned.contains(targetUpper)) {
            targetUpper
        } else {
            null
        }
    }

    private fun completeOcrScanSuccess(target: String, detected: String, captured: Bitmap) {
        _ocrState.value = _ocrState.value.copy(
            isScanning = false,
            targetPackage = null,
            capturedImage = captured
        )

        val verification = PackageVerificationResult(
            requestedPackageNumber = target,
            detectedPackageNumber = detected,
            matchStatus = if (detected == target) PackageMatchStatus.MATCH else PackageMatchStatus.NO_MATCH,
            damageStatus = DamageStatus.UNDETECTED
        )

        val op = OperationResult(
            success = verification.matchStatus == PackageMatchStatus.MATCH,
            finalStatusFlag = if (verification.matchStatus == PackageMatchStatus.MATCH) 1 else 0,
            packageVerification = verification,
            finalLocation = _uiState.value.currentStatus?.currentLocation ?: "UNKNOWN",
            errorMessage = if (verification.matchStatus == PackageMatchStatus.MATCH) null else "Package number mismatch"
        )

        _uiState.value = _uiState.value.copy(
            lastOperationResult = op,
            taskSubmitted = false
        )
    }

    private fun startScanUntilFound(targetPackage: String, timeoutMs: Long = 10_000L) {
        _ocrState.value = _ocrState.value.copy(
            isScanning = true,
            targetPackage = targetPackage,
            capturedImage = null,
            lastRawText = null,
            lastFilteredText = null,
            boxes = emptyList(),
            destinationReached = false
        )
        
        // Don't start OCR until destination is reached
    }
    
    private fun startWebServer() {
        viewModelScope.launch {
            val success = webServerManager.startServer(8080)
            _networkState.value = _networkState.value.copy(
                isServerRunning = success,
                serverIp = getDeviceIpAddress()
            )
        }
    }
    
    private fun handleExternalTask(task: RobotTaskRequest) {
        println("📦 Task received: ${task.packageNumber} from ${task.pickLocation} to ${task.destinationLocation}")
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isLoading = true,
                    errorMessage = null
                )
                println("📦 Starting task execution...")
                
                _uiState.value = _uiState.value.copy(
                    currentTask = task,
                    isLoading = false,
                    taskSubmitted = true,
                    errorMessage = null
                )

                startScanUntilFound(task.packageNumber)
            } catch (e: Exception) {
                println("📦 Error handling task: ${e.message}")
                e.printStackTrace()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Task error: ${e.message}"
                )
            }
        }
    }

    private fun startBatteryPolling() {
        viewModelScope.launch {
            while (true) {
                try {
                    val percent = getBatteryPercent()
                    val current = _uiState.value.currentStatus
                    if (current != null) {
                        _uiState.value = _uiState.value.copy(
                            currentStatus = current.copy(batteryLevel = percent)
                        )
                    }
                } catch (_: Exception) {
                }
                delay(5000)
            }
        }
    }

    private fun getBatteryPercent(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (pct in 0..100) pct else 0
    }
    
    private fun handleExternalCommand(command: RobotCommand) {
        viewModelScope.launch {
            when (command.commandType) {
                CommandType.ABORT_TASK -> abortTask()
                CommandType.RETURN_HOME -> returnHome()
                CommandType.GET_STATUS -> refreshStatus()
                CommandType.START_CAMERA_STREAM -> startCameraStream()
                CommandType.STOP_CAMERA_STREAM -> stopCameraStream()
                else -> {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = "Unknown command: ${command.commandType}"
                    )
                }
            }
        }
    }
    
    fun abortTask() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val result = repository.abortTask()
            
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = result.errorMessage
            )
        }
    }
    
    fun returnHome() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            
            val result = repository.returnHome()
            
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = result.errorMessage
            )
        }
    }
    
    fun refreshStatus() {
        viewModelScope.launch {
            val result = repository.getRobotStatus()
            if (result.success && result.data != null) {
                _uiState.value = _uiState.value.copy(
                    currentStatus = result.data
                )
            }
        }
    }
    
    fun startCameraStream() {
        viewModelScope.launch {
            try {
                _cameraState.value = _cameraState.value.copy(
                    isStreaming = true,
                    errorMessage = null
                )
            } catch (e: Exception) {
                _cameraState.value = _cameraState.value.copy(
                    isStreaming = false,
                    errorMessage = "Camera error: ${e.message}"
                )
            }
        }
    }
    
    fun stopCameraStream() {
        viewModelScope.launch {
            try {
                _cameraState.value = _cameraState.value.copy(
                    isStreaming = false,
                    currentFrame = null,
                    errorMessage = null
                )
            } catch (e: Exception) {
                _cameraState.value = _cameraState.value.copy(
                    isStreaming = false,
                    currentFrame = null,
                    errorMessage = "Camera stop error: ${e.message}"
                )
            }
        }
    }
    
    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
        _cameraState.value = _cameraState.value.copy(errorMessage = null)
    }
    
    fun onDestinationReached() {
        if (!_ocrState.value.isScanning) return
        
        _ocrState.value = _ocrState.value.copy(
            destinationReached = true,
            isCountingDown = true,
            countdownSeconds = 3
        )
        
        startCountdown()
    }
    
    private fun startCountdown() {
        viewModelScope.launch {
            for (i in 3 downTo 1) {
                _ocrState.value = _ocrState.value.copy(countdownSeconds = i)
                delay(1000)
            }
            
            _ocrState.value = _ocrState.value.copy(
                isCountingDown = false,
                countdownSeconds = 0
            )
            
            // Use the last captured frame for OCR
            val lastFrame = _cameraState.value.currentFrame
            if (lastFrame != null) {
                maybeRunOcr(lastFrame)
            }
        }
    }
    
    private fun observeRobotStatus() {
        viewModelScope.launch {
            repository.getStatusUpdates().collect { status ->
                _uiState.value = _uiState.value.copy(currentStatus = status)
            }
        }
    }
    
    private fun observeOperationResults() {
        viewModelScope.launch {
            repository.getOperationResults().collect { result ->
                _uiState.value = _uiState.value.copy(
                    lastOperationResult = result,
                    taskSubmitted = false
                )
            }
        }
    }
    
    private fun observeNetworkClients() {
        viewModelScope.launch {
            webServerManager.connectedClients.collect { clientCount ->
                _networkState.value = _networkState.value.copy(
                    connectedClients = clientCount
                )
            }
        }
    }
    
    private fun getDeviceIpAddress(): String {
        return try {
            // Get WiFi manager
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            val wifiInfo = wifiManager.connectionInfo
            val ipAddress = wifiInfo.ipAddress
            
            // Convert int IP to string format
            if (ipAddress != 0) {
                val ipString = String.format(
                    "%d.%d.%d.%d",
                    (ipAddress and 0xff),
                    (ipAddress shr 8 and 0xff),
                    (ipAddress shr 16 and 0xff),
                    (ipAddress shr 24 and 0xff)
                )
                ipString
            } else {
                // Fallback: Get from network interfaces
                getIpAddressFromNetworkInterfaces()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to common hotspot IP
            "192.168.43.1"
        }
    }
    
    private fun getIpAddressFromNetworkInterfaces(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    if (!address.isLoopbackAddress && address.hostAddress?.contains('.') == true) {
                        return address.hostAddress
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return "192.168.43.1" // Final fallback
    }
    
    override fun onCleared() {
        super.onCleared()
        webServerManager.stopServer()
    }
}

data class RobotControlUiState(
    val currentTask: RobotTaskRequest? = null,
    val currentStatus: RobotStatusResponse? = null,
    val lastOperationResult: OperationResult? = null,
    val isLoading: Boolean = false,
    val taskSubmitted: Boolean = false,
    val errorMessage: String? = null
)

data class NetworkState(
    val isServerRunning: Boolean = false,
    val serverIp: String = "",
    val connectedClients: Int = 0,
    val errorMessage: String? = null
)

data class CameraState(
    val isStreaming: Boolean = false,
    val frameCount: Int = 0,
    val currentFrame: Bitmap? = null,
    val errorMessage: String? = null
)

data class DetectedBox(
    val rectLeft: Int,
    val rectTop: Int,
    val rectRight: Int,
    val rectBottom: Int,
    val text: String
)

data class OcrUiState(
    val isScanning: Boolean = false,
    val targetPackage: String? = null,
    val capturedImage: Bitmap? = null,
    val lastRawText: String? = null,
    val lastFilteredText: String? = null,
    val boxes: List<DetectedBox> = emptyList(),
    val sourceImageWidth: Int = 0,
    val sourceImageHeight: Int = 0,
    val destinationReached: Boolean = false,
    val countdownSeconds: Int = 0,
    val isCountingDown: Boolean = false
)
