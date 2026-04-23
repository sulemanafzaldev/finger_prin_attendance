package com.example.fingerprint.data.local;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import com.example.fingerprint.data.local.db.EmployeeDao;
import com.example.fingerprint.data.local.db.EmployeeEntity;
import com.example.fingerprint.data.local.db.attandece.AttendanceDao;
import com.example.fingerprint.data.local.db.attandece.AttendanceEntity;

@Database(
        entities = {
                EmployeeEntity.class,
                AttendanceEntity.class
        },
        version = 2,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract EmployeeDao employeeDao();
    public abstract AttendanceDao attendanceDao();

    private static volatile AppDatabase INSTANCE;

    // 🔴 DO NOT REMOVE — LEGACY + HILT BRIDGE
    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            AppDatabase.class,
                            "finger_local.db"
                    ).fallbackToDestructiveMigration().build();
                }
            }
        }
        return INSTANCE;
    }
}
