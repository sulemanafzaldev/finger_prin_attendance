package com.example.fingerprint.di

data class AttendanceResult(
    val isSuccess: Boolean,
    val message: String? = null,
    val messageResId: Int? = null,
    val formatArgs: Array<Any>? = null
)