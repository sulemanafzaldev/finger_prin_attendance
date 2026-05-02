package com.example.fingerprint.utils

import android.content.Context
import android.util.Base64
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.fingerprint.network.RetrofitClient
import com.example.fingerprint.data.local.AppDatabase

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getInstance(applicationContext)
        val employeeDao = db.employeeDao()

        val unsyncedUsers = employeeDao.getUnsyncedEmployees()

        val api = RetrofitClient.apiService

        return try {
            if (unsyncedUsers.isEmpty()) return Result.success()

            for (user in unsyncedUsers) {
                val templateBase64 = Base64.encodeToString(user.fingerprintTemplate, Base64.DEFAULT)

                val body = mapOf(
                    "empId" to user.empId,
                    "fullName" to user.fullName,
                    "fingerprintTemplate" to templateBase64
                )

                val response = api.registerUser(body).execute()

                if (response.isSuccessful) {
                    employeeDao.markAsSynced(user.empId)
                }
            }
            Result.success()
        } catch (e: Exception) {
            android.util.Log.e("SyncWorker", "Error: ${e.message}")
            Result.retry()
        }
    }
}