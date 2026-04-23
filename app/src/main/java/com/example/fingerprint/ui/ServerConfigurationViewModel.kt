package com.example.fingerprint.ui


import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fingerprint.data.DataSyncModel
import com.example.fingerprint.data.local.db.EmployeeDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServerConfigurationViewModel @Inject constructor(
    private val employeeDao: EmployeeDao
) : ViewModel() {

    private val _syncStatusList = MutableLiveData<List<DataSyncModel>>()
    val syncStatusList: LiveData<List<DataSyncModel>> = _syncStatusList

    fun loadSyncStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            val totalUsers = employeeDao.getCount()
            val unsyncedUsers = employeeDao.getUnsyncedEmployees().size
            val syncedUsers = totalUsers - unsyncedUsers

            val userProfileCard = DataSyncModel(
                title = "User Profiles",
                syncedCount = syncedUsers,
                totalCount = totalUsers,
                status = if (unsyncedUsers == 0) "sent" else "pending"
            )

            // In 3 cards ko abhi placeholder rakha hai.
            // Jab aap attendanceDao / deviceLogDao / fingerprint sync add karoge
            // to yahan actual counts laa lena.
            val attendanceCard = DataSyncModel(
                title = "Attendance Records",
                syncedCount = 0,
                totalCount = 0,
                status = "pending"
            )

            val fingerprintCard = DataSyncModel(
                title = "Fingerprint Data",
                syncedCount = 0,
                totalCount = 0,
                status = "pending"
            )

            val deviceLogCard = DataSyncModel(
                title = "Device Logs",
                syncedCount = 0,
                totalCount = 0,
                status = "pending"
            )

            _syncStatusList.postValue(
                listOf(
                    attendanceCard,
                    userProfileCard,
                    fingerprintCard,
                    deviceLogCard
                )
            )
        }
    }
}