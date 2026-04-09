package com.example.werhouse_bot.network

import com.example.werhouse_bot.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class MockRobotNetworkService : RobotNetworkService {
    
    private val _cameraFrameStream = MutableSharedFlow<CameraFrameState>()
    private val _statusUpdates = MutableSharedFlow<RobotStatusResponse>()
    private val _operationResults = MutableSharedFlow<OperationResult>()
    
    private var isStreaming = false
    private var currentTask: RobotTaskRequest? = null
    private val frameId = AtomicInteger(0)
    private val mutex = Mutex()
    
    companion object {
        private const val ROBOT_ID = "WR-001"
        private const val HOME_LOCATION = "HOME"
        private val LOCATIONS = listOf("A1", "A2", "B1", "B2", "C1", "C2", "HOME")
    }
    
    override suspend fun sendTask(task: RobotTaskRequest): NetworkResponse<String> {
        println("📦 MockRobotNetworkService.sendTask called: ${task.packageNumber}")
        return mutex.withLock {
            try {
                currentTask = task
                println("📦 Starting task simulation")
                simulateTaskExecution(task)
                println("📦 Task simulation completed successfully")
                NetworkResponse(success = true, data = "Task started successfully")
            } catch (e: Exception) {
                println("📦 Task simulation failed: ${e.message}")
                e.printStackTrace()
                NetworkResponse(success = false, errorMessage = e.message)
            }
        }
    }
    
    override suspend fun sendCommand(command: RobotCommand): NetworkResponse<String> {
        return when (command.commandType) {
            CommandType.ABORT_TASK -> {
                simulateAbort()
                NetworkResponse(success = true, data = "Abort command sent")
            }
            CommandType.RETURN_HOME -> {
                simulateReturnHome()
                NetworkResponse(success = true, data = "Return home command sent")
            }
            CommandType.GET_STATUS -> {
                val status = generateMockStatus()
                _statusUpdates.emit(status)
                NetworkResponse(success = true, data = "Status retrieved")
            }
            else -> NetworkResponse(success = false, errorMessage = "Command not implemented in mock")
        }
    }
    
    override suspend fun getRobotStatus(): NetworkResponse<RobotStatusResponse> {
        val status = generateMockStatus()
        return NetworkResponse(success = true, data = status)
    }
    
    override suspend fun startCameraStream(): NetworkResponse<String> {
        return mutex.withLock {
            if (!isStreaming) {
                isStreaming = true
                startMockCameraStream()
                NetworkResponse(success = true, data = "Camera stream started")
            } else {
                NetworkResponse(success = false, errorMessage = "Camera already streaming")
            }
        }
    }
    
    override suspend fun stopCameraStream(): NetworkResponse<String> {
        return mutex.withLock {
            isStreaming = false
            NetworkResponse(success = true, data = "Camera stream stopped")
        }
    }
    
    override fun getCameraFrameStream(): Flow<CameraFrameState> = _cameraFrameStream.asSharedFlow()
    
    override fun getStatusUpdates(): Flow<RobotStatusResponse> = _statusUpdates.asSharedFlow()
    
    override fun getOperationResults(): Flow<OperationResult> = _operationResults.asSharedFlow()
    
    private suspend fun simulateTaskExecution(task: RobotTaskRequest) {
        // Moving to pick location
        emitStatus(RobotOperationStatus.MOVING_TO_PICK, task.pickLocation)
        delay(3000)
        
        // Capturing image
        emitStatus(RobotOperationStatus.CAPTURING_IMAGE, task.pickLocation)
        delay(2000)
        
        // Processing OCR
        emitStatus(RobotOperationStatus.PROCESSING_OCR, task.pickLocation)
        delay(2500)
        
        // Verifying package
        emitStatus(RobotOperationStatus.VERIFYING_PACKAGE, task.pickLocation)
        delay(1500)
        
        val ocrResult = generateMockOCRResult(task.packageNumber)
        val verificationResult = PackageVerificationResult(
            requestedPackageNumber = task.packageNumber,
            detectedPackageNumber = ocrResult.extractedPackageNumber,
            matchStatus = if (ocrResult.extractedPackageNumber == task.packageNumber) 
                PackageMatchStatus.MATCH else PackageMatchStatus.NO_MATCH,
            damageStatus = if (Random.nextBoolean()) DamageStatus.UNDETECTED else DamageStatus.DETECTED
        )
        
        // If package matches, proceed with picking and placing
        if (verificationResult.matchStatus == PackageMatchStatus.MATCH) {
            // Picking package
            emitStatus(RobotOperationStatus.PICKING_PACKAGE, task.pickLocation)
            delay(2000)
            
            // Moving to destination
            emitStatus(RobotOperationStatus.MOVING_TO_DESTINATION, task.destinationLocation)
            delay(3000)
            
            // Placing package
            emitStatus(RobotOperationStatus.PLACING_PACKAGE, task.destinationLocation)
            delay(2000)
            
            // Operation completed
            emitStatus(RobotOperationStatus.COMPLETED, task.destinationLocation)
            
            val operationResult = OperationResult(
                success = true,
                finalStatusFlag = 1,
                packageVerification = verificationResult,
                finalLocation = task.destinationLocation
            )
            _operationResults.emit(operationResult)
        } else {
            // Package doesn't match, abort and return home
            emitStatus(RobotOperationStatus.ABORTED, task.pickLocation)
            delay(1000)
            emitStatus(RobotOperationStatus.RETURNING_HOME, HOME_LOCATION)
            delay(2000)
            emitStatus(RobotOperationStatus.IDLE, HOME_LOCATION)
            
            val operationResult = OperationResult(
                success = false,
                finalStatusFlag = 0,
                packageVerification = verificationResult,
                finalLocation = HOME_LOCATION,
                errorMessage = "Package number mismatch"
            )
            _operationResults.emit(operationResult)
        }
    }
    
    private suspend fun simulateAbort() {
        emitStatus(RobotOperationStatus.ABORTED, generateMockStatus().currentLocation)
        delay(1000)
        emitStatus(RobotOperationStatus.RETURNING_HOME, HOME_LOCATION)
        delay(2000)
        emitStatus(RobotOperationStatus.IDLE, HOME_LOCATION)
    }
    
    private suspend fun simulateReturnHome() {
        emitStatus(RobotOperationStatus.RETURNING_HOME, HOME_LOCATION)
        delay(2000)
        emitStatus(RobotOperationStatus.IDLE, HOME_LOCATION)
    }
    
    private suspend fun emitStatus(status: RobotOperationStatus, location: String) {
        val statusResponse = RobotStatusResponse(
            robotId = ROBOT_ID,
            operationStatus = status,
            currentLocation = location,
            targetLocation = currentTask?.destinationLocation,
            batteryLevel = Random.nextInt(20, 100)
        )
        _statusUpdates.emit(statusResponse)
    }
    
    private fun generateMockStatus(): RobotStatusResponse {
        return RobotStatusResponse(
            robotId = ROBOT_ID,
            operationStatus = RobotOperationStatus.IDLE,
            currentLocation = HOME_LOCATION,
            targetLocation = null,
            batteryLevel = Random.nextInt(20, 100)
        )
    }
    
    private fun generateMockOCRResult(requestedNumber: String): OCRResult {
        // 80% chance of correct OCR for demo purposes
        val detectedNumber = if (Random.nextFloat() < 0.8f) {
            requestedNumber
        } else {
            "PKG-${Random.nextInt(1000, 9999)}"
        }
        
        return OCRResult(
            extractedPackageNumber = detectedNumber,
            confidence = Random.nextFloat() * 0.3f + 0.7f, // 0.7 to 1.0
            processingTimeMs = Random.nextLong(500, 2000)
        )
    }
    
    private fun startMockCameraStream() {
        kotlinx.coroutines.GlobalScope.launch {
            while (isStreaming) {
                delay(100) // 10 FPS
                val frameState = CameraFrameState(
                    frameData = generateMockFrameData(),
                    timestamp = System.currentTimeMillis(),
                    frameId = frameId.incrementAndGet(),
                    isConnected = true
                )
                _cameraFrameStream.emit(frameState)
            }
        }
    }
    
    private fun generateMockFrameData(): ByteArray {
        // Generate mock image data (simplified for demo)
        return ByteArray(1024) { Random.nextInt(0, 256).toByte() }
    }
}
