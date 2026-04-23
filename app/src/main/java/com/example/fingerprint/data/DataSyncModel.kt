package com.example.fingerprint.data


data class DataSyncModel(
    val title: String,
    val syncedCount: Int,
    val totalCount: Int,
    val status: String,
    val synDay:String
)