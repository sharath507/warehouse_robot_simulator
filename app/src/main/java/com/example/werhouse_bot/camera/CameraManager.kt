package com.example.werhouse_bot.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.flow.Flow

interface CameraManager {
    suspend fun startStreaming(): Boolean
    suspend fun stopStreaming(): Boolean
    fun getFrameStream(): Flow<CameraFrame>
    fun isStreaming(): Boolean
}

data class CameraFrame(
    val bitmap: Bitmap? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val frameId: Int = 0,
    val isConnected: Boolean = false,
    val errorMessage: String? = null
)
