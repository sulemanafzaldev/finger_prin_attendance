package com.example.fingerprint.api

import com.example.fingerprint.data.EmployeeDto
import com.example.fingerprint.data.local.db.EmployeeEntity
import com.example.fingerprint.response.RegisterResponse
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST


// ApiService.kt mein change karein:
/*
interface ApiService {
}*/

interface ApiService {
    @JvmSuppressWildcards
  //  @POST("7bba55f2-2397-4629-90bc-d7ceccbe8f56")
    @POST("32938c70-156c-4bac-ae1a-068cc8098aeb")
    suspend fun syncUsers(@Body users: List<EmployeeDto>): Response<Unit>
    @POST("api/v3/user/register")
    fun registerUser(@Body body: Map<String, String>): Call<RegisterResponse>

    // Aap ek alag data class bana sakte hain AttendanceHistory ke liye
    /*
        @POST("your-unique-webhook-id-history")
        suspend fun syncAttendance(@Body history: List<AttendanceHistory>): Response<Unit>
    */
    
}