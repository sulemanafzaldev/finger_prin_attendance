package com.example.fingerprint.ui.reporting

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.attandece.AttendanceDao
import com.github.mikephil.charting.data.Entry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReportingViewModel @Inject constructor(
    private val employeeDao: EmployeeDao,
    private val attendanceDao: AttendanceDao
) : ViewModel() {

    private val _reportStats = MutableLiveData<ReportStats>()
    val reportStats: LiveData<ReportStats> = _reportStats

    fun loadReportData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val usersCount = employeeDao.getCount()
                val allAttendance = attendanceDao.getAll()
                val scansCount = allAttendance.size

                val successCount = allAttendance.count {
                    it.status.lowercase() == "present" || it.status.lowercase() == "late"
                }
                val rate = if (scansCount > 0) (successCount * 100) / scansCount else 0

                // 📊 4. Prepare BarChart Data (Last 7 Days)
                val groupedData = allAttendance
                    .groupBy { it.date }
                    .mapValues { it.value.size.toFloat() }
                    .entries
                    .sortedBy { it.key }
                    .takeLast(7)

                val labels = groupedData.map { it.key }
                val barEntries = groupedData.mapIndexed { index, entry ->
                    com.github.mikephil.charting.data.BarEntry(index.toFloat(), entry.value)
                }

                val recentScans = allAttendance.take(15)

                _reportStats.postValue(
                    ReportStats(
                        totalUsers = usersCount,
                        totalScans = scansCount,
                        successRate = rate,
                        dailyEntries = barEntries,
                        chartLabels = labels,
                        recentAttendance = recentScans
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}