package com.example.werhouse_bot.network

import com.example.werhouse_bot.model.*
import kotlinx.coroutines.flow.Flow

interface RobotNetworkService {
    suspend fun sendTask(task: RobotTaskRequest): NetworkResponse<String>
    suspend fun sendCommand(command: RobotCommand): NetworkResponse<String>
    suspend fun getRobotStatus(): NetworkResponse<RobotStatusResponse>
    suspend fun startCameraStream(): NetworkResponse<String>
    suspend fun stopCameraStream(): NetworkResponse<String>
    fun getCameraFrameStream(): Flow<CameraFrameState>
    fun getStatusUpdates(): Flow<RobotStatusResponse>
    fun getOperationResults(): Flow<OperationResult>
}
