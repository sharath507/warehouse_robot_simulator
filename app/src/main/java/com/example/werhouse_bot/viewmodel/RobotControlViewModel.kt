package com.example.werhouse_bot.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.werhouse_bot.camera.MockCameraManager
import com.example.werhouse_bot.model.*
import com.example.werhouse_bot.network.MockRobotNetworkService
import com.example.werhouse_bot.network.RobotRepository
import com.example.werhouse_bot.network.RobotRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RobotControlViewModel : ViewModel() {
    
    private val repository: RobotRepository = RobotRepositoryImpl(
        MockRobotNetworkService()
    )
    
    private val cameraManager = MockCameraManager()
    
    private val _uiState = MutableStateFlow(RobotControlUiState())
    val uiState: StateFlow<RobotControlUiState> = _uiState.asStateFlow()
    
    private val _cameraState = MutableStateFlow(CameraState())
    val cameraState: StateFlow<CameraState> = _cameraState.asStateFlow()
    
    init {
        observeRobotStatus()
        observeOperationResults()
        observeCameraFrames()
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
            val result = repository.startCameraStream()
            
            _cameraState.value = _cameraState.value.copy(
                isStreaming = result.success,
                errorMessage = result.errorMessage
            )
        }
    }
    
    fun stopCameraStream() {
        viewModelScope.launch {
            val result = repository.stopCameraStream()
            
            _cameraState.value = _cameraState.value.copy(
                isStreaming = false,
                errorMessage = result.errorMessage
            )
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
    
    private fun observeCameraFrames() {
        viewModelScope.launch {
            repository.getCameraFrameStream().collect { frame ->
                _cameraState.value = _cameraState.value.copy(
                    frameCount = frame.frameId,
                    isStreaming = frame.isConnected,
                    errorMessage = null
                )
            }
        }
    }
}
