package com.example.werhouse_bot.viewmodel

import android.content.Context
import android.net.wifi.WifiManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.os.SystemClock
import com.example.werhouse_bot.model.*
import com.example.werhouse_bot.network.MockRobotNetworkService
import com.example.werhouse_bot.network.RobotRepository
import com.example.werhouse_bot.network.RobotRepositoryImpl
import com.example.werhouse_bot.network.WebServerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
    
    private val _networkState = MutableStateFlow(NetworkState())
    val networkState: StateFlow<NetworkState> = _networkState.asStateFlow()
    
    init {
        startWebServer()
        observeRobotStatus()
        observeOperationResults()
        observeNetworkClients()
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
                
                // Execute the task
                val result = repository.sendTask(task)
                println("📦 Task execution result: success=${result.success}, error=${result.errorMessage}")
                
                _uiState.value = _uiState.value.copy(
                    currentTask = task, // Set the current task after successful execution
                    isLoading = false,
                    taskSubmitted = result.success,
                    errorMessage = result.errorMessage
                )
                println("📦 UI state updated with task")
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
