package com.example.fingerprint.utils

sealed class StateManager {
    object Loading : StateManager()
    data class Success(val role: String) : StateManager()
    data class Error(val message: String) : StateManager()

}