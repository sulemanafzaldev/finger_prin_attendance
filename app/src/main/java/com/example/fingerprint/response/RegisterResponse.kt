package com.example.fingerprint.response

class RegisterResponse {
    var message: String? = null
    var user: UserData? = null
}

// UserData.java
class UserData {
    var empId: String? = null
    var fullName: String? = null
    var fingerprintTemplate: String? = null
    var _id: String? = null
    var createdAt: String? = null
}