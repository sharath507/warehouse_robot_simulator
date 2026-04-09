package com.example.werhouse_bot.model

enum class RobotOperationStatus {
    IDLE,
    MOVING_TO_PICK,
    CAPTURING_IMAGE,
    PROCESSING_OCR,
    VERIFYING_PACKAGE,
    PICKING_PACKAGE,
    MOVING_TO_DESTINATION,
    PLACING_PACKAGE,
    RETURNING_HOME,
    COMPLETED,
    ABORTED,
    ERROR
}

enum class PackageMatchStatus {
    MATCH,
    NO_MATCH,
    PROCESSING,
    ERROR
}

enum class DamageStatus {
    UNDETECTED,
    DETECTED,
    PROCESSING,
    ERROR
}

data class RobotTaskRequest(
    val packageNumber: String,
    val pickLocation: String,
    val destinationLocation: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class RobotStatusResponse(
    val robotId: String,
    val operationStatus: RobotOperationStatus,
    val currentLocation: String,
    val targetLocation: String?,
    val batteryLevel: Int,
    val timestamp: Long = System.currentTimeMillis()
)

data class CameraFrameState(
    val frameData: ByteArray? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val frameId: Int = 0,
    val isConnected: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as CameraFrameState

        if (frameData != null) {
            if (other.frameData == null) return false
            if (!frameData.contentEquals(other.frameData)) return false
        } else if (other.frameData != null) return false
        if (timestamp != other.timestamp) return false
        if (frameId != other.frameId) return false
        if (isConnected != other.isConnected) return false

        return true
    }

    override fun hashCode(): Int {
        var result = frameData?.contentHashCode() ?: 0
        result = 31 * result + timestamp.hashCode()
        result = 31 * result + frameId
        result = 31 * result + isConnected.hashCode()
        return result
    }
}

data class OCRResult(
    val extractedPackageNumber: String,
    val confidence: Float,
    val processingTimeMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class PackageVerificationResult(
    val requestedPackageNumber: String,
    val detectedPackageNumber: String,
    val matchStatus: PackageMatchStatus,
    val damageStatus: DamageStatus,
    val timestamp: Long = System.currentTimeMillis()
)

data class OperationResult(
    val success: Boolean,
    val finalStatusFlag: Int, // 0 for failure, 1 for success
    val packageVerification: PackageVerificationResult?,
    val finalLocation: String,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class RobotCommand(
    val commandType: CommandType,
    val parameters: Map<String, String> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis()
)

enum class CommandType {
    START_TASK,
    ABORT_TASK,
    RETURN_HOME,
    UPDATE_PICK_LOCATION,
    UPDATE_DESTINATION_LOCATION,
    GET_STATUS,
    START_CAMERA_STREAM,
    STOP_CAMERA_STREAM
}

data class NetworkResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val errorMessage: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
