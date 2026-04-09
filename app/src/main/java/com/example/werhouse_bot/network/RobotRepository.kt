package com.example.werhouse_bot.network

import com.example.werhouse_bot.model.*
import kotlinx.coroutines.flow.Flow

interface RobotRepository {
    suspend fun sendTask(task: RobotTaskRequest): NetworkResponse<String>
    suspend fun abortTask(): NetworkResponse<String>
    suspend fun returnHome(): NetworkResponse<String>
    suspend fun getRobotStatus(): NetworkResponse<RobotStatusResponse>
    suspend fun startCameraStream(): NetworkResponse<String>
    suspend fun stopCameraStream(): NetworkResponse<String>
    fun getCameraFrameStream(): Flow<CameraFrameState>
    fun getStatusUpdates(): Flow<RobotStatusResponse>
    fun getOperationResults(): Flow<OperationResult>
}

class RobotRepositoryImpl(
    private val networkService: RobotNetworkService
) : RobotRepository {
    
    override suspend fun sendTask(task: RobotTaskRequest): NetworkResponse<String> {
        return networkService.sendTask(task)
    }
    
    override suspend fun abortTask(): NetworkResponse<String> {
        return networkService.sendCommand(
            RobotCommand(CommandType.ABORT_TASK)
        )
    }
    
    override suspend fun returnHome(): NetworkResponse<String> {
        return networkService.sendCommand(
            RobotCommand(CommandType.RETURN_HOME)
        )
    }
    
    override suspend fun getRobotStatus(): NetworkResponse<RobotStatusResponse> {
        return networkService.getRobotStatus()
    }
    
    override suspend fun startCameraStream(): NetworkResponse<String> {
        return networkService.startCameraStream()
    }
    
    override suspend fun stopCameraStream(): NetworkResponse<String> {
        return networkService.stopCameraStream()
    }
    
    override fun getCameraFrameStream(): Flow<CameraFrameState> {
        return networkService.getCameraFrameStream()
    }
    
    override fun getStatusUpdates(): Flow<RobotStatusResponse> {
        return networkService.getStatusUpdates()
    }
    
    override fun getOperationResults(): Flow<OperationResult> {
        return networkService.getOperationResults()
    }
}
