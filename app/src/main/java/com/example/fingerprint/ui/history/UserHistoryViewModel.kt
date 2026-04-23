package com.example.fingerprint.ui.history

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fingerprint.utils.DateUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
import com.example.fingerprint.data.repository.AttendanceRepository
import com.example.fingerprint.utils.ExcelExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserHistoryViewModel @Inject constructor(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val _history = MutableLiveData<List<AttendanceEntity>>()
    val history: LiveData<List<AttendanceEntity>> = _history

    private val _userInfo = MutableLiveData<AttendanceEntity?>()
    val userInfo: LiveData<AttendanceEntity?> = _userInfo

  /*  fun loadHistory(empId: String) {
        viewModelScope.launch {
            val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                repository.getByEmpId(empId)
            }
            _history.value = list

            if (list.isNotEmpty()) {
                _userInfo.value = list[0]
            }
        }*/

  fun loadHistory(empId: String) {
      viewModelScope.launch {
          val list = kotlinx.coroutines.withContext(Dispatchers.IO) {
              repository.syncMissingAbsentsForAllEmployees()

              repository.getByEmpId(empId).sortedByDescending {
                  DateUtils.parseDate(it.date)?.time ?: 0L
              }
          }

          _history.value = list

          if (list.isNotEmpty()) {
              _userInfo.value = list.firstOrNull { it.date == DateUtils.getTodayDate() } ?: list[0]
          }
  }
        /*  fun loadHistory(empId: String) {
        viewModelScope.launch {

            val list = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                repository.getByEmpId(empId)
            }

            _history.value = list
        }*/
    }

    fun loadWeekly(empId: String) {
        viewModelScope.launch {
            val (start, end) = DateUtils.getCurrentWeek()
            val list = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                repository.getBetween(empId, start, end)
            }
            _history.value = list
        }
    }

    fun loadMonthly(empId: String) {
        viewModelScope.launch {
            val (start, end) = DateUtils.getCurrentMonth()
            val list = kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO
            ) {
                repository.getBetween(empId, start, end)
            }
            _history.value = list
        }
    }

    fun loadToday(empId: String) {
        viewModelScope.launch {

            val list = kotlinx.coroutines.withContext(
                Dispatchers.IO
            ) {
                repository.getTodayOnly(empId)
            }

            _history.value = list
        }
    }

    fun loadAbsents(empId: String) {
        viewModelScope.launch {
            val list = kotlinx.coroutines.withContext(Dispatchers.IO) {
                repository.getByEmpId(empId).filter {
                    it.status.equals("Absent", ignoreCase = true)
                }
            }
            _history.value = list
        }
    }

    fun loadByDate(empId: String, date: String) {
        viewModelScope.launch {
            val list = kotlinx.coroutines.withContext(
                Dispatchers.IO
            ) {
                repository.getByDate(empId, date)
            }
            _history.value = list
        }
    }

    fun exportAllAttendanceToExcel(context: Context) {
        viewModelScope.launch {
            val allData = kotlinx.coroutines.withContext(Dispatchers.IO) {
                repository.getAllAttendance()
            }
            ExcelExporter.exportAttendanceToExcel(context, allData)
        }

    }

    fun exportAllUserToExcel(context: Context) {
        viewModelScope.launch {
            val allData = kotlinx.coroutines.withContext(Dispatchers.IO) {
                repository.getAllAttendance()
            }
            ExcelExporter.exportAttendanceToExcel(context, allData)
        }

    }
    fun syncAbsents() {
        viewModelScope.launch(Dispatchers.IO) {

            val today = DateUtils.getTodayDate()

            val currentHour = java.util.Calendar.getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY)

            if (currentHour < 18) return@launch

            repository.markDailyAbsents(today)

            val updatedList = repository.getAllAttendance()
            _history.postValue(updatedList)
        }
    }
   /* fun syncAbsents() {
        viewModelScope.launch(Dispatchers.IO) {

            val today = DateUtils.getTodayDate()

            val currentHour = java.util.Calendar.getInstance()
                .get(java.util.Calendar.HOUR_OF_DAY)

            if (currentHour < 18) return@launch

            repository.markDailyAbsents(today)

            val updatedList = repository.getAllAttendance()
            _history.postValue(updatedList)
        }
    }*/

}