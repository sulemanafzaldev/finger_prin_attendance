package com.example.fingerprint.data

data class EmployeeDto(
    val empId: String,
    val fullName: String?,
    val department: String?,
    val phoneNumber: String?,
    val createdDate: String,
    val isPresent: Boolean,
    // Fingerprints ko String (Base64) mein bhejna hai
    val fingerprintTemplate: String?,
    val fingerprintImage: String?
)