package com.salon.wallpaperapp

import android.content.Context
import androidx.work.*
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Helper object to handle scheduling of the DailyWallpaperWorker.
 * Uses a OneTimeWorkRequest pattern to ensure updates stay locked to midnight.
 */
object WorkScheduler {

    /**
     * Schedules the next midnight update.
     * @param force If true, replaces any existing schedule. Useful when app is opened.
     */
    fun scheduleNextUpdate(context: Context, force: Boolean = false) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()

        // We use a periodic worker that checks every hour.
        // This is much more robust than a single 24-hour timer: if any single run
        // is skipped or delayed by Doze/App Standby, the next hourly check catches up.
        val dailyWorkRequest = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(1, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.LINEAR, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            .addTag("DailyWallpaperUpdate")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "DailyWallpaperUpdate",
            if (force) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            dailyWorkRequest
        )
    }
}
