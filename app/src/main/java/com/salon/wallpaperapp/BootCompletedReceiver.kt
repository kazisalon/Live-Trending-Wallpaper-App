package com.salon.wallpaperapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-enqueues the daily wallpaper worker after device reboot or app update.
 * WorkManager persists its schedule internally, but several OEM Android skins
 * (Honor/Huawei Magic UI/EMUI, MIUI, ColorOS, FuntouchOS) purge pending
 * JobScheduler jobs on boot before WorkManager gets a chance to restore them.
 * Explicitly rescheduling here closes that gap.
 */
class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val prefs = context.getSharedPreferences("wallpaper_prefs", Context.MODE_PRIVATE)
            val targetScreens = prefs.getInt("static_wallpaper_target", 0)
            if (targetScreens != 0) {
                WorkScheduler.scheduleNextUpdate(context, force = true)
            }
        }
    }
}
