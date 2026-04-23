package com.example.fingerprint.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import android.util.Log;

public final class CrashHandler implements Thread.UncaughtExceptionHandler {

    private static final String TAG = "CrashHandler";
    private static volatile CrashHandler INSTANCE;
    private final Context appCtx;
    private final Thread.UncaughtExceptionHandler defaultHandler;

    private CrashHandler(Context ctx) {
        this.appCtx = ctx.getApplicationContext();
        this.defaultHandler = Thread.getDefaultUncaughtExceptionHandler();
    }

    public static void init(Context ctx) {
        if (INSTANCE == null) {
            synchronized (CrashHandler.class) {
                if (INSTANCE == null) {
                    INSTANCE = new CrashHandler(ctx);
                    Thread.setDefaultUncaughtExceptionHandler(INSTANCE);
                }
            }
        }
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        // Log full stack
        Log.e(TAG, "Uncaught crash on thread: " + t.getName(), e);

        // Show a toast on UI thread
        new Handler(Looper.getMainLooper()).post(() -> {
            String msg = e.getClass().getSimpleName() + (e.getMessage() != null ? (": " + e.getMessage()) : "");
            Toast.makeText(appCtx, "App crashed: " + msg, Toast.LENGTH_LONG).show();
        });

        try {
            Thread.sleep(1200);
        } catch (InterruptedException ignored) {
        }

        if (defaultHandler != null) {
            defaultHandler.uncaughtException(t, e);
        } else {
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(10);
        }
    }
}
