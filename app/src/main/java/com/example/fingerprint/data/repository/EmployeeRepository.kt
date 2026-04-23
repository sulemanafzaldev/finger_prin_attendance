package com.example.fingerprint.data.repository

import androidx.lifecycle.LiveData
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.EmployeeEntity
import javax.inject.Inject

class EmployeeRepository @Inject constructor(
    private val employeeDao: EmployeeDao
) {

    // Get all users
    fun observeAllUsers() = employeeDao.getAllEmp()

    // Get count of present users
    fun getPresentCount(): LiveData<Int> = employeeDao.getPresentCount()

    // Get count of absent users
    fun getAbsentCount(): LiveData<Int> = employeeDao.getAbsentCount()
}