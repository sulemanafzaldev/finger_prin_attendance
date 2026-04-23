package com.example.fingerprint.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.fingerprint.utils.StateManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor() : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _loginStatus = MutableLiveData<StateManager>()
    val loginStatus: LiveData<StateManager> = _loginStatus

    fun login(email: String, pass: String) {
        _loginStatus.value = StateManager.Loading

        auth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener { result ->
                fetchUserRole(result.user?.uid)
            }
            .addOnFailureListener { e ->
                _loginStatus.value = StateManager.Error(e.message ?: "Login Failed")
            }
    }

    private fun fetchUserRole(uid: String?) {
        if (uid == null) return

        db.collection("Users").document(uid).get()
            .addOnSuccessListener { snapshot ->
                val role = snapshot.getString("role") ?: "employee"
                _loginStatus.value = StateManager.Success(role)
            }
            .addOnFailureListener {
                _loginStatus.value = StateManager.Error("Failed to fetch role")
            }
    }

}