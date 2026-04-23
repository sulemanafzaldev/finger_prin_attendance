package com.example.fingerprint.ui.allusers

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.attandece.AttendanceDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class DeleteUserViewModel @Inject constructor(
    private val employeeDao: EmployeeDao,
    private val attendanceDao: AttendanceDao
) : ViewModel() {

    private val _msg = MutableLiveData<String>()
    val msg: LiveData<String> = _msg

    fun deleteUser(empId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            attendanceDao.deleteByEmpId(empId)
            employeeDao.deleteByEmpId(empId)
            withContext(Dispatchers.Main) {
                _msg.value = "User deleted: $empId"
            }
        }
    }
}
