package com.example.fingerprint.ui.regsiter

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.*
import com.example.fingerprint.utils.SyncWorker
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.EmployeeEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val employeeDao: EmployeeDao,
    private val application: Application
) : ViewModel() {

    val totalEmployees: LiveData<Int> = employeeDao.getEmployeeCountLiveData()

    fun register(
        empId: String,
        fullName: String,
        template: ByteArray,
        image: ByteArray?,
        date: String,
        phoneNumber: String,
        department: String,
        role: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            // Now including phoneNumber and department in the EmployeeEntity
            val entity = EmployeeEntity(
                empId, fullName, template, image, date, false, phoneNumber, department, role
            )
            employeeDao.insert(entity)

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val syncRequest = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(application).enqueueUniqueWork(
                "RegistrationSync",
                ExistingWorkPolicy.APPEND,
                syncRequest
            )

            withContext(Dispatchers.Main) {
                onDone()
            }
        }
    }
}