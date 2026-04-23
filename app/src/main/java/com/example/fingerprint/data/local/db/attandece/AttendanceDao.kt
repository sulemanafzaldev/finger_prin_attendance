package com.example.fingerprint.data.local.db.attandece

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AttendanceDao {

    @Insert
    fun insert(attendance: AttendanceEntity)

    @Query(
        """
        SELECT * FROM attendance
        WHERE empId = :empId
        AND date = :date
        LIMIT 1
    """
    )
    fun getTodayAttendance(empId: String, date: String): AttendanceEntity?
    @Query(
        """
        UPDATE attendance
        SET timeOut = :timeOut
        WHERE id = :id
    """
    )
    fun updateTimeOut(
        id: Int,
        timeOut: String
    )

    @Query("SELECT * FROM attendance ORDER BY id DESC")
    fun getAll(): List<AttendanceEntity>

    @Query(
        """
        SELECT * FROM attendance
        WHERE empId = :empId
        ORDER BY id DESC
        """
    )
    fun getAttendanceByEmpId(empId: String): List<AttendanceEntity>

    @Query(
        """
    SELECT * FROM attendance
    WHERE empId = :empId
    AND date BETWEEN :startDate AND :endDate
    ORDER BY id DESC
"""
    )
    fun getAttendanceBetween(
        empId: String,
        startDate: String,
        endDate: String
    ): List<AttendanceEntity>

    @Query(
        """
    SELECT * FROM attendance
    WHERE empId = :empId
    AND date = :date
    ORDER BY id DESC
"""
    )
    fun getByDate(
        empId: String,
        date: String
    ): List<AttendanceEntity>

    @Query(
        """
    UPDATE attendance
    SET timeOut = :timeOut,
        timeOutMillis = :timeOutMillis
    WHERE id = :id
"""
    )
    fun updateTimeOut(
        id: Int,
        timeOut: String,
        timeOutMillis: Long
    )

    @Query("DELETE FROM attendance WHERE empId = :empId")
    fun deleteByEmpId(empId: String)


}
