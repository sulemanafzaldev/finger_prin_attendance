package com.example.fingerprint.data

data class EmployeeDto(
    val empId: String,
    val fullName: String?,
    val department: String?,
    val phoneNumber: String?,
    val createdDate: String,
    val isPresent: Boolean,
    // Fingerprints  String (Base64)
    val fingerprintTemplate: String?,
    val fingerprintImage: String?
)