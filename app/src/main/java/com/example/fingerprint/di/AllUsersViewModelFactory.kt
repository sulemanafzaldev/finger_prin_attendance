package com.example.fingerprint.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.fingerprint.ui.allusers.AllUsersViewModel
import com.example.fingerprint.data.repository.EmployeeRepository

class AllUsersViewModelFactory(
    private val repository: EmployeeRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AllUsersViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AllUsersViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}