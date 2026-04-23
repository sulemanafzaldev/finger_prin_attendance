package com.example.fingerprint.ui.allusers

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.fingerprint.data.repository.EmployeeRepository
import com.example.fingerprint.data.local.db.EmployeeEntity

@HiltViewModel
class AllUsersViewModel @Inject constructor(
    private val employeeRepository: EmployeeRepository
) : ViewModel() {

    val users = employeeRepository.observeAllUsers()

    // Observe Present and Absent counts
    val presentCount: LiveData<Int> = employeeRepository.getPresentCount()
    val absentCount: LiveData<Int> = employeeRepository.getAbsentCount()
}