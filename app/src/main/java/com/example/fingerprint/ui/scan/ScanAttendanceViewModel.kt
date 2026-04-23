package com.example.fingerprint.ui.scan

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fingerprint.R
import dagger.hilt.android.lifecycle.HiltViewModel
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
import com.example.fingerprint.data.repository.AttendanceRepository
import com.example.fingerprint.di.AttendanceResult
import com.example.fingerprint.utils.Event
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject


@HiltViewModel
class ScanAttendanceViewModel @Inject constructor(
    private val attendanceRepository: AttendanceRepository,
    private val employeeDao: EmployeeDao
) : ViewModel() {

    private val _uiEvent = MutableLiveData<Event<AttendanceResult>>()
    val uiEvent: LiveData<Event<AttendanceResult>> = _uiEvent

    private val OFFICE_START_TIME = "09:15"

    fun handleAttendance(empId: String) {
        viewModelScope.launch {
            val user = withContext(Dispatchers.IO) { employeeDao.getUserByEmpId(empId) }

            if (user == null) {
                _uiEvent.value =
                    Event(AttendanceResult(false, messageResId = R.string.error_user_not_found))
                return@launch
            }

            val dateFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val todayDate = dateFormat.format(Date())
            val currentTime = timeFormat.format(Date())
            val nowMillis = System.currentTimeMillis()

            val todayAttendance = withContext(Dispatchers.IO) {
                attendanceRepository.getToday(user.empId, todayDate)
            }

            if (todayAttendance == null) {
                // --- SAHI COMPARISON LOGIC ---
                val calendar = java.util.Calendar.getInstance()
                val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY) // 24-hour format
                val currentMinute = calendar.get(java.util.Calendar.MINUTE)

                // Office Time: 09:15
                val officeHour = 9
                val officeMinute = 15

                // Agar ghanta 9 se zyada hai, YA ghanta 9 hai aur minute 15 se zyada hain
                val isLate =
                    (currentHour > officeHour) || (currentHour == officeHour && currentMinute > officeMinute)

                val dbStatus = if (isLate) "Late" else "Present"
                val statusResId = if (isLate) R.string.str_late else R.string.str_present

                withContext(Dispatchers.IO) {
                    attendanceRepository.markIn(
                        AttendanceEntity(
                            empId = user.empId,
                            fullName = user.fullName,
                            date = todayDate,
                            status = dbStatus,
                            timeIn = currentTime,
                            timeOut = "--",
                            timeInMillis = nowMillis,
                            timeOutMillis = 0L
                        )
                    )
                    employeeDao.markPresent(user.empId)
                }

                _uiEvent.value = Event(
                    AttendanceResult(
                        isSuccess = true,
                        messageResId = R.string.str_welcome_msg,
                        formatArgs = arrayOf(user.fullName, currentTime, statusResId)
                    )
                )

            } else {
                // --- CHECK OUT LOGIC ---
                val lastUpdate =
                    if (todayAttendance.timeOutMillis > 0) todayAttendance.timeOutMillis else todayAttendance.timeInMillis

                // 2 second ka gap same finger ke liye
                if ((nowMillis - lastUpdate) < 2000) {
                    _uiEvent.value = Event(
                        AttendanceResult(
                            false,
                            messageResId = R.string.error_wait_15_seconds
                        )
                    )
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    attendanceRepository.markOut(todayAttendance.id, currentTime, nowMillis)
                }

                _uiEvent.value = Event(
                    AttendanceResult(
                        isSuccess = true,
                        messageResId = R.string.str_goodbye_msg,
                        formatArgs = arrayOf(user.fullName, currentTime)
                    )
                )
            }
        }
    }
}