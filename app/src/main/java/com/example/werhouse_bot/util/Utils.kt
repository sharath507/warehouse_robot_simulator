package com.example.werhouse_bot.util

object Constants {
    // Network Constants
    const val DEFAULT_ROBOT_IP = "192.168.1.100"
    const val DEFAULT_ROBOT_PORT = 8080
    const val WEBSOCKET_ENDPOINT = "ws://$DEFAULT_ROBOT_IP:$DEFAULT_ROBOT_PORT/ws"
    const val HTTP_BASE_URL = "http://$DEFAULT_ROBOT_IP:$DEFAULT_ROBOT_PORT/api"
    
    // Camera Constants
    const val CAMERA_FRAME_RATE = 10 // FPS
    const val CAMERA_FRAME_WIDTH = 640
    const val CAMERA_FRAME_HEIGHT = 480
    const val CAMERA_QUALITY = 70 // JPEG quality 0-100
    
    // UI Constants
    const val ANIMATION_DURATION_MS = 300L
    const val DEBOUNCE_DELAY_MS = 500L
    
    // Validation Constants
    const val MIN_PACKAGE_NUMBER_LENGTH = 3
    const val MAX_PACKAGE_NUMBER_LENGTH = 20
    const val MIN_LOCATION_LENGTH = 1
    const val MAX_LOCATION_LENGTH = 10
    
    // Mock Constants
    const val MOCK_RESPONSE_DELAY_MS = 1000L
    const val MOCK_OCR_SUCCESS_RATE = 0.8f
    const val MOCK_BATTERY_MIN = 20
    const val MOCK_BATTERY_MAX = 100
}

object ValidationUtils {
    
    fun isValidPackageNumber(packageNumber: String): Boolean {
        return packageNumber.length in Constants.MIN_PACKAGE_NUMBER_LENGTH..Constants.MAX_PACKAGE_NUMBER_LENGTH &&
               packageNumber.isNotBlank()
    }
    
    fun isValidLocation(location: String): Boolean {
        return location.length in Constants.MIN_LOCATION_LENGTH..Constants.MAX_LOCATION_LENGTH &&
               location.isNotBlank()
    }
    
    fun isValidTaskInput(
        packageNumber: String,
        pickLocation: String,
        destinationLocation: String
    ): ValidationResult {
        val errors = mutableListOf<String>()
        
        if (!isValidPackageNumber(packageNumber)) {
            errors.add("Package number must be ${Constants.MIN_PACKAGE_NUMBER_LENGTH}-${Constants.MAX_PACKAGE_NUMBER_LENGTH} characters")
        }
        
        if (!isValidLocation(pickLocation)) {
            errors.add("Pick location must be ${Constants.MIN_LOCATION_LENGTH}-${Constants.MAX_LOCATION_LENGTH} characters")
        }
        
        if (!isValidLocation(destinationLocation)) {
            errors.add("Destination location must be ${Constants.MIN_LOCATION_LENGTH}-${Constants.MAX_LOCATION_LENGTH} characters")
        }
        
        if (pickLocation.equals(destinationLocation, ignoreCase = true)) {
            errors.add("Pick and destination locations must be different")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }
}

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String>
)

object FormatUtils {
    
    fun formatTimestamp(timestamp: Long): String {
        val date = java.util.Date(timestamp)
        val format = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
        return format.format(date)
    }
    
    fun formatDuration(startTime: Long, endTime: Long): String {
        val duration = endTime - startTime
        val seconds = duration / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        
        return when {
            hours > 0 -> "${hours}h ${minutes % 60}m ${seconds % 60}s"
            minutes > 0 -> "${minutes}m ${seconds % 60}s"
            else -> "${seconds}s"
        }
    }
    
    fun formatBatteryLevel(level: Int): String {
        return "$level%"
    }
    
    fun getBatteryColor(level: Int): androidx.compose.ui.graphics.Color {
        return when {
            level > 50 -> androidx.compose.ui.graphics.Color.Green
            level > 20 -> androidx.compose.ui.graphics.Color(0xFFFF9800)
            else -> androidx.compose.ui.graphics.Color.Red
        }
    }
}

object PermissionUtils {
    
    const val CAMERA_PERMISSION = android.Manifest.permission.CAMERA
    const val INTERNET_PERMISSION = android.Manifest.permission.INTERNET
    const val NETWORK_STATE_PERMISSION = android.Manifest.permission.ACCESS_NETWORK_STATE
    const val WIFI_STATE_PERMISSION = android.Manifest.permission.ACCESS_WIFI_STATE
    
    val REQUIRED_PERMISSIONS = arrayOf(
        CAMERA_PERMISSION,
        INTERNET_PERMISSION,
        NETWORK_STATE_PERMISSION,
        WIFI_STATE_PERMISSION
    )
}

object LogUtils {
    
    private const val TAG_PREFIX = "WarehouseBot"
    
    fun d(tag: String, message: String) {
        android.util.Log.d("$TAG_PREFIX:$tag", message)
    }
    
    fun i(tag: String, message: String) {
        android.util.Log.i("$TAG_PREFIX:$tag", message)
    }
    
    fun w(tag: String, message: String) {
        android.util.Log.w("$TAG_PREFIX:$tag", message)
    }
    
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            android.util.Log.e("$TAG_PREFIX:$tag", message, throwable)
        } else {
            android.util.Log.e("$TAG_PREFIX:$tag", message)
        }
    }
}
