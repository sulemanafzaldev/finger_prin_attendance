package com.example.fingerprint.utils

import android.content.Context
import android.util.Base64
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fingerprint.api.ApiService
import com.example.fingerprint.data.EmployeeDto
import com.example.fingerprint.data.local.db.EmployeeDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class SyncDataWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val employeeDao: EmployeeDao,
    private val apiService: ApiService
    // yahan baad mein attendanceDao, deviceLogDao, fingerprintDao bhi inject karo
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            syncUsers()

            // same pattern:
            // syncAttendance()
            // syncFingerprintData()
            // syncDeviceLogs()

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun syncUsers() {
        val unsynced = employeeDao.getUnsyncedEmployees()
        if (unsynced.isEmpty()) return

        val dtoList = unsynced.map { entity ->
            EmployeeDto(
                empId = entity.empId,
                fullName = entity.fullName,
                department = entity.department,
                phoneNumber = entity.phoneNumber,
                createdDate = entity.createdDate,
                isPresent = entity.isPresent,
                fingerprintTemplate = entity.fingerprintTemplate?.let {
                    Base64.encodeToString(it, Base64.NO_WRAP)
                },
                fingerprintImage = entity.fingerprintImage?.let {
                    Base64.encodeToString(it, Base64.NO_WRAP)
                }
            )
        }

        val response = apiService.syncUsers(dtoList)

        if (response.isSuccessful) {
            unsynced.forEach { employeeDao.markAsSynced(it.empId) }
        } else {
            throw Exception("User sync failed")
        }
    }
}


/*
package com.example.fingerprint.utils

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fingerprint.api.ApiService
import com.example.fingerprint.data.EmployeeDto
import com.example.fingerprint.data.local.db.EmployeeDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Base64

@HiltWorker
class SyncDataWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val employeeDao: EmployeeDao,
    private val apiService: ApiService
) : CoroutineWorker(context, params) {

    // ... worker class ke andar
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val unsynced = employeeDao.getUnsyncedEmployees()
            if (unsynced.isEmpty()) return@withContext Result.success()

            // Entity ko DTO mein convert karein
            val dtoList = unsynced.map { entity ->
                EmployeeDto(
                    empId = entity.empId,
                    fullName = entity.fullName,
                    department = entity.department,
                    phoneNumber = entity.phoneNumber,
                    createdDate = entity.createdDate,
                    isPresent = entity.isPresent,
                    // Byte Array ko Base64 String mein convert karna:
                    fingerprintTemplate = entity.fingerprintTemplate?.let {
                        Base64.encodeToString(it, Base64.NO_WRAP)
                    },
                    fingerprintImage = entity.fingerprintImage?.let {
                        Base64.encodeToString(it, Base64.NO_WRAP)
                    }
                )
            }

            // Ab dtoList bhejein
            val response = apiService.syncUsers(dtoList)

            if (response.isSuccessful) {
                unsynced.forEach { employeeDao.markAsSynced(it.empId) }
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}*/
