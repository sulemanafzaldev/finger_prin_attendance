package com.example.fingerprint.data.local.db.attandece

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val empId: String,
    val fullName: String,
    val date: String,
    val status: String,      // Present / Late / Absent
    val timeIn: String,      // 09:32 AM
    val timeOut: String,    // empty ya 06:10 PM
    val timeInMillis: Long = 0L,
    val timeOutMillis: Long = 0L
)
