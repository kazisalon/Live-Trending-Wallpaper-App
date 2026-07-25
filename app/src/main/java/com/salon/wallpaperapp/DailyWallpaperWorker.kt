package com.salon.wallpaperapp

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Worker that updates the static wallpaper once per day.
 */
class DailyWallpaperWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = applicationContext.getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
            val targetScreens = prefs.getInt("static_wallpaper_target", 0) // 0: None, 1: Home, 2: Lock, 3: Both
            
            if (targetScreens == 0) return Result.success()

            // SENIOR SOLUTION: Check if we already updated today.
            // This is more robust than relying on a perfect single-midnight-trigger.
            val now = java.util.Calendar.getInstance()
            val todayKey = "${now.get(java.util.Calendar.YEAR)}_${now.get(java.util.Calendar.DAY_OF_YEAR)}"
            val lastUpdateKey = prefs.getString("last_update_day_key", "")
            
            if (todayKey == lastUpdateKey) {
                // Already updated today, just exit successfully
                return Result.success()
            }

            val accentColor = prefs.getString("accent_color", "#DC143C") ?: "#DC143C"

            // Get screen dimensions
            val wm = applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val displayMetrics = DisplayMetrics()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                val windowMetrics = wm.currentWindowMetrics
                displayMetrics.widthPixels = windowMetrics.bounds.width()
                displayMetrics.heightPixels = windowMetrics.bounds.height()
            } else {
                @Suppress("DEPRECATION")
                wm.defaultDisplay.getMetrics(displayMetrics)
            }

            val bitmap = WallpaperRenderer.renderWallpaper(
                applicationContext,
                displayMetrics.widthPixels,
                displayMetrics.heightPixels,
                accentColor
            )

            updateWallpaper(bitmap, targetScreens)
            
            // Save the state so we don't update again for the rest of this day
            prefs.edit().putString("last_update_day_key", todayKey).apply()
            
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private fun updateWallpaper(bitmap: Bitmap, targetScreens: Int) {
        val wm = WallpaperManager.getInstance(applicationContext)
        try {
            if (targetScreens and 1 != 0) { // Home Screen
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                } else {
                    wm.setBitmap(bitmap)
                }
            }
            if (targetScreens and 2 != 0) { // Lock Screen
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
