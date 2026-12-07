package com.example.expensetracker.utils;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shared executor for running SQLite operations off the main UI thread
 * and posting results back to the main thread.
 */
public final class AppExecutors {

    private static volatile AppExecutors instance;

    private final ExecutorService diskIO;
    private final Handler mainThreadHandler;

    private AppExecutors() {
        this.diskIO = Executors.newSingleThreadExecutor();
        this.mainThreadHandler = new Handler(Looper.getMainLooper());
    }

    public static AppExecutors getInstance() {
        if (instance == null) {
            synchronized (AppExecutors.class) {
                if (instance == null) {
                    instance = new AppExecutors();
                }
            }
        }
        return instance;
    }

    public void executeDiskIO(Runnable task) {
        diskIO.execute(task);
    }

    public void postOnMainThread(Runnable task) {
        mainThreadHandler.post(task);
    }
}
