package com.example.fingerprint.data.local.db;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface EmployeeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(EmployeeEntity employee);

    @Query("SELECT * FROM employees WHERE isSynced = 0")
    List<EmployeeEntity> getUnsyncedEmployees();

    @Query("UPDATE employees SET isSynced = 1 WHERE empId = :empId")
    void markAsSynced(String empId);

    @Query("SELECT * FROM employees")
    LiveData<List<EmployeeEntity>> getAllEmp();

    // 🔥 ADD THIS (IMPORTANT)
    @Query("SELECT * FROM employees")
    List<EmployeeEntity> getAllEmployeesSync();

    @Query("SELECT * FROM employees WHERE empId = :empId LIMIT 1")
    EmployeeEntity getUserByEmpId(String empId);

    @Query("SELECT COUNT(*) FROM employees")
    int getCount();

    @Query("SELECT COUNT(*) FROM employees")
    LiveData<Integer> getEmployeeCountLiveData();

    @Query("DELETE FROM employees WHERE empId = :empId")
    void deleteByEmpId(String empId);

    @Query("UPDATE employees SET isPresent = 1 WHERE empId = :empId")
    void markPresent(String empId);

    @Query("SELECT COUNT(*) FROM employees WHERE isPresent = 1")
    LiveData<Integer> getPresentCount();

    @Query("SELECT COUNT(*) FROM employees WHERE isPresent = 0")
    LiveData<Integer> getAbsentCount();
}


