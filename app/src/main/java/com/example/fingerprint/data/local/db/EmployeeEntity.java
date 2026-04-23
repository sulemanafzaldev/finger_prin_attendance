package com.example.fingerprint.data.local.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "employees")
public class EmployeeEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String empId;

    public String fullName;

    // 🔥 REAL FINGERPRINT IDENTITY
    @NonNull
    public byte[] fingerprintTemplate;

    public byte[] fingerprintImage;

    @NonNull
    public String createdDate;
    public String role;
    public boolean isSynced = false;

    // New property to track presence
    public boolean isPresent = false;

    // New fields for Phone Number and Department
    public String phoneNumber;
    public String department;

    public EmployeeEntity(
            @NonNull String empId,
            String fullName,
            @NonNull byte[] fingerprintTemplate,
            byte[] fingerprintImage,
            @NonNull String createdDate,
            boolean isPresent,
            String phoneNumber,
            String department,
            String role
    ) {
        this.empId = empId;
        this.fullName = fullName;
        this.fingerprintTemplate = fingerprintTemplate;
        this.fingerprintImage = fingerprintImage;
        this.createdDate = createdDate;
        this.isPresent = isPresent;
        this.isSynced = false;
        this.phoneNumber = phoneNumber;
        this.department = department;
        this.role = role;
    }
}