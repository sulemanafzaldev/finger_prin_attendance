package com.example.fingerprint.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.example.fingerprint.data.local.AppDatabase
import com.example.fingerprint.data.local.db.EmployeeDao
import com.example.fingerprint.data.local.db.attandece.AttendanceDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "finger_local.db"
        ).fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideEmployeeDao(db: AppDatabase): EmployeeDao =
        db.employeeDao()

    @Provides
    fun provideAttendanceDao(db: AppDatabase): AttendanceDao =
        db.attendanceDao()
}
