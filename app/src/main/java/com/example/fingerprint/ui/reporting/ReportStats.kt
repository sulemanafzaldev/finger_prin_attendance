package com.example.fingerprint.ui.reporting

import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
data class ReportStats(
    val totalUsers: Int = 0,
    val totalScans: Int = 0,
    val successRate: Int = 0,
    val dailyEntries: List<com.github.mikephil.charting.data.BarEntry> = emptyList(),
    val chartLabels: List<String> = emptyList(),
    val recentAttendance: List<AttendanceEntity> = emptyList()
)