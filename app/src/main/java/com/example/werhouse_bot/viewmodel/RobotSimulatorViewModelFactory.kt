package com.example.werhouse_bot.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class RobotSimulatorViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RobotSimulatorViewModel::class.java)) {
            return RobotSimulatorViewModel(context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
