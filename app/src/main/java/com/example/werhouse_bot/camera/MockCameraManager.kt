package com.example.werhouse_bot.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import java.text.SimpleDateFormat
import java.util.Date
import com.example.werhouse_bot.model.CameraFrameState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class MockCameraManager : CameraManager {
    
    private val _frameStream = MutableSharedFlow<CameraFrame>()
    private var isStreaming = false
    private val frameId = AtomicInteger(0)
    
    override suspend fun startStreaming(): Boolean {
        if (!isStreaming) {
            isStreaming = true
            startMockFrameGeneration()
            return true
        }
        return false
    }
    
    override suspend fun stopStreaming(): Boolean {
        isStreaming = false
        return true
    }
    
    override fun getFrameStream(): Flow<CameraFrame> = _frameStream.asSharedFlow()
    
    override fun isStreaming(): Boolean = isStreaming
    
    private fun startMockFrameGeneration() {
        CoroutineScope(Dispatchers.IO).launch {
            while (isStreaming) {
                val frame = generateMockFrame()
                _frameStream.emit(frame)
                
                // Generate frames at 5 FPS (200ms intervals) for more stable display
                kotlinx.coroutines.delay(200)
            }
        }
    }
    
    private fun generateMockFrame(): CameraFrame {
        val frameNumber = frameId.incrementAndGet()
        val timestamp = System.currentTimeMillis()
        
        // Simulate different camera scenes
        val sceneType = frameNumber % 5
        val description = when (sceneType) {
            0 -> "Warehouse Aisle 1 - Clear"
            1 -> "Warehouse Aisle 2 - Package Detected"
            2 -> "Loading Dock - Ready"
            3 -> "Storage Area - Scanning"
            4 -> "Charging Station - Low Battery"
            else -> "Camera Active"
        }
        
        return try {
            val bitmap = createMockBitmap()
            CameraFrame(
                bitmap = bitmap,
                timestamp = timestamp,
                frameId = frameNumber,
                isConnected = true,
                errorMessage = null
            )
        } catch (e: Exception) {
            CameraFrame(
                bitmap = null,
                timestamp = timestamp,
                frameId = frameNumber,
                isConnected = false,
                errorMessage = "Frame generation failed: ${e.message}"
            )
        }
    }
    
    private fun createMockBitmap(): Bitmap {
        val width = 640
        val height = 480
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        val paint = Paint()
        val frameNum = frameId.get()
        
        // Solid dark background (warehouse floor)
        paint.color = Color.rgb(40, 40, 50)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        
        // Draw large rectangles as storage racks (solid colors)
        paint.color = Color.rgb(100, 100, 120)
        canvas.drawRect(50f, 50f, 150f, 400f, paint)  // Rack 1
        canvas.drawRect(200f, 50f, 300f, 400f, paint) // Rack 2
        canvas.drawRect(350f, 50f, 450f, 400f, paint) // Rack 3
        canvas.drawRect(500f, 50f, 600f, 400f, paint) // Rack 4
        
        // Draw horizontal lines as shelf levels
        paint.color = Color.rgb(80, 80, 100)
        paint.strokeWidth = 5f
        for (y in listOf(150f, 250f, 350f)) {
            canvas.drawLine(50f, y, 600f, y, paint)
        }
        
        // Draw packages (solid orange boxes)
        paint.color = Color.rgb(255, 165, 0)
        val offset = ((frameNum * 3) % 30).toInt()
        canvas.drawRect(60f + offset, 160f, 140f + offset, 190f, paint)
        canvas.drawRect(210f - offset, 260f, 290f - offset, 290f, paint)
        canvas.drawRect(410f + offset, 360f, 490f + offset, 390f, paint)
        
        // Draw robot (solid blue rectangle)
        val robotX = 300 + ((frameNum % 10) - 5)
        paint.color = Color.rgb(0, 100, 200)
        canvas.drawRect(robotX.toFloat(), 420f, (robotX + 40).toFloat(), 470f, paint)
        
        // Robot head (solid circle)
        paint.color = Color.rgb(0, 80, 180)
        canvas.drawCircle((robotX + 20).toFloat(), 405f, 15f, paint)
        
        // Camera info text (large, clear text)
        paint.color = Color.WHITE
        paint.textSize = 32f
        paint.style = Paint.Style.FILL
        canvas.drawText("CAM-01", 10f, 40f, paint)
        
        paint.textSize = 24f
        canvas.drawText("Frame: $frameNum", 10f, 75f, paint)
        
        // Draw timestamp
        val timeStr = SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(Date())
        canvas.drawText(timeStr, width - 180f, 40f, paint)
        
        // Draw REC indicator (red circle)
        paint.color = Color.RED
        canvas.drawCircle(width - 30f, 60f, 10f, paint)
        
        paint.color = Color.WHITE
        paint.textSize = 16f
        canvas.drawText("REC", width - 100f, 65f, paint)
        
        return bitmap
    }
}

class RobotCameraManager(
    private val onFrameReceived: (CameraFrameState) -> Unit
) {
    
    private val mockCameraManager = MockCameraManager()
    
    suspend fun startStreaming(): Boolean {
        return mockCameraManager.startStreaming()
    }
    
    suspend fun stopStreaming(): Boolean {
        return mockCameraManager.stopStreaming()
    }
    
    fun getFrameStream(): Flow<CameraFrame> {
        return mockCameraManager.getFrameStream()
    }
    
    fun isStreaming(): Boolean {
        return mockCameraManager.isStreaming()
    }
    
    fun convertToFrameState(cameraFrame: CameraFrame): CameraFrameState {
        return CameraFrameState(
            frameData = bitmapToByteArray(cameraFrame.bitmap),
            timestamp = cameraFrame.timestamp,
            frameId = cameraFrame.frameId,
            isConnected = cameraFrame.isConnected
        )
    }
    
    private fun bitmapToByteArray(bitmap: Bitmap?): ByteArray? {
        if (bitmap == null) return null
        
        // Simplified conversion - in real implementation would use proper compression
        val size = bitmap.byteCount
        val buffer = ByteArray(size)
        bitmap.copyPixelsToBuffer(java.nio.ByteBuffer.wrap(buffer))
        return buffer
    }
}
