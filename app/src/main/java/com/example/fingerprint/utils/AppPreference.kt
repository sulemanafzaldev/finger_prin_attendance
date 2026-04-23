package com.example.fingerprint.utils

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences

class AppPreference private constructor(context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences(context.packageName, Activity.MODE_PRIVATE)

    companion object {
        @Volatile
        private var INSTANCE: AppPreference? = null

        fun getInstance(context: Context): AppPreference {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppPreference(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }

    // Keys
    private val USER_TOKEN = "user_token"
    private val USER_NAME = "user_name"
    private val EMAIL = "email"
    private val USER_ID = "user_id"
    private val IS_VERIFIED = "is_verified"
    private val USER_PROFILE = "profile_image"
    private val IS_LOGGED_IN = "is_logged_in"

    // ✅ Save User Data
    fun saveUserData(token: String?, username: String?, email: String?) {
        sharedPreferences.edit().apply {
            putString(USER_TOKEN, token)
            putString(USER_NAME, username)
            putString(EMAIL, email)
            putBoolean(IS_LOGGED_IN, true)
            apply()
        }
    }

    fun saveUserId(userId: Int) {
        sharedPreferences.edit().putInt(USER_ID, userId).apply()
    }

    fun saveIsVerifiedUser(isVerified: Int) {
        sharedPreferences.edit().putInt(IS_VERIFIED, isVerified).apply()
    }

    fun saveUserProfileImage(imageUrl: String?) {
        sharedPreferences.edit().putString(USER_PROFILE, imageUrl).apply()
    }

    // ✅ Get Data
    fun getUserToken(): String? {
        return sharedPreferences.getString(USER_TOKEN, null)
    }

    fun getUserName(): String? {
        return sharedPreferences.getString(USER_NAME, null)
    }

    fun getEmail(): String? {
        return sharedPreferences.getString(EMAIL, "")
    }

    fun getUserId(): Int? {
        return sharedPreferences.getInt(USER_ID, -1).takeIf { it != -1 }
    }

    fun isVerifiedUser(): Int {
        return sharedPreferences.getInt(IS_VERIFIED, 0)
    }

    fun getUserProfileImage(): String? {
        return sharedPreferences.getString(USER_PROFILE, null)
    }

    fun isLoggedIn(): Boolean {
        return sharedPreferences.getBoolean(IS_LOGGED_IN, false)
    }

    // ✅ Logout
    fun clearPreference() {
        sharedPreferences.edit().clear().apply()
    }
}