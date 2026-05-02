package com.example.fingerprint.data.repository

import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.EmployeeEntity
import com.example.fingerprint.data.local.db.attandece.AttendanceDao
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity
import com.example.fingerprint.utils.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject

class AttendanceRepository @Inject constructor(
    private val attendanceDao: AttendanceDao,
    private val employeeDao: EmployeeDao
) {

    fun getByEmpId(empId: String): List<AttendanceEntity> {
        return attendanceDao.getAttendanceByEmpId(empId)
    }

    fun getAllEmployeesSync(): List<EmployeeEntity> {
        return employeeDao.getAllEmployeesSync()
    }

    fun markIn(attendance: AttendanceEntity) {
        attendanceDao.insert(attendance)
    }

    fun getToday(empId: String, date: String): AttendanceEntity? {
        return attendanceDao.getTodayAttendance(empId, date)
    }

    fun markOut(
        id: Int,
        timeOut: String,
        timeOutMillis: Long
    ) {
        attendanceDao.updateTimeOut(id, timeOut, timeOutMillis)
    }

    fun getBetween(
        empId: String,
        startDate: String,
        endDate: String
    ): List<AttendanceEntity> {
        return attendanceDao.getAttendanceBetween(empId, startDate, endDate)
    }

    fun getTodayOnly(empId: String): List<AttendanceEntity> {
        val today = java.text.SimpleDateFormat(
            "dd-MM-yyyy",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        val record = attendanceDao.getTodayAttendance(empId, today)
        return if (record == null) emptyList() else listOf(record)
    }

    fun getByDate(empId: String, date: String): List<AttendanceEntity> {
        return attendanceDao.getByDate(empId, date)
    }

    suspend fun getAllAttendance(): List<AttendanceEntity> {
        return withContext(Dispatchers.IO) {
            attendanceDao.getAll()
        }
    }

    fun insert(attendance: AttendanceEntity) {
        attendanceDao.insert(attendance)
    }

    fun syncMissingAbsentsForAllEmployees() {

        val employees = employeeDao.getAllEmployeesSync()
        val yesterday = DateUtils.getYesterdayDate()

        employees.forEach { emp ->

            val records = attendanceDao.getAttendanceByEmpId(emp.empId)
            if (records.isEmpty()) return@forEach

            val existingDates = records.map { it.date }.toHashSet()

            val firstDate = records.minByOrNull {
                DateUtils.parseDate(it.date)?.time ?: Long.MAX_VALUE
            }?.date ?: return@forEach

            val allDates = DateUtils.getDatesBetween(firstDate, yesterday)

            allDates.forEach inner@{ date ->

                val parsed = DateUtils.parseDate(date) ?: return@inner

                val cal = Calendar.getInstance()
                cal.time = parsed

                if (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) return@inner

                if (!existingDates.contains(date)) {

                    attendanceDao.insert(
                        AttendanceEntity(
                            empId = emp.empId,
                            fullName = emp.fullName,
                            date = date,
                            status = "Absent",
                            timeIn = "--",
                            timeOut = "--",
                            timeInMillis = 0L,
                            timeOutMillis = 0L
                        )
                    )
                }
            }
        }
    }

    //sundday check
    fun markDailyAbsents(today: String) {

        val parsedDate = DateUtils.parseDate(today)
        val cal = java.util.Calendar.getInstance()
        cal.time = parsedDate!!

        val dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK)

        // Sunday skip
        if (dayOfWeek == java.util.Calendar.SUNDAY) return

        val employees = employeeDao.getAllEmployeesSync()

        employees.forEach { emp ->

            val existing = attendanceDao.getTodayAttendance(emp.empId, today)

            if (existing == null) {
                attendanceDao.insert(
                    AttendanceEntity(
                        empId = emp.empId,
                        fullName = emp.fullName,
                        date = today,
                        status = "Absent",
                        timeIn = "--",
                        timeOut = "--",
                        timeInMillis = 0L,
                        timeOutMillis = 0L
                    )
                )
            }
        }
    }
}
