package com.example.fingerprint;

import android.app.Application;

import com.example.fingerprint.utils.CrashHandler;

public class MyApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        CrashHandler.init(this);
    }
}
